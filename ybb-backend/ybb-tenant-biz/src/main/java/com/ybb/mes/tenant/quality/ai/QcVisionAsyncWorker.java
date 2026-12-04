package com.ybb.mes.tenant.quality.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ybb.mes.common.constant.QcConstants;
import com.ybb.mes.common.enums.QcInspectResult;
import com.ybb.mes.tenant.quality.mapper.QcPlanItemMapper;
import com.ybb.mes.tenant.quality.mapper.QcRecordDetailMapper;
import com.ybb.mes.tenant.quality.mapper.QcRecordMapper;
import com.ybb.mes.tenant.quality.model.entity.QcPlanItem;
import com.ybb.mes.tenant.quality.model.entity.QcRecord;
import com.ybb.mes.tenant.quality.model.entity.QcRecordDetail;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

/**
 * AI 视觉质检平滑削峰异步消费 Worker
 * <p>
 * 工业落地核心设计：
 * 1. 生产者（工人端）拍照上传后立即落库并返回，耗时 < 100ms，0 阻塞；
 * 2. 内存阻塞队列 + 单工作线程定速消费，平滑打平工厂出口网络带宽，彻底杜绝大模型 API 并发 429；
 * 3. 服务启动时 + 运行期间每 30 秒扫描数据库 PENDING / 超时 PROCESSING 状态未完成记录并重排，
 *    保证队列溢出、服务重启、worker 中断等场景零丢单；inFlightIds 去重避免重复调用模型；
 * 4. 识别完成后自动回填结论、评分、缺陷说明，若检出瑕疵则标记为 REWORK 并在 PC 台账突出预警。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QcVisionAsyncWorker {

    private final QcRecordMapper qcRecordMapper;
    private final QcRecordDetailMapper qcRecordDetailMapper;
    private final QcPlanItemMapper qcPlanItemMapper;
    private final VisionQcProviderRouter visionQcProviderRouter;

    /** 内存削峰队列，容量 3000 */
    private final BlockingQueue<VisionTask> taskQueue = new LinkedBlockingQueue<>(3000);

    /**
     * 已入队但尚未处理完的 recordId 集合。
     * 定时补偿扫描时跳过这些记录，避免与内存队列重复调用模型（重复扣费 + 重复回填）。
     */
    private final Set<Long> inFlightIds = ConcurrentHashMap.newKeySet();

    /** 单线程定速平滑消费线程池，避免并发打满出口带宽与大模型限流 */
    private final ExecutorService workerExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "qc-vision-worker");
        t.setDaemon(true);
        return t;
    });

    private volatile boolean running = true;

    @PostConstruct
    public void init() {
        // 启动后台单线程消费者
        workerExecutor.submit(this::processLoop);

        // 启动补偿：延迟 3 秒等 Spring 收敛后扫描未完结记录入队，确保发布或重启不丢单
        CompletableFuture.runAsync(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            }
            compensatePendingRecords();
        });
    }

    /**
     * 定时兜底扫描（真正的后台定时任务）：
     * 1. 捞取 PENDING 记录（如队列满时 enqueue 失败、服务运行期间漏网的单）；
     * 2. 捞取超过 5 分钟仍卡在 PROCESSING 的记录（worker 异常中断后的僵尸单）。
     * 配合 inFlightIds 去重，不会与内存队列中正在处理的任务重复调用模型。
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 60000)
    public void scheduledCompensate() {
        compensatePendingRecords();
    }

    @PreDestroy
    public void destroy() {
        running = false;
        workerExecutor.shutdownNow();
    }

    /**
     * 工人上传后将任务入队（非阻塞，极速返回）
     */
    public boolean enqueue(Long recordId, String tenantId, String recordNo, String bundleNo,
                           String productNumber, String productName, String inspectStage,
                           Long planId, String planName, List<String> photoUrls) {
        VisionTask task = VisionTask.builder()
                .recordId(recordId)
                .tenantId(tenantId)
                .recordNo(recordNo)
                .bundleNo(bundleNo)
                .productNumber(productNumber)
                .productName(productName)
                .inspectStage(inspectStage)
                .planId(planId)
                .planName(planName)
                .photoUrls(photoUrls)
                .build();

        // 已在途（队列里或正在处理）则直接跳过，防止重复入队
        if (!inFlightIds.add(recordId)) {
            log.info("AI质检任务已在途，跳过重复入队: recordNo={}", recordNo);
            return true;
        }

        boolean ok = taskQueue.offer(task);
        if (!ok) {
            // 入队失败立即移除标记，交给定时补偿扫描捞起，避免永久卡在 PENDING
            inFlightIds.remove(recordId);
            log.warn("AI质检削峰队列已满(>3000)，由定时补偿扫描兜底: recordNo={}", recordNo);
        } else {
            log.info("AI质检任务已平滑入队: recordNo={}, queueSize={}", recordNo, taskQueue.size());
        }
        return ok;
    }

    /**
     * 核心单线程消费循环：匀速向大模型发送推理请求
     */
    private void processLoop() {
        while (running) {
            try {
                VisionTask task = taskQueue.poll(2, TimeUnit.SECONDS);
                if (task == null) {
                    continue;
                }

                executeSingleTask(task);

                // 每笔之间微休眠 300ms，平滑出口带宽，保护模型限流
                Thread.sleep(300);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("AI质检消费循环发生未捕获异常", e);
            }
        }
    }

    private void executeSingleTask(VisionTask task) {
        Long recordId = task.getRecordId();
        try {
            // 标记为识别中；若已被人工辅助检查接管（MANUAL）则不覆盖，直接放弃本次 AI 判定
            int claimed = qcRecordMapper.update(null, new LambdaUpdateWrapper<QcRecord>()
                    .eq(QcRecord::getId, recordId)
                    .ne(QcRecord::getAiStatus, QcConstants.AI_STATUS_MANUAL)
                    .set(QcRecord::getAiStatus, QcConstants.AI_STATUS_PROCESSING));
            if (claimed == 0) {
                log.info("AI质检记录已被人工接管，跳过模型判定: recordNo={}", task.getRecordNo());
                return;
            }

            // 加载质检方案检测项，让模型严格按方案逐项判定（而非自由发挥通用缺陷）
            List<String> planItems = loadPlanItemSummaries(task.getTenantId(), task.getPlanId());

            VisionQcRequest visionReq = VisionQcRequest.builder()
                    .tenantId(task.getTenantId())
                    .recordNo(task.getRecordNo())
                    .bundleNo(task.getBundleNo())
                    .productNumber(task.getProductNumber())
                    .productName(task.getProductName())
                    .inspectStage(task.getInspectStage())
                    .planId(task.getPlanId())
                    .planName(task.getPlanName())
                    .planItems(planItems)
                    .photoUrls(task.getPhotoUrls())
                    .build();

            // 调用视觉模型推理（支持内网图转Base64）
            VisionQcResult aiRes = visionQcProviderRouter.analyze(visionReq);
            QcRecord patch = new QcRecord();
            patch.setId(recordId);
            patch.setAiResultJson(JSONUtil.toJsonStr(aiRes));

            // 模型未成功识别（未配密钥/HTTP异常/解析失败等）：绝不自动放行，转后台人工查验
            if (aiRes == null || !aiRes.isSuccess() || StrUtil.isBlank(aiRes.getInspectResult())) {
                String reason = aiRes == null ? "无判定结果" : StrUtil.blankToDefault(aiRes.getSummary(), "识别未完成");
                patch.setAiStatus(QcConstants.AI_STATUS_FAILED);
                patch.setInspectResult(QcInspectResult.PENDING.code());
                patch.setRemark("[待人工查验] " + StrUtil.maxLength(reason, 450));
                applyPatchUnlessManual(patch, recordId);
                log.warn("AI质检未成功识别，已转人工查验: recordNo={}, reason={}", task.getRecordNo(), reason);
                return;
            }

            patch.setAiStatus(QcConstants.AI_STATUS_SUCCESS);
            String verdict = aiRes.getInspectResult().trim().toUpperCase();
            patch.setRemark(StrUtil.maxLength(aiRes.getSummary(), 480));

            if ("REWORK".equals(verdict)) {
                patch.setInspectResult(QcInspectResult.REWORK.code());
                patch.setDefectQty(1);
                // 仅当主表仍由 AI 掌管时才联动明细，避免覆盖人工判定后的处置
                if (!isTakenOver(recordId)) {
                    updateDetailRework(recordId, aiRes.getSummary());
                }
            } else if ("SCRAP".equals(verdict)) {
                // 报废如实落库，绝不按 PASS 放行
                patch.setInspectResult(QcInspectResult.SCRAP.code());
            } else {
                // PASS：AI 真实判定合格才放行
                patch.setInspectResult(QcInspectResult.PASS.code());
            }

            applyPatchUnlessManual(patch, recordId);
            log.info("AI质检处理完成: recordNo={}, result={}, score={}",
                    task.getRecordNo(), patch.getInspectResult(), aiRes.getScore());

        } catch (Exception e) {
            log.warn("AI质检模型分析异常，转人工查验: recordNo={}, err={}", task.getRecordNo(), e.getMessage());
            QcRecord fallback = new QcRecord();
            fallback.setId(recordId);
            fallback.setAiStatus(QcConstants.AI_STATUS_FAILED);
            fallback.setInspectResult(QcInspectResult.PENDING.code());
            fallback.setRemark("[待人工查验] 照片已留存（分析未完成: " + StrUtil.maxLength(e.getMessage(), 60) + "）");
            applyPatchUnlessManual(fallback, recordId);
        } finally {
            // 无论成功/失败都释放入途标记，异常记录保持 FAILED 不再被补偿重复扫描
            inFlightIds.remove(recordId);
        }
    }

    /**
     * 写回 AI 判定结果，但若期间已被人工辅助检查接管（ai_status=MANUAL）则放弃写入，
     * 防止后台模型的迟到结果覆盖人工结论。
     */
    private void applyPatchUnlessManual(QcRecord patch, Long recordId) {
        qcRecordMapper.update(patch, new LambdaUpdateWrapper<QcRecord>()
                .eq(QcRecord::getId, recordId)
                .ne(QcRecord::getAiStatus, QcConstants.AI_STATUS_MANUAL));
    }

    /**
     * 加载质检方案检测项，格式化为提示词摘要。
     * 无方案或无检测项时返回空列表，由 Provider 使用通用兜底提示词。
     */
    private List<String> loadPlanItemSummaries(String tenantId, Long planId) {
        List<String> summaries = new ArrayList<>();
        if (planId == null || StrUtil.isBlank(tenantId)) {
            return summaries;
        }
        try {
            List<QcPlanItem> items = qcPlanItemMapper.selectList(new LambdaQueryWrapper<QcPlanItem>()
                    .eq(QcPlanItem::getTenantId, tenantId)
                    .eq(QcPlanItem::getPlanId, planId)
                    .eq(QcPlanItem::getIsDeleted, 0)
                    .orderByAsc(QcPlanItem::getSortOrder)
                    .orderByAsc(QcPlanItem::getId));
            int idx = 1;
            for (QcPlanItem item : items) {
                String name = StrUtil.blankToDefault(item.getItemName(), item.getItemCode());
                if (StrUtil.isBlank(name)) {
                    continue;
                }
                String grade = gradeLabel(item.getGrade());
                String method = methodLabel(item.getInspectMethod());
                String standard = StrUtil.blankToDefault(item.getStandardDesc(), "无特别说明");
                summaries.add(idx + ". " + name + "【" + grade + "/" + method + "】判定标准: " + standard);
                idx++;
            }
        } catch (Exception e) {
            log.warn("加载质检方案检测项失败，改用通用提示词: planId={}, err={}", planId, e.getMessage());
        }
        return summaries;
    }

    private String gradeLabel(String grade) {
        if (QcConstants.GRADE_CRITICAL.equals(grade)) return "致命缺陷";
        if (QcConstants.GRADE_MAJOR.equals(grade)) return "严重缺陷";
        if (QcConstants.GRADE_MINOR.equals(grade)) return "轻微缺陷";
        return StrUtil.blankToDefault(grade, "一般缺陷");
    }

    private String methodLabel(String method) {
        if (QcConstants.CHECK_METHOD_MEASURE.equals(method)) return "量测";
        if (QcConstants.CHECK_METHOD_TOUCH.equals(method)) return "触摸";
        if (QcConstants.CHECK_METHOD_TEST.equals(method)) return "测试";
        return "目测";
    }

    /** 主表是否已由人工接管 */
    private boolean isTakenOver(Long recordId) {
        QcRecord cur = qcRecordMapper.selectOne(new LambdaQueryWrapper<QcRecord>()
                .select(QcRecord::getAiStatus)
                .eq(QcRecord::getId, recordId)
                .last("LIMIT 1"));
        return cur != null && QcConstants.AI_STATUS_MANUAL.equals(cur.getAiStatus());
    }

    private void updateDetailRework(Long recordId, String reason) {
        try {
            QcRecordDetail detail = qcRecordDetailMapper.selectOne(new LambdaQueryWrapper<QcRecordDetail>()
                    .eq(QcRecordDetail::getRecordId, recordId)
                    .orderByDesc(QcRecordDetail::getId)
                    .last("LIMIT 1"));
            if (detail != null) {
                detail.setReworkStatus(QcConstants.REWORK_PENDING);
                detail.setDefectQty(1);
                if (StrUtil.isNotBlank(reason)) {
                    detail.setDefectReason(StrUtil.maxLength(reason, 200));
                }
                qcRecordDetailMapper.updateById(detail);
            }
        } catch (Exception e) {
            log.warn("联动更新质检明细返修状态异常: recordId={}, err={}", recordId, e.getMessage());
        }
    }

    /** PROCESSING 状态超过该时长视为僵尸单，可被补偿重新捞起 */
    private static final int PROCESSING_STALE_MINUTES = 5;

    /**
     * 补偿扫描：捞取 PENDING + 超时 PROCESSING 记录重新入队。
     * 启动时由 init 调用一次，运行期间由 scheduledCompensate 定时调用。
     */
    private void compensatePendingRecords() {
        try {
            List<QcRecord> pendingList = qcRecordMapper.selectList(new LambdaQueryWrapper<QcRecord>()
                    .eq(QcRecord::getIsDeleted, 0)
                    .and(w -> w.eq(QcRecord::getAiStatus, QcConstants.AI_STATUS_PENDING)
                            .or(p -> p.eq(QcRecord::getAiStatus, QcConstants.AI_STATUS_PROCESSING)
                                    .lt(QcRecord::getUpdatedTime,
                                            LocalDateTime.now().minusMinutes(PROCESSING_STALE_MINUTES)))
                            .or(f -> f.eq(QcRecord::getAiStatus, QcConstants.AI_STATUS_FAILED)
                                    .lt(QcRecord::getAiRetryCount, QcConstants.MAX_AI_RETRY_COUNT)))
                    .orderByAsc(QcRecord::getId)
                    .last("LIMIT 200"));

            if (CollUtil.isEmpty(pendingList)) {
                return;
            }

            int enqueued = 0;
            for (QcRecord r : pendingList) {
                // 在途任务跳过（enqueue 内部亦有幂等判断，这里提前拦截减少 DB 查询）
                if (inFlightIds.contains(r.getId())) {
                    continue;
                }
                if (QcConstants.AI_STATUS_FAILED.equals(r.getAiStatus())) {
                    int nextRetry = (r.getAiRetryCount() == null ? 0 : r.getAiRetryCount()) + 1;
                    if (nextRetry > QcConstants.MAX_AI_RETRY_COUNT) {
                        continue;
                    }
                    QcRecord patch = new QcRecord();
                    patch.setId(r.getId());
                    patch.setAiRetryCount(nextRetry);
                    patch.setAiStatus(QcConstants.AI_STATUS_PENDING);
                    patch.setRemark("定时任务第 " + nextRetry + " 次自动重试 AI 检测中...");
                    qcRecordMapper.updateById(patch);
                }
                List<String> photos = new ArrayList<>();
                QcRecordDetail d = qcRecordDetailMapper.selectOne(new LambdaQueryWrapper<QcRecordDetail>()
                        .eq(QcRecordDetail::getRecordId, r.getId())
                        .last("LIMIT 1"));
                if (d != null && StrUtil.isNotBlank(d.getPhotoUrls())) {
                    try {
                        photos = JSONUtil.toList(d.getPhotoUrls(), String.class);
                    } catch (Exception ignored) {}
                }
                if (enqueue(r.getId(), String.valueOf(r.getTenantId()), r.getRecordNo(), r.getBundleNo(),
                        r.getProductStyleNo(), r.getProductName(), "成衣终检",
                        r.getPlanId(), r.getPlanName(), photos)) {
                    enqueued++;
                }
            }
            if (enqueued > 0) {
                log.info("AI质检补偿扫描：重新排队 {} 条未完结记录（扫描 {} 条）", enqueued, pendingList.size());
            }
        } catch (Exception e) {
            log.warn("补偿待处理质检记录异常: {}", e.getMessage());
        }
    }

    @Data
    @Builder
    public static class VisionTask {
        private Long recordId;
        private String tenantId;
        private String recordNo;
        private String bundleNo;
        private String productNumber;
        private String productName;
        private String inspectStage;
        private Long planId;
        private String planName;
        private List<String> photoUrls;
    }
}
