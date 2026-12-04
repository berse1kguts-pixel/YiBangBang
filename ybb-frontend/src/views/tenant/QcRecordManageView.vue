<template>
  <PageLayout>
    <template #toolbar>
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="list-title">质检台账</h3>
          <span class="list-count">{{ totalCount }} 条</span>

          <div class="search-composite">
            <a-select
              v-model="searchInspectType"
              class="composite-select"
              placeholder="检验阶段"
              allow-clear
              :bordered="false"
              style="width: 116px; flex: 0 0 116px;"
              @change="onStageSelectChange"
            >
              <a-option v-for="c in workSections" :key="c.categoryCode" :value="c.categoryCode">{{ c.categoryName }}</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <a-select
              v-model="searchResult"
              class="composite-select"
              placeholder="检验结果"
              allow-clear
              :bordered="false"
              style="width: 116px; flex: 0 0 116px;"
              @change="handleFilterChange"
            >
              <a-option value="PASS">合格放行</a-option>
              <a-option value="REWORK">返修返工</a-option>
              <a-option value="SCRAP">报废</a-option>
              <a-option value="PENDING">待复检</a-option>
            </a-select>
            <div class="composite-divider"></div>

            <a-range-picker
              v-model="searchDateRange"
              class="composite-date"
              :bordered="false"
              :allow-clear="true"
              format="YYYY-MM-DD"
              :style="{ width: '218px', flex: '0 0 218px' }"
              @change="onDateChange"
            />
            <div class="composite-divider"></div>

            <icon-search class="search-ico" />
            <input
              v-model="searchKeyword"
              class="composite-input"
              placeholder="搜索工单号、款号..."
              @keyup.enter="handleSearch"
            />
            <button
              v-if="searchKeyword"
              class="search-clear"
              type="button"
              @click="searchKeyword = ''; handleSearch()"
            >×</button>
          </div>
          <a-button type="primary" @click="handleSearch">查询</a-button>
          <a-button @click="handleReset">重置</a-button>
        </div>

        <div class="toolbar-right">
          <button type="button" class="btn-action-blend btn-board-toggle" @click="boardCollapsed = !boardCollapsed">
            <icon-up v-if="!boardCollapsed" class="action-ico" />
            <icon-down v-else class="action-ico" />
            <span>{{ boardCollapsed ? '展开看板' : '收起看板' }}</span>
          </button>
          <button type="button" class="btn-action-blend btn-create" @click="openEntryDrawer">
            <icon-plus class="action-ico" />
            <span>录入检验</span>
          </button>
        </div>
      </div>
    </template>

    <div class="qc-record-page">
      <!-- 顶部统计看板（全部按筛选时间范围统计） -->
      <div v-show="!boardCollapsed" class="metric-row">
        <!-- 检验批次 -->
        <div class="metric-card metric-tone-blue">
          <icon-file class="metric-watermark" />
          <div class="metric-label">检验批次</div>
          <div class="metric-value mono">{{ summary.inspectBatchCount }}</div>
          <div class="metric-foot">筛选范围内检验单</div>
        </div>

        <!-- 检验总数 -->
        <div class="metric-card metric-tone-blue">
          <icon-storage class="metric-watermark" />
          <div class="metric-label">检验总数</div>
          <div class="metric-value mono">{{ summary.totalSampleQty }}</div>
          <div class="metric-foot">累计抽检件数</div>
        </div>

        <!-- 合格率：环形健康度 -->
        <div class="metric-card metric-wide metric-tone-green" :class="rateLevelClass">
          <div class="metric-label">合格率</div>
          <div class="rate-body">
            <div class="metric-value mono rate-value" :class="rateClass">{{ summary.qualifiedRate }}<span class="rate-pct">%</span></div>
            <div class="rate-ring" :style="{ '--ring-color': rateColor }">
              <svg class="ring-gauge" viewBox="0 0 44 44" aria-hidden="true">
                <circle class="ring-track" cx="22" cy="22" r="18" />
                <circle
                  class="ring-arc" cx="22" cy="22" r="18"
                  :stroke-dasharray="ringCircumference"
                  :stroke-dashoffset="ringOffset"
                />
              </svg>
              <icon-check v-if="rateLevel === 'excellent'" class="ring-icon" />
              <icon-exclamation v-else-if="rateLevel === 'warn'" class="ring-icon" />
              <span v-else class="ring-icon ring-icon-text">良</span>
            </div>
          </div>
          <div class="metric-foot">{{ rateFootText }}</div>
        </div>

        <!-- 不良品总数：可点击下钻 -->
        <div
          class="metric-card metric-tone-red metric-clickable"
          :class="{ 'is-active': drillMode === 'defect' }"
          role="button" tabindex="0"
          title="点击筛选含不良件的单据，再次点击取消"
          @click="toggleDrill('defect')"
          @keyup.enter="toggleDrill('defect')"
        >
          <icon-bug class="metric-watermark" />
          <div class="metric-label">不良品总数</div>
          <div class="metric-value mono bad">{{ summary.totalDefectQty }}</div>
          <div class="metric-foot">
            <span v-if="summary.pendingReworkCount" class="mini-flag"><i class="breath-dot"></i>待返工 {{ summary.pendingReworkCount }}</span>
            <span v-else class="text-muted">当前范围无不良</span>
            <icon-filter class="drill-ico" />
          </div>
        </div>

        <!-- 最易出事阶段：可点击下钻 -->
        <div
          class="metric-card metric-top metric-tone-amber metric-clickable"
          :class="{ 'is-active': drillMode === 'stage' }"
          role="button" tabindex="0"
          title="点击筛选该检验阶段的记录，再次点击取消"
          @click="toggleDrill('stage')"
          @keyup.enter="toggleDrill('stage')"
        >
          <div class="insight-head">
            <span class="capsule capsule-warn"><icon-exclamation-circle-fill /> 质量预警</span>
            <icon-filter class="drill-ico" />
          </div>
          <template v-if="summary.worstStage">
            <div class="insight-main">
              <span class="stage-dot-cell">
                <span class="stage-dot" :style="{ backgroundColor: stageDotColor(summary.worstStage.stage) }"></span>
                <span class="stage-label" style="font-weight: 600;">{{ stageLabel(summary.worstStage.stage) }}</span>
              </span>
              <span class="insight-figure mono">{{ worstStagePercent }}<span class="pct">%</span></span>
            </div>
            <div class="insight-bar"><div class="insight-bar-fill bar-amber" :style="{ width: worstStagePercent + '%' }"></div></div>
            <div class="insight-foot">不良 <b class="mono">{{ summary.worstStage.defectQty }}</b> 件 · 占全厂不良 {{ worstStagePercent }}% · 阶段不良率 {{ summary.worstStage.defectRate }}%</div>
          </template>
          <div v-else class="text-muted insight-empty">当前范围暂无不良记录</div>
        </div>

        <!-- 最容易出的问题 -->
        <div class="metric-card metric-top metric-tone-violet">
          <div class="insight-head">
            <span class="capsule capsule-hot"><icon-fire /> Top1 缺陷</span>
          </div>
          <template v-if="summary.topDefect">
            <div class="insight-main">
              <span class="insight-name" :title="summary.topDefect.itemName">{{ summary.topDefect.itemName }}</span>
              <span class="insight-figure mono">{{ topDefectPercent }}<span class="pct">%</span></span>
            </div>
            <div class="insight-bar"><div class="insight-bar-fill bar-violet" :style="{ width: topDefectPercent + '%' }"></div></div>
            <div class="insight-foot">累计 <b class="mono">{{ summary.topDefect.defectQty }}</b> 件 · 占全厂不良 {{ topDefectPercent }}%</div>
          </template>
          <div v-else class="text-muted insight-empty">当前范围暂无不良记录</div>
        </div>
      </div>

      <!-- 折叠态摘要条 / 下钻提示 -->
      <div v-if="boardCollapsed || drillMode" class="board-hint-bar">
        <div v-if="boardCollapsed" class="hint-group">
          <span class="hint-item">检验 <b class="mono">{{ summary.inspectBatchCount }}</b> 批</span>
          <span class="hint-sep"></span>
          <span class="hint-item">合格率 <b class="mono" :class="rateClass">{{ summary.qualifiedRate }}%</b></span>
          <span class="hint-sep"></span>
          <span class="hint-item">不良 <b class="mono bad">{{ summary.totalDefectQty }}</b> 件</span>
        </div>
        <div v-if="drillMode" class="hint-group">
          <icon-filter class="hint-filter-ico" />
          <span class="hint-drill-text">已下钻：{{ drillMode === 'defect' ? '仅看含不良件的单据' : '仅看「' + stageLabel(summary.worstStage?.stage) + '」阶段记录' }}</span>
          <button type="button" class="hint-clear" @click="toggleDrill(drillMode)">清除筛选 ×</button>
        </div>
      </div>

      <div class="table-wrap">
        <a-table
          :data="recordList"
          :loading="loading"
          :pagination="false"
          row-key="id"
          size="small"
          :bordered="{ cell: true, wrapper: true }"
          :scroll="{ x: 1780, y: '100%' }"
          class="data-table"
        >
          <template #columns>
            <a-table-column title="检验单号" data-index="recordNo" :width="150">
              <template #cell="{ record }"><span class="code-mono">{{ record.recordNo }}</span></template>
            </a-table-column>

            <a-table-column title="工单 / 款号" :min-width="180">
              <template #cell="{ record }">
                <div class="font-medium text-main">{{ record.productStyleNo || '-' }} {{ record.productName || '' }}</div>
                <div class="cell-sub mono">{{ record.taskNo || '无关联工单' }}</div>
              </template>
            </a-table-column>

            <a-table-column title="床次 / 扎号" :width="130" align="center">
              <template #cell="{ record }">
                <div class="mono">{{ record.bedNo || '-' }}</div>
                <div class="cell-sub mono">{{ record.bundleNo || '' }}</div>
              </template>
            </a-table-column>

            <a-table-column title="工序节点" data-index="stepName" :width="120" align="center">
              <template #cell="{ record }">{{ record.stepName || '-' }}</template>
            </a-table-column>

            <a-table-column title="检验阶段" :width="95" align="center">
              <template #cell="{ record }">
                <span class="stage-dot-cell">
                  <span class="stage-dot" :style="{ backgroundColor: stageDotColor(record.inspectType) }"></span>
                  <span class="stage-label">{{ typeLabel(record.inspectType) }}</span>
                </span>
              </template>
            </a-table-column>

            <a-table-column title="检验类型" :width="100" align="center">
              <template #cell="{ record }">
                <span v-if="record.planInspectType" class="plain-cell-text">{{ inspectTypeLabel(record.planInspectType) }}</span>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>

            <a-table-column title="抽样数" data-index="sampleQty" :width="80" align="center">
              <template #cell="{ record }"><span class="mono">{{ record.sampleQty }}</span></template>
            </a-table-column>

            <a-table-column title="不良数" data-index="defectQty" :width="80" align="center">
              <template #cell="{ record }">
                <span class="mono" :class="record.defectQty > 0 ? 'bad' : ''">{{ record.defectQty }}</span>
              </template>
            </a-table-column>

            <a-table-column title="不良率" :width="90" align="center">
              <template #cell="{ record }">
                <span class="mono" :class="Number(record.defectRate) > 5 ? 'bad' : ''">{{ record.defectRate }}%</span>
              </template>
            </a-table-column>

            <a-table-column title="判定结果" :width="110" align="center">
              <template #cell="{ record }">
                <span class="result-dot-cell" :class="resultClassOf(record.inspectResult)">
                  <span class="result-dot"></span>
                  <span>{{ resultLabel(record.inspectResult) }}</span>
                </span>
              </template>
            </a-table-column>

            <a-table-column title="AI 质检" :width="120" align="center">
              <template #cell="{ record }">
                <a-tooltip v-if="record.aiStatus === 'SUCCESS'" :content="record.remark || 'AI视觉分析完成'">
                  <a-tag v-if="record.inspectResult === 'REWORK'" color="red" size="small" style="cursor: pointer">
                    🤖 检出瑕疵
                  </a-tag>
                  <a-tag v-else color="green" size="small" style="cursor: pointer">
                    🤖 AI合格
                  </a-tag>
                </a-tooltip>
                <a-tag v-else-if="record.aiStatus === 'PENDING'" color="orange" size="small">
                  <span class="breath-dot"></span> 排队中·可人工
                </a-tag>
                <a-tag v-else-if="record.aiStatus === 'PROCESSING'" color="arcoblue" size="small">
                  <span class="breath-dot"></span> 识别中·可人工
                </a-tag>
                <a-tag v-else-if="record.aiStatus === 'FAILED'" color="red" size="small">
                  ⚠ 待人工辅助
                </a-tag>
                <a-tag v-else-if="record.aiStatus === 'MANUAL'" color="purple" size="small">
                  人工判定
                </a-tag>
                <span v-else class="text-muted">-</span>
              </template>
            </a-table-column>

            <a-table-column title="检验员" data-index="inspectorName" :width="100" align="center" />

            <a-table-column title="检验时间" :width="145" align="center">
              <template #cell="{ record }">
                <span class="mono text-muted">{{ formatTime(record.inspectTime) }}</span>
              </template>
            </a-table-column>

            <a-table-column title="操作" :width="190" align="center" fixed="right">
              <template #cell="{ record }">
                <div class="table-actions">
                  <a-button type="text" size="small" class="table-act-btn" @click="openDetailDrawer(record)">
                    <template #icon><icon-eye /></template>明细凭证
                  </a-button>
                  <a-button
                    v-if="canRetryAi(record)"
                    type="text"
                    size="small"
                    class="table-act-btn"
                    @click="handleRetryAi(record)"
                  >
                    <template #icon><icon-refresh /></template>重新AI检测
                  </a-button>
                  <a-button
                    v-if="needsManualAid(record)"
                    type="text"
                    size="small"
                    class="table-act-btn manual-judge-btn"
                    @click="openManualJudge(record)"
                  >
                    <template #icon><icon-check-circle /></template>人工辅助检查
                  </a-button>
                  <a-button v-else type="text" size="small" class="table-act-btn" @click="openDisposition(record)">
                    <template #icon><icon-tool /></template>返修处置
                  </a-button>
                </div>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>

    </div>

    <!-- 质检明细与现场凭证弹窗（企业级工业报告风） -->
    <a-modal
      v-model:visible="detailVisible"
      title="质检报告与现场凭证"
      :width="880"
      :footer="false"
      unmount-on-close
      class="detail-modal enterprise-detail-modal"
      :body-style="{ padding: '16px 20px 20px' }"
    >
      <div v-if="detailRecord" class="detail-workbench">
        <!-- 1. 顶部质检结论横幅 Hero Banner -->
        <div class="detail-hero-banner" :class="'banner-' + (detailRecord.inspectResult || 'PASS').toLowerCase()">
          <div class="hero-left">
            <div class="hero-record-line">
              <span class="hero-label">检验单号</span>
              <span class="hero-code mono">{{ detailRecord.recordNo }}</span>
              <a-tag :color="typeTagColor(detailRecord.inspectType)" size="small">
                {{ typeLabel(detailRecord.inspectType) }}
              </a-tag>
              <a-tag v-if="detailRecord.planInspectType" :color="inspectTypeColor(detailRecord.planInspectType)" size="small">
                {{ inspectTypeLabel(detailRecord.planInspectType) }}
              </a-tag>
            </div>
            <div class="hero-meta-line">
              <span class="meta-item"><icon-user class="meta-ico" /> 检验员: <strong>{{ detailRecord.inspectorName || '-' }}</strong></span>
              <span class="meta-sep">·</span>
              <span class="meta-item"><icon-clock-circle class="meta-ico" /> 检验时间: <span class="mono">{{ formatTime(detailRecord.inspectTime) }}</span></span>
            </div>
          </div>
          <div class="hero-right">
            <!-- 显著的放行/返工状态大徽章 -->
            <div class="conclusion-badge" :class="'badge-' + (detailRecord.inspectResult || 'PASS').toLowerCase()">
              <div class="badge-icon-wrap">
                <icon-check v-if="detailRecord.inspectResult === 'PASS'" />
                <icon-exclamation v-else-if="detailRecord.inspectResult === 'REWORK'" />
                <icon-close v-else-if="detailRecord.inspectResult === 'SCRAP'" />
                <icon-sync v-else />
              </div>
              <div class="badge-texts">
                <span class="badge-title">{{ resultLabel(detailRecord.inspectResult) }}</span>
                <span class="badge-sub">
                  {{ detailRecord.inspectResult === 'PASS' ? '检验全项合格 · 准予流转' : (detailRecord.inspectResult === 'REWORK' ? '存在疵点 · 打回返工' : (detailRecord.inspectResult === 'SCRAP' ? '不可挽回 · 报废处理' : '等待二次验收')) }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 1.5 AI 视觉大模型智能检测结果卡片 -->
        <div v-if="detailRecord.aiStatus && detailRecord.aiStatus !== 'NONE'" class="detail-ai-card" :class="'ai-box-' + (detailRecord.aiStatus || '').toLowerCase()">
          <div class="ai-card-top">
            <div class="ai-title-wrap">
              <span class="ai-badge-icon">🤖</span>
              <span class="ai-title-text">AI 视觉大模型智能评检</span>
              <a-tag v-if="detailRecord.aiStatus === 'SUCCESS'" :color="detailRecord.inspectResult === 'REWORK' ? 'red' : 'green'" size="small">
                {{ detailRecord.inspectResult === 'REWORK' ? '检出瑕疵 · 建议返修' : '视觉检测全项合格' }}
              </a-tag>
              <a-tag v-else-if="detailRecord.aiStatus === 'PROCESSING'" color="arcoblue" size="small">模型分析中...</a-tag>
              <a-tag v-else-if="detailRecord.aiStatus === 'PENDING'" color="orange" size="small">削峰队列排队中</a-tag>
              <a-tag v-else-if="detailRecord.aiStatus === 'FAILED'" color="gray" size="small">模型未启用/降级归档</a-tag>
            </div>
            <div v-if="parsedAiScore" class="ai-score-pill">
              综合评分: <strong>{{ parsedAiScore }}</strong> 分
            </div>
          </div>
          <div class="ai-summary-text">
            {{ detailRecord.remark || '照片凭证已安全留存归档。' }}
          </div>
        </div>

        <!-- 2. 生产上下文与抽检指标网格 -->
        <div class="detail-section">
          <div class="section-title">
            <span class="title-bar"></span>
            <span>生产上下文与抽检核定</span>
          </div>
          <div class="context-grid-cards">
            <div class="context-card">
              <span class="card-k">产品款号 / 款名</span>
              <span class="card-v strong">{{ detailRecord.productStyleNo || '-' }} {{ detailRecord.productName || '' }}</span>
            </div>
            <div class="context-card">
              <span class="card-k">关联工单号</span>
              <span class="card-v mono">{{ detailRecord.taskNo || '未关联工单' }}</span>
            </div>
            <div class="context-card">
              <span class="card-k">裁床床次 / 扎号</span>
              <span class="card-v mono">
                {{ detailRecord.bedNo ? detailRecord.bedNo + '床' : '-' }}
                {{ detailRecord.bundleNo ? ' / ' + detailRecord.bundleNo + '扎' : '' }}
              </span>
            </div>
            <div class="context-card">
              <span class="card-k">工序质控点 / 方案</span>
              <span class="card-v">
                <strong>{{ detailRecord.stepName || '-' }}</strong>
                <span class="sub-plan-name" :title="detailRecord.planName">（{{ detailRecord.planName || '默认工序方案' }}）</span>
              </span>
            </div>
            <div class="context-card stat-card">
              <span class="card-k">报检批量 / 抽检数</span>
              <span class="card-v mono">
                <b class="stat-highlight">{{ detailRecord.totalBatchQty || '-' }}</b> 件 / <b class="stat-highlight">{{ detailRecord.sampleQty || 0 }}</b> 件
              </span>
            </div>
            <div class="context-card stat-card">
              <span class="card-k">不良数 / 不良率</span>
              <span class="card-v mono">
                <b :class="detailRecord.defectQty > 0 ? 'bad' : 'good'">{{ detailRecord.defectQty || 0 }} 件</b>
                <span class="rate-tag" :class="Number(detailRecord.defectRate) > 5 ? 'bad' : ''">
                  {{ detailRecord.defectRate ? detailRecord.defectRate + '%' : '0.00%' }}
                </span>
              </span>
            </div>
          </div>
        </div>

        <!-- 3. 不良缺陷明细与现场实拍照片凭证 -->
        <div class="detail-section">
          <div class="section-title">
            <span class="title-bar"></span>
            <span>不良缺陷明细与现场凭证</span>
            <span
              class="count-tag"
              :class="{ warn: (detailRecord.details || []).some(d => (d.defectQty || 0) > 0) }"
            >
              <template v-if="(detailRecord.details || []).some(d => (d.defectQty || 0) > 0)">
                共 {{ (detailRecord.details || []).filter(d => (d.defectQty || 0) > 0).length }} 项缺陷记录
              </template>
              <template v-else-if="(detailRecord.details?.length || 0) > 0">
                现场留证 {{ detailRecord.details.length }} 项 · 无不良
              </template>
              <template v-else>
                共 0 项缺陷记录
              </template>
            </span>
          </div>

          <!-- 全部合格时的绿色放行凭证 -->
          <div v-if="!detailRecord.details?.length" class="all-pass-card">
            <div class="pass-shield-ico">
              <icon-check-circle-fill />
            </div>
            <div class="pass-texts">
              <div class="pass-head">全项抽检均合格，现场未检出任何质量疵点</div>
              <div class="pass-sub">抽检 {{ detailRecord.sampleQty }} 件，各项指标均符合标准允许允收范围（Ac），工艺放行。</div>
            </div>
          </div>

          <!-- 有缺陷时的凭证卡片列表 -->
          <div v-else class="defect-cards-list">
            <div v-for="(d, idx) in detailRecord.details" :key="d.id || idx" class="detail-defect-card">
              <div class="defect-card-header">
                <div class="head-left">
                  <span class="defect-idx mono">{{ (idx + 1).toString().padStart(2, '0') }}</span>
                  <span class="defect-title">{{ d.itemName }}</span>
                  <span class="defect-code mono">{{ d.itemCode }}</span>
                  <span v-if="(d.defectQty || 0) > 0" class="grade-pill" :class="gradeClassOf(d.grade)">{{ gradeName(d.grade) }}</span>
                </div>
                <div class="head-right">
                  <span v-if="(d.defectQty || 0) > 0" class="defect-qty-pill">不良发生 <b>{{ d.defectQty }}</b> 件</span>
                  <span v-else class="defect-qty-pill" style="color: #16a34a; background: #f0fdf4; border-color: #bbf7d0;">检验合格 <b>0</b> 不良</span>
                  <span class="rework-status-tag" :class="'rework-' + (d.reworkStatus || 'none').toLowerCase()">
                    {{ reworkLabel(d.reworkStatus) }}
                  </span>
                </div>
              </div>

              <!-- 不良原因描述 -->
              <div class="defect-reason-box">
                <span class="reason-lbl">{{ (d.defectQty || 0) > 0 ? '缺陷现象与分析:' : '实拍留证说明:' }}</span>
                <span class="reason-val">{{ d.defectReason || '质检员未填写具体缺陷现象' }}</span>
              </div>

              <!-- 现场实拍照片（支持大图全屏预览与旋转） -->
              <div v-if="parsePhotos(d.photoUrls).length" class="defect-evidence-box">
                <span class="evidence-lbl">现场照片凭证 ({{ parsePhotos(d.photoUrls).length }}张):</span>
                <div class="evidence-gallery">
                  <a-image-preview-group>
                    <a-image
                      v-for="(url, i) in parsePhotos(d.photoUrls)"
                      :key="i"
                      :src="url"
                      :width="76"
                      :height="76"
                      fit="cover"
                      class="evidence-thumb"
                    />
                  </a-image-preview-group>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 4. 处理意见与管理备注 -->
        <div class="detail-section">
          <div class="section-title">
            <span class="title-bar"></span>
            <span>处置意见与管理备注</span>
          </div>
          <div class="audit-trail-card">
            <div class="audit-row">
              <span class="audit-k">处理意见 / 返修要求:</span>
              <span class="audit-v strong" :class="{ 'text-muted': !detailRecord.disposition }">
                {{ detailRecord.disposition || '暂无处置意见' }}
              </span>
            </div>
            <div class="audit-row">
              <span class="audit-k">质检备注:</span>
              <span class="audit-v" :class="{ 'text-muted': !detailRecord.remark }">
                {{ detailRecord.remark || '无' }}
              </span>
            </div>
          </div>
        </div>

        <!-- 5. 底部操作栏 -->
        <div class="detail-footer-actions">
          <a-button @click="detailVisible = false">关闭窗口</a-button>
          <a-button
            v-if="canRetryAi(detailRecord)"
            type="outline"
            @click="handleRetryAi(detailRecord, true)"
          >
            <template #icon><icon-refresh /></template>
            重新 AI 检测
          </a-button>
          <a-button
            v-if="needsManualAid(detailRecord)"
            type="primary"
            class="btn-detail-disposition"
            @click="detailVisible = false; openManualJudge(detailRecord)"
          >
            <template #icon><icon-check-circle /></template>
            转人工辅助检查
          </a-button>
          <a-button
            v-else-if="detailRecord.inspectResult !== 'PASS'"
            type="primary"
            status="warning"
            class="btn-detail-disposition"
            @click="jumpToDisposition(detailRecord)"
          >
            <template #icon><icon-tool /></template>
            转入返修处置
          </a-button>
        </div>
      </div>
    </a-modal>

    <!-- 返修处置弹窗（专业级异常流转处理） -->
    <a-modal
      v-model:visible="dispositionVisible"
      title="质检异常返修处置"
      :width="620"
      :ok-loading="dispositionLoading"
      unmount-on-close
      class="disposition-modal"
      @ok="submitDisposition"
      @cancel="dispositionVisible = false"
    >
      <div class="disposition-workbench">
        <!-- 1. 当前被处置单据的生产背景卡片 -->
        <div v-if="dispositionRecord" class="target-summary-card">
          <div class="target-row-main">
            <span class="target-no mono">{{ dispositionRecord.recordNo }}</span>
            <span class="target-product strong">{{ dispositionRecord.productStyleNo || '' }} {{ dispositionRecord.productName || '' }}</span>
            <span class="target-stage-tag">{{ stageLabel(dispositionRecord.inspectType) }} · {{ dispositionRecord.stepName || '质控工序' }}</span>
          </div>
          <div class="target-row-sub">
            <span>工单: <strong class="mono">{{ dispositionRecord.taskNo || '-' }}</strong></span>
            <span>床扎: <strong class="mono">{{ dispositionRecord.bedNo || '-' }}床 / {{ dispositionRecord.bundleNo || '-' }}扎</strong></span>
            <span>抽检/不良: <strong class="mono">{{ dispositionRecord.sampleQty }} 件 / <span class="bad">{{ dispositionRecord.defectQty }} 件</span></strong></span>
            <span>原结论: <strong :class="resultClassOf(dispositionRecord.inspectResult)">{{ resultLabel(dispositionRecord.inspectResult) }}</strong></span>
          </div>
        </div>

        <!-- 人工辅助检查时展示现场实拍照片，供质检员看图判定 -->
        <div v-if="manualJudgePhotos.length" class="manual-photo-box">
          <div class="manual-photo-head">
            <span class="manual-photo-title">现场实拍照片 ({{ manualJudgePhotos.length }}张) · 请据此判定</span>
          </div>
          <div class="evidence-gallery">
            <a-image-preview-group>
              <a-image
                v-for="(url, i) in manualJudgePhotos"
                :key="i"
                :src="url"
                :width="110"
                :height="110"
                fit="cover"
                class="evidence-thumb"
              />
            </a-image-preview-group>
          </div>
        </div>

        <a-form :model="dispositionForm" layout="vertical" class="disposition-form">
          <!-- 2. 处置后判定结果 -->
          <a-form-item label="处置后判定结果 (最终检验结论)" required>
            <div class="decision-cards-grid">
              <div
                class="decision-card"
                :class="{ active: dispositionForm.inspectResult === 'PASS', pass: true }"
                @click="dispositionForm.inspectResult = 'PASS'"
              >
                <div class="d-head">
                  <icon-check-circle-fill class="d-ico pass" />
                  <span class="d-title">合格放行</span>
                </div>
                <div class="d-desc">已修复或让步接收，准予放行下道工序</div>
              </div>

              <div
                class="decision-card"
                :class="{ active: dispositionForm.inspectResult === 'REWORK', rework: true }"
                @click="dispositionForm.inspectResult = 'REWORK'"
              >
                <div class="d-head">
                  <icon-exclamation-circle-fill class="d-ico rework" />
                  <span class="d-title">返修返工</span>
                </div>
                <div class="d-desc">需退回原缝制/整烫工位拆线或重做</div>
              </div>

              <div
                class="decision-card"
                :class="{ active: dispositionForm.inspectResult === 'SCRAP', scrap: true }"
                @click="dispositionForm.inspectResult = 'SCRAP'"
              >
                <div class="d-head">
                  <icon-close-circle-fill class="d-ico scrap" />
                  <span class="d-title">报废</span>
                </div>
                <div class="d-desc">严重破损/色差无法修复，做报废处理</div>
              </div>

              <div
                class="decision-card"
                :class="{ active: dispositionForm.inspectResult === 'PENDING', pending: true }"
                @click="dispositionForm.inspectResult = 'PENDING'"
              >
                <div class="d-head">
                  <icon-sync class="d-ico pending" />
                  <span class="d-title">待复检</span>
                </div>
                <div class="d-desc">工件已通知返工，等待质检员二次验收</div>
              </div>
            </div>
          </a-form-item>

          <!-- 3. 不良项返工状态 -->
          <a-form-item label="不良明细返工流转状态 (同步更新单据下全部不良项)">
            <a-select v-model="dispositionForm.reworkStatus" allow-clear placeholder="请选择不良明细项流转状态">
              <a-option value="PENDING">
                <span class="opt-label warn">⏳ 待返修（已下发返工指令）</span>
              </a-option>
              <a-option value="RESOLVED">
                <span class="opt-label pass">✓ 已返修解决（返修完毕且复检通过）</span>
              </a-option>
              <a-option value="NONE">
                <span class="opt-label">无需返修（轻微疵点放行或直接报废）</span>
              </a-option>
            </a-select>
          </a-form-item>

          <!-- 4. 处理意见 / 返修要求 (带车间高频常用模板) -->
          <a-form-item label="处理意见 / 返修要求" required>
            <div class="quick-disposition-templates">
              <span class="tpl-lbl">车间常用处置模板:</span>
              <div class="tpl-chips">
                <span class="tpl-chip" @click="applyDispositionTpl('已重新压线调校，复检合格放行')">+ 压线调校合格放行</span>
                <span class="tpl-chip" @click="applyDispositionTpl('领口平整度不良，已交由烫台重新整烫')">+ 烫台重新整烫</span>
                <span class="tpl-chip" @click="applyDispositionTpl('裁片刀口偏差较大，已退回裁剪组重新配片')">+ 退裁剪组重新配片</span>
                <span class="tpl-chip" @click="applyDispositionTpl('跳线脱节，责成车缝工位拆线重车')">+ 车缝拆线重车</span>
                <span class="tpl-chip" @click="applyDispositionTpl('污渍不可清洗，裁片已裁损报废')">+ 污渍不可清洗报废</span>
              </div>
            </div>
            <a-textarea
              v-model="dispositionForm.disposition"
              :rows="3"
              placeholder="请明确填写返工工序、责任人员、整改要求或复核放行依据..."
              class="disposition-textarea"
            />
          </a-form-item>
        </a-form>
      </div>
    </a-modal>

    <!-- 车间质检录入工作台（100%还原原型设计与结构） -->
    <a-modal
      v-model:visible="entryVisible"
      :width="1280"
      :footer="false"
      :closable="false"
      unmount-on-close
      class="qc-workbench-proto-modal"
      :body-style="{ padding: '16px 20px 20px', background: '#f0f2f5' }"
      :mask-closable="false"
      :header="false"
    >
      <div class="workbench-proto-container">
        <!-- 顶栏：系统标识与退出按钮 -->
        <div class="proto-top-bar">
          <div class="proto-top-left">
            <div class="proto-logo-badge">MES</div>
            <span class="proto-logo-title">车间质检工作台</span>
            <span class="proto-logo-sub">· 现场实物确权报工</span>
          </div>
          <button type="button" class="proto-btn-close" @click="entryVisible = false">×</button>
        </div>

        <!-- 卡片 1：工段门禁、扫码寻单与实物生产资产 -->
        <section class="proto-card">
          <!-- 第一行：工段门禁、扫码输入与检验员 -->
          <div class="proto-op-grid">
            <!-- 扫码输入 (扫码枪光标驻留) -->
            <div class="proto-op-cell cell-scan">
              <span class="proto-lbl">扫码识别 · 报检单号:</span>
              <div class="proto-scan-wrap">
                <input
                  v-model="entryForm.taskNo"
                  type="text"
                  placeholder="扫码枪扫菲票二维码 / 输入扎包单号..."
                  class="form-input-pc proto-scan-input mono font-bold"
                  @keydown.enter="onBarcodeScan"
                />
                <button
                  type="button"
                  @click="onBarcodeScan"
                  class="proto-btn-ident"
                >
                  识别带入
                </button>
              </div>
              <span class="proto-scan-hint">支持扫码枪回车带入</span>
            </div>

            <!-- 检验工段门禁 (切换工段自动锁定末尾质控点与质检方案) -->
            <div class="proto-op-cell cell-stage">
              <span class="proto-lbl required">检验工段:</span>
              <select
                v-model="entryStage"
                @change="onStageChange($event.target.value)"
                class="form-input-pc proto-stage-select font-bold"
              >
                <option value="CUT">裁剪工段 (裁片完工尾检)</option>
                <option value="SEW">车缝工段 (半成品流水线下线中检)</option>
                <option value="PACK">后道工段 (成品整烫包装总检)</option>
              </select>
            </div>

            <!-- 对应质控节点 (只读展示，系统自动根据工段末尾锁定) -->
            <div class="proto-op-cell cell-step">
              <span class="proto-lbl-muted">质控节点:</span>
              <span class="proto-step-badge">
                {{ currentDisplayStepName }}
              </span>
            </div>

            <!-- 检验员 (从质检部门真实人员选取) -->
            <div class="proto-op-cell cell-inspector">
              <span class="proto-lbl required">检验员:</span>
              <select
                v-model="selectedInspectorId"
                @change="onInspectorChange(Number($event.target.value))"
                class="form-input-pc proto-inspector-select"
              >
                <option v-for="ins in inspectorList" :key="ins.userId" :value="ins.userId">
                  {{ ins.displayText }}
                </option>
              </select>
            </div>
          </div>

          <!-- 第二行：扎单数据库真实查出信息 -->
          <div class="proto-asset-box">
            <div class="proto-asset-head">
              <div class="proto-asset-title">
                <span class="proto-green-dot"></span>
                <span class="font-bold text-slate-700">扎单识别生产信息</span>
                <span class="proto-asset-note">(系统已根据扎包条码查出床扎、款号与辅料 BOM)</span>
              </div>
              <span class="proto-order-no">工单: {{ currentWorkOrderNo }}</span>
            </div>

            <div class="proto-asset-grid">
              <div class="proto-asset-cell">
                <span class="k">产品编码 / 扎号</span>
                <span v-if="entryForm.productNumber" class="v mono font-bold">
                  {{ entryForm.productNumber }} · 第 {{ entryForm.bundleNo || '-' }} 扎 ({{ entryForm.bedNo || '-' }}床)
                </span>
                <span v-else class="v text-muted">待扫码带入</span>
              </div>
              <div class="proto-asset-cell">
                <span class="k">产品名称 / 款色尺码</span>
                <span v-if="entryForm.productName" class="v font-bold">
                  {{ entryForm.productName }} <span v-if="entryForm.colorName || entryForm.sizeCode" class="text-slate-500 font-normal">({{ [entryForm.colorName, entryForm.sizeCode].filter(Boolean).join(' · ') }})</span>
                </span>
                <span v-else class="v text-muted">待扫码带入</span>
              </div>
              <div class="proto-asset-cell">
                <span class="k">BOM 编码</span>
                <span v-if="entryForm.bomNumber" class="v mono font-bold">
                  {{ entryForm.bomNumber }}
                </span>
                <span v-else class="v text-muted">待扫码带入</span>
              </div>
              <div class="proto-asset-cell">
                <span class="k">BOM 面辅料名称</span>
                <span v-if="entryForm.bomName" class="v font-bold truncate" :title="entryForm.bomName">
                  {{ entryForm.bomName }}
                </span>
                <span v-else class="v text-muted">待扫码带入</span>
              </div>
            </div>
          </div>
        </section>

        <!-- 卡片 2：本扎数量与方案规则抽检核定 (无需手动选方案，工段直接带出) -->
        <section class="proto-card">
          <div class="proto-sampling-row">
            <div class="proto-sampling-left">
              <!-- 本扎报检量 -->
              <div class="proto-op-cell">
                <span class="proto-lbl">本扎报检量:</span>
                <div class="proto-batch-qty-box">
                  <span>{{ entryForm.totalBatchQty > 0 ? entryForm.totalBatchQty : '--' }}</span> 件
                </div>
                <span class="proto-sub-note">(扫码后自动带出本扎实际件数)</span>
              </div>

              <!-- 实际抽检数 -->
              <div class="proto-op-cell">
                <span class="proto-lbl required">实际抽检数:</span>
                <div class="proto-stepper">
                  <button type="button" :disabled="!entryForm.totalBatchQty" @click="adjustSample(-1)">-</button>
                  <input v-model.number="entryForm.sampleQty" type="number" :disabled="!entryForm.totalBatchQty" @change="onSampleChange" />
                  <button type="button" :disabled="!entryForm.totalBatchQty" @click="adjustSample(1)">+</button>
                </div>
                <span class="proto-unit">件</span>
              </div>
            </div>

            <!-- 方案对齐说明 -->
            <div class="proto-rule-info">
              <template v-if="entryForm.totalBatchQty > 0 && entryPlanRule">
                <span>方案抽检标准: <b class="proto-rule-name">{{ sampleRuleText || '固定比例 (10%)' }}</b></span>
                <span class="proto-divider">|</span>
                <span>每包建议抽检: <b class="proto-should-sample">{{ suggestedSampleQty || entryForm.sampleQty || 5 }} 件</b></span>
                <span class="proto-aligned-tag">
                  ✓ 抽样比例与质检方案已精准对齐
                </span>
              </template>
              <template v-else>
                <span class="text-slate-400">请先在上方扫码枪扫菲票或输入扎单号</span>
              </template>
            </div>
          </div>
        </section>

        <!-- 卡片 3：质检标准执行明细 (纯正PC高密度两态卡片行) -->
        <section class="proto-card">
          <div class="proto-table-head">
            <div class="proto-head-left">
              <h3 class="proto-head-title">质检标准执行明细</h3>
              <span class="proto-head-count">检验标准共 {{ entryForm.details.length }} 项</span>
              <span class="proto-head-tip">
                默认全部合格通过；若发现不良，直接点选右侧分段开关的「不良」即可录入缺陷件数与拍照凭证
              </span>
            </div>

            <button
              v-if="entryForm.details.length"
              type="button"
              @click="markAllPassed"
              class="proto-btn-allpass"
            >
              <svg class="pass-ico" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M5 13l4 4L19 7"></path></svg>
              当前已全部合格
            </button>
          </div>

          <!-- 质检行卡片容器 -->
          <div class="proto-rows-wrap">
            <template v-if="entryForm.productNumber || entryForm.taskNo">
              <div
                v-for="(row, idx) in entryForm.details"
                :key="row.qcItemId"
                :class="['proto-card-row', { 'is-defect': row.hasDefect }]"
              >
                <div class="proto-row-left">
                  <div class="proto-row-meta">
                    <span class="proto-row-idx">{{ String(idx + 1).padStart(2, '0') }}</span>
                    <span class="proto-row-name">{{ row.itemName }}</span>
                    <span
                      :class="[
                        'proto-row-tag',
                        row.grade === 'CRITICAL' ? 'tag-crit' : row.grade === 'MAJOR' ? 'tag-maj' : 'tag-min'
                      ]"
                    >
                      {{ row.grade === 'CRITICAL' ? '致命缺陷项' : row.grade === 'MAJOR' ? '严重缺陷项' : '轻微缺陷项' }}
                    </span>
                    <span class="proto-row-code mono">{{ row.itemCode }}</span>
                    <span class="proto-row-ac">允收 Ac &lt;= {{ row.allowDefectQty ?? 1 }} 件</span>
                  </div>
                  <div class="proto-row-desc">{{ row.standardDesc || '按工序技术规范要求合格执行' }}</div>
                </div>

                <div class="proto-row-right">
                  <div class="segmented-btn-group">
                    <button
                      type="button"
                      @click="setRowStatus(row, 'PASS')"
                      :class="['btn-segmented', !row.hasDefect ? 'active-pass' : 'inactive']"
                    >
                      <span>✓</span> 合格
                    </button>
                    <button
                      type="button"
                      @click="setRowStatus(row, 'DEFECT')"
                      :class="['btn-segmented', row.hasDefect ? 'active-defect' : 'inactive']"
                    >
                      <span>✕</span> 不良
                    </button>
                  </div>

                  <div
                    v-if="row.hasDefect"
                    @click="openDefectModal(row)"
                    class="proto-defect-badge"
                  >
                    <span>不良 <b>{{ row.defectQty }}</b> 件: {{ row.defectReason || '未填写原因' }}</span>
                    <span class="proto-btn-modify">修改</span>
                  </div>
                </div>
              </div>

              <div v-if="!entryForm.details.length" class="proto-empty-items">
                正在加载当前工段质检标准项...
              </div>
            </template>

            <!-- 尚未扫码带入扎单时的待机空态 -->
            <div v-else class="proto-empty-standby">
              <div class="standby-icon">📦</div>
              <div class="standby-title">等待扫码识别扎单</div>
              <div class="standby-desc">
                请先在上方使用扫码枪扫描菲票二维码或输入扎包单号，系统将自动核查床扎并联动带出适用质检标准。
              </div>
            </div>
          </div>
        </section>

        <!-- 卡片 4：底部实时判定看板与最终处置流转 -->
        <section class="proto-card">
          <!-- 第一行：质量统计指示与系统判定建议 -->
          <div class="proto-foot-stats">
            <!-- 缺陷指标统计 -->
            <div class="proto-stat-items">
              <span>致命 <b class="mono">{{ criticalQty }}</b></span>
              <span>严重 <b class="mono">{{ majorQty }}</b></span>
              <span>轻微 <b class="mono">{{ minorQty }}</b></span>
              <span class="proto-total-badge">
                合计不良 <b class="mono">{{ totalDefectQty }}</b> 件
              </span>
              <span>不良率: <b class="mono">{{ defectRate }}%</b></span>
            </div>

            <!-- 系统判定建议 -->
            <div class="proto-judge-suggest">
              <span class="judge-dot" :class="suggestResult === 'PASS' ? 'dot-pass' : 'dot-warn'"></span>
              <span class="judge-lbl">系统判定建议:</span>
              <span class="judge-val" :class="suggestResult === 'PASS' ? 'text-pass' : 'text-warn'">{{ resultLabel(suggestResult) }}</span>
              <span class="judge-explain">— {{ suggestResult === 'PASS' ? '所有检验项均在允收标准内，建议合格放行' : '检测到不良项超出允收范围，建议处置流转' }}</span>
            </div>
          </div>

          <!-- 第二行：最终结论选择与提交按钮 -->
          <div class="proto-foot-actions">
            <!-- 最终结论三选一单选组 -->
            <div class="proto-result-group">
              <span class="proto-result-lbl">最终结论:</span>
              <div class="proto-result-btns">
                <button
                  type="button"
                  @click="entryForm.inspectResult = 'PASS'"
                  :class="['proto-res-btn', { active: entryForm.inspectResult === 'PASS', 'res-pass': entryForm.inspectResult === 'PASS' }]"
                >
                  合格放行
                </button>
                <button
                  type="button"
                  @click="entryForm.inspectResult = 'REWORK'"
                  :class="['proto-res-btn', { active: entryForm.inspectResult === 'REWORK', 'res-rework': entryForm.inspectResult === 'REWORK' }]"
                >
                  返修返工
                </button>
                <button
                  type="button"
                  @click="entryForm.inspectResult = 'SCRAP'"
                  :class="['proto-res-btn', { active: entryForm.inspectResult === 'SCRAP', 'res-scrap': entryForm.inspectResult === 'SCRAP' }]"
                >
                  报废
                </button>
              </div>
            </div>

            <!-- 操作按钮组 -->
            <div class="proto-action-btns">
              <button
                type="button"
                @click="resetEntry"
                class="proto-btn-reset"
              >
                <svg class="btn-ico" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"></path></svg>
                重置单据
              </button>
              <button
                type="button"
                :disabled="submitLoading || !entryForm.taskNo || !entryForm.planId"
                @click="submitEntry"
                class="proto-btn-submit"
              >
                <svg class="btn-ico" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7"></path></svg>
                {{ submitLoading ? '正在提交...' : '提交检验记录' }}
              </button>
            </div>
          </div>
        </section>
      </div>
    </a-modal>

    <!-- 独立弹窗：登记不良缺陷明细 -->
    <a-modal
      v-model:visible="defectModalVisible"
      :title="`登记不良缺陷 - ${currentDefectRow?.itemName || '检验项'}`"
      :width="540"
      :footer="true"
      :mask-closable="false"
      class="defect-detail-modal"
    >
      <div v-if="currentDefectRow" class="defect-modal-body">
        <!-- 顶部质检项标准与严重度提示 -->
        <div class="defect-item-hero">
          <div class="hero-header">
            <span class="hero-name">{{ currentDefectRow.itemName }}</span>
            <span class="hero-code mono">{{ currentDefectRow.itemCode }}</span>
            <span class="grade-pill" :class="gradeClassOf(currentDefectRow.grade)">
              {{ gradeName(currentDefectRow.grade) }}
            </span>
          </div>
          <div class="hero-std">
            <span class="lbl">判定标准:</span>
            <span class="val">{{ currentDefectRow.standardDesc || '按工序技术规范要求合格执行' }}</span>
          </div>
          <div class="hero-ac">
            <span class="ac-tag" :class="{ warn: currentDefectRow.allowDefectQty > 0 }">
              允收标准 Ac: {{ currentDefectRow.allowDefectQty ?? 0 }} 件
            </span>
            <span class="sample-scope">当前抽检总数: {{ entryForm.sampleQty || 1 }} 件</span>
          </div>
        </div>

        <div class="defect-form-block">
          <!-- 不良件数 -->
          <div class="defect-field-row">
            <label class="defect-field-lbl required">不良品数量 (件):</label>
            <div class="field-qty-stepper">
              <a-input-number
                v-model="defectForm.defectQty"
                :min="1"
                :max="entryForm.sampleQty || 9999"
                size="large"
                class="stepper-input"
              />
              <span class="stepper-tip">
                最大不得超过实际抽检总数 ({{ entryForm.sampleQty || 1 }} 件)
              </span>
            </div>
          </div>

          <!-- 不良原因与常用标签 -->
          <div class="defect-field-row">
            <label class="defect-field-lbl required">不良原因 / 缺陷现象:</label>
            <div class="quick-tags-box">
              <span class="quick-title">常用缺陷快捷选择:</span>
              <div class="tags-list">
                <span
                  v-for="tag in commonDefectTags"
                  :key="tag"
                  class="defect-tag-chip"
                  @click="applyReasonTag(tag)"
                >
                  + {{ tag }}
                </span>
              </div>
            </div>
            <a-textarea
              v-model="defectForm.defectReason"
              :rows="3"
              placeholder="请输入或点选缺陷现象描述，如：跳线 2 处、左侧下摆缝制严重起皱等..."
              allow-clear
              class="defect-textarea"
            />
          </div>

          <!-- 现场凭证拍照 -->
          <div class="defect-field-row">
            <label class="defect-field-lbl">现场照片 / 凭证 (选填):</label>
            <div class="photo-upload-gallery">
              <div
                v-for="(url, idx) in defectForm.photoUrls"
                :key="idx"
                class="photo-thumb-card"
              >
                <img :src="url" alt="凭证" class="thumb-img" />
                <button type="button" class="btn-del-photo" @click="removeDefectPhoto(idx)">×</button>
              </div>
              <a-upload
                :show-file-list="false"
                :multiple="true"
                :custom-request="handleDefectUpload"
                accept="image/*"
              >
                <div class="btn-upload-tile">
                  <icon-camera class="cam-icon" />
                  <span class="upload-text">拍照 / 上传</span>
                </div>
              </a-upload>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <div class="defect-modal-footer">
          <a-button @click="cancelDefectModal">取消</a-button>
          <a-button type="primary" status="danger" class="btn-confirm-defect" @click="saveDefectModal">
            确认登记缺陷
          </a-button>
        </div>
      </template>
    </a-modal>

    <template #footer>
      <a-pagination
        :total="totalCount"
        :current="pagination.pageNo"
        :page-size="pagination.pageSize"
        :page-size-options="[10, 20, 50]"
        show-total
        show-jumper
        show-page-size
        @change="onPageChange"
        @page-size-change="onPageSizeChange"
      />
    </template>
  </PageLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Message } from '@arco-design/web-vue'
import PageLayout from '@/components/PageLayout.vue'
import {
  IconPlus,
  IconRefresh,
  IconSearch,
  IconEye,
  IconTool,
  IconEdit,
  IconSync,
  IconCamera,
  IconUp,
  IconDown,
  IconFile,
  IconStorage,
  IconBug,
  IconFilter,
  IconFire,
  IconCheck,
  IconExclamation,
  IconExclamationCircle,
  IconUser,
  IconClockCircle,
  IconCheckCircle,
  IconCheckCircleFill,
  IconExclamationCircleFill,
  IconCloseCircleFill,
  IconClose
} from '@arco-design/web-vue/es/icon'
import {
  fetchQcRecords,
  fetchQcRecordSummary,
  fetchQcRecordDetail,
  submitQcRecord,
  updateQcDisposition,
  retryAiInspect,
  fetchQcPlanDetail,
  matchQcPlan,
  lookupProductionContext,
  fetchInspectors,
  scanQcBundle
} from '@/api/qc'
import { fetchProcessList, fetchCandidateRoutings, fetchRoutingDetail, fetchProcessCategories } from '@/api/bom'
import { getProfile, uploadFile } from '@/api/http'
import { stageLabel as enumStageLabel, enumLabel, enumTone } from '@/utils/enums'

const recordList = ref([])
const loading = ref(false)
const totalCount = ref(0)
const summary = reactive({
  inspectBatchCount: 0,
  totalSampleQty: 0,
  qualifiedRate: 0,
  totalDefectQty: 0,
  defectBatchCount: 0,
  pendingReworkCount: 0,
  worstStage: null,
  topDefect: null,
  topDefects: []
})

// 看板折叠 / 下钻（点击卡片即筛选下方表格，再次点击取消）
const boardCollapsed = ref(true)
const drillMode = ref('') // '' | 'defect' | 'stage'

const pagination = reactive({ pageNo: 1, pageSize: 15 })
const searchInspectType = ref(undefined)
const searchResult = ref(undefined)
const searchKeyword = ref('')
const searchStartTime = ref('')
const searchEndTime = ref('')
const searchDateRange = ref([])

const detailVisible = ref(false)
const detailRecord = ref(null)
const parsedAiScore = computed(() => {
  if (!detailRecord.value?.aiResultJson) return null
  try {
    const obj = JSON.parse(detailRecord.value.aiResultJson)
    return obj.score ?? null
  } catch (_) {
    return null
  }
})

const dispositionVisible = ref(false)
const dispositionLoading = ref(false)
const dispositionId = ref(null)
const dispositionRecord = ref(null)
const manualJudgePhotos = ref([])
const dispositionForm = reactive({ inspectResult: 'REWORK', reworkStatus: '', disposition: '' })

const entryVisible = ref(false)
const submitLoading = ref(false)
const matchLoading = ref(false)
const matchedPlans = ref([])
const processOptions = ref([])
const entryStage = ref('PACK')
const entryStepId = ref(undefined)
// 工艺路线挂载方案：录入时优先读取工序节点的 qcPlanId
const routingOptions = ref([])
const entryRoutingId = ref(undefined)
const routingLoading = ref(false)
const routingStepOptions = ref([])
const entryRoutingStepKey = ref(undefined)
const planSourceHint = ref('')
// 检验员下拉列表（来自数据库质检部门真实人员）
const inspectorList = ref([])
const selectedInspectorId = ref(undefined)
// 抽检规则（作业指导）：从方案带出，供检验员照此执行，不强制覆盖实际抽检数
const entryPlanRule = ref(null)
const entryRoutingName = computed(() => routingOptions.value.find(r => r.id === entryRoutingId.value)?.routingName || '')

const entryForm = reactive({
  planId: null,
  taskNo: '',
  productNumber: '',
  productName: '',
  bomNumber: '',
  bomName: '',
  productStyleNo: '',
  bedNo: '',
  bundleNo: '',
  routingStepId: null,
  stepName: '',
  inspectType: '',
  planInspectType: '',
  totalBatchQty: 0,
  sampleQty: 0,
  inspectorName: '',
  inspectResult: 'PASS',
  disposition: '',
  details: []
})

// 合格率三档：>=98 绿光充盈 / >=95 稳定 / <95 橙色预警
const rateLevel = computed(() => {
  const rate = Number(summary.qualifiedRate || 0)
  return rate >= 98 ? 'excellent' : (rate >= 95 ? 'normal' : 'warn')
})
const rateClass = computed(() => rateLevel.value === 'excellent' ? 'good' : (rateLevel.value === 'normal' ? 'good' : 'warn'))
const rateLevelClass = computed(() => 'rate-' + rateLevel.value)
const rateColor = computed(() => {
  if (rateLevel.value === 'excellent') return '#00b42a'
  if (rateLevel.value === 'normal') return '#165dff'
  return '#ff7d00'
})
const rateFootText = computed(() => {
  if (rateLevel.value === 'excellent') return '品质达标 · 绿光充盈'
  if (rateLevel.value === 'normal') return '品质稳定 · 持续观察'
  return '低于 95% · 橙色预警'
})

// 环形健康度：r=18 → 周长 2πr ≈ 113.1
const RING_R = 18
const ringCircumference = 2 * Math.PI * RING_R
const ringOffset = computed(() => {
  const rate = Math.min(100, Math.max(0, Number(summary.qualifiedRate || 0)))
  return ringCircumference * (1 - rate / 100)
})

// 质量诊断占比（相对全厂不良总数）
function percentOf(part) {
  const total = Number(summary.totalDefectQty || 0)
  if (!total || !part) return 0
  return Math.round(Number(part) * 100 / total)
}
const worstStagePercent = computed(() => percentOf(summary.worstStage?.defectQty))
const topDefectPercent = computed(() => percentOf(summary.topDefect?.defectQty))

// 枚举口径统一来自 @/utils/enums（阶段/检验类型/结果/缺陷等级等）
function stageDotColor(stage) {
  if (!stage) return '#64748b'
  const c = String(stage).toUpperCase()
  if (c.includes('CUT')) return '#ca8a04'
  if (c.includes('SEW')) return '#16a34a'
  if (c.includes('IRON')) return '#9333ea'
  if (c.includes('PACK')) return '#2563eb'
  if (c.includes('SAFE')) return '#dc2626'
  return '#64748b'
}

function typeLabel(type) {
  return enumLabel('stage', type)
}
function typeTagColor(type) {
  return enumTone('stage', type)
}
function inspectTypeLabel(type) {
  return enumLabel('inspectType', type)
}
function inspectTypeColor(type) {
  return enumTone('inspectType', type)
}
function resultLabel(result) {
  return enumLabel('inspectResult', result)
}
function resultClassOf(result) {
  if (result === 'PASS') return 'good'
  if (result === 'SCRAP') return 'bad'
  if (result === 'REWORK') return 'warn'
  return 'pending'
}

// AI 拍照快检且模型尚未快速给出结论（排队/识别中/识别失败）→ 需要人工辅助检查
// 判定依据用 aiStatus（只有 AI 快检会置非 NONE），不用 planInspectType（现已随质检方案带出，不再是 AI_PHOTO）
const MAX_AI_RETRY_COUNT = 3

function canRetryAi(record) {
  if (!record || !needsManualAid(record)) return false
  return Number(record.aiRetryCount || 0) < MAX_AI_RETRY_COUNT
}

async function handleRetryAi(record, closeDetail = false) {
  if (!record?.id) return
  try {
    await retryAiInspect(record.id)
    Message.success('已重新提交 AI 检测，请稍后刷新查看结果')
    if (closeDetail) detailVisible.value = false
    loadRecords()
  } catch (e) {
    Message.error(e?.message || '重新调用 AI 检测失败')
  }
}

function needsManualAid(record) {
  if (!record || !record.aiStatus || record.aiStatus === 'NONE') return false
  return ['PENDING', 'PROCESSING', 'FAILED'].includes(record.aiStatus)
}
function gradeName(grade) {
  return enumLabel('grade', grade)
}
function gradeClassOf(grade) {
  if (grade === 'CRITICAL') return 'grade-critical'
  if (grade === 'MAJOR') return 'grade-major'
  if (grade === 'MINOR') return 'grade-minor'
  return ''
}
// 工艺工段字典：检验阶段的名称来源，与工艺路线保持一致
const workSections = ref([])
async function loadWorkSections() {
  try {
    const res = await fetchProcessCategories()
    const rows = Array.isArray(res) ? res : (res?.data || res?.records || [])
    workSections.value = (rows || []).filter(c => Number(c.status ?? 1) === 1)
  } catch (_) {
    workSections.value = []
  }
}

function stageLabel(stage) {
  return enumStageLabel(stage, workSections.value)
}
function reworkLabel(status) {
  return enumLabel('reworkStatus', status)
}
function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').substring(0, 16)
}
function parsePhotos(photoUrls) {
  if (!photoUrls) return []
  if (Array.isArray(photoUrls)) return photoUrls
  try {
    const parsed = JSON.parse(photoUrls)
    return Array.isArray(parsed) ? parsed : []
  } catch (_) {
    return []
  }
}

function buildParams() {
  // 下钻时覆盖对应筛选条件，取消后恢复用户手选值
  const effectiveStage = drillMode.value === 'stage'
    ? (summary.worstStage?.stage || searchInspectType.value)
    : searchInspectType.value
  return {
    pageNo: pagination.pageNo,
    pageSize: pagination.pageSize,
    taskNo: searchKeyword.value?.trim() || undefined,
    styleNo: searchKeyword.value?.trim() || undefined,
    inspectResult: searchResult.value || undefined,
    inspectType: effectiveStage || undefined,
    defectOnly: drillMode.value === 'defect' ? true : undefined,
    startTime: searchStartTime.value || undefined,
    endTime: searchEndTime.value || undefined
  }
}

function toggleDrill(mode) {
  if (mode === 'stage' && !summary.worstStage?.stage) return
  drillMode.value = drillMode.value === mode ? '' : mode
  pagination.pageNo = 1
  fetchList()
}

async function fetchList() {
  loading.value = true
  try {
    const res = await fetchQcRecords(buildParams())
    recordList.value = res?.records || []
    totalCount.value = res?.total || 0
  } catch (err) {
    Message.error('加载质检台账失败: ' + (err.message || '网络异常'))
  } finally {
    loading.value = false
  }
}

async function fetchSummary() {
  try {
    const res = await fetchQcRecordSummary({
      taskNo: searchKeyword.value?.trim() || undefined,
      startTime: searchStartTime.value || undefined,
      endTime: searchEndTime.value || undefined
    })
    if (res) Object.assign(summary, res)
  } catch (_) {
    // 统计失败不影响主列表
  }
}

function onDateChange(vals) {
  searchStartTime.value = vals?.[0] || ''
  searchEndTime.value = vals?.[1] || ''
  handleFilterChange()
}
function onStageSelectChange() {
  if (drillMode.value === 'stage') drillMode.value = ''
  handleFilterChange()
}
function handleFilterChange() {
  pagination.pageNo = 1
  fetchList()
  fetchSummary()
}
function handleSearch() { handleFilterChange() }
function handleReset() {
  searchInspectType.value = undefined
  searchResult.value = undefined
  searchKeyword.value = ''
  searchStartTime.value = ''
  searchEndTime.value = ''
  searchDateRange.value = []
  drillMode.value = ''
  handleFilterChange()
}
function onPageChange(page) { pagination.pageNo = page; fetchList() }
function onPageSizeChange(size) { pagination.pageSize = size; pagination.pageNo = 1; fetchList() }

async function openDetailDrawer(record) {
  try {
    const res = await fetchQcRecordDetail(record.id)
    detailRecord.value = res || record
    detailVisible.value = true
  } catch (err) {
    Message.error('加载质检详情失败: ' + (err.message || '网络异常'))
  }
}

function openDisposition(record) {
  dispositionRecord.value = record
  dispositionId.value = record.id
  manualJudgePhotos.value = []
  dispositionForm.inspectResult = record.inspectResult || 'REWORK'
  dispositionForm.reworkStatus = ''
  dispositionForm.disposition = record.disposition || ''
  dispositionVisible.value = true
}

// AI 快检未出结果时的人工辅助检查入口：复用处置弹窗，默认合格放行，要求填写查验依据
async function openManualJudge(record) {
  dispositionRecord.value = record
  dispositionId.value = record.id
  dispositionForm.inspectResult = record.inspectResult === 'PENDING' ? 'PASS' : (record.inspectResult || 'PASS')
  dispositionForm.reworkStatus = ''
  dispositionForm.disposition = '[人工辅助检查] AI 未及时给出结论，经人工查验现场照片与实物：'
  dispositionVisible.value = true

  // 加载现场实拍照片，人工判定必须能看到图
  manualJudgePhotos.value = []
  try {
    const detail = await fetchQcRecordDetail(record.id)
    const photos = []
    for (const d of detail?.details || []) {
      for (const url of parsePhotos(d.photoUrls)) {
        if (!photos.includes(url)) photos.push(url)
      }
    }
    manualJudgePhotos.value = photos
  } catch (err) {
    console.warn('[人工辅助检查] 加载现场照片失败:', err)
  }
}

function jumpToDisposition(record) {
  detailVisible.value = false
  openDisposition(record)
}

function applyDispositionTpl(text) {
  if (!dispositionForm.disposition) {
    dispositionForm.disposition = text
  } else {
    dispositionForm.disposition = `${dispositionForm.disposition}；${text}`
  }
}

async function submitDisposition() {
  dispositionLoading.value = true
  try {
    const payload = {
      disposition: dispositionForm.disposition,
      inspectResult: dispositionForm.inspectResult,
      reworkStatus: dispositionForm.reworkStatus || undefined
    }
    // AI 快检单经人工辅助检查后回写 aiStatus=MANUAL，阻断后台 worker 再用 AI 结果覆盖
    const isManualAid = needsManualAid(dispositionRecord.value)
    if (isManualAid) {
      payload.aiStatus = 'MANUAL'
    }
    await updateQcDisposition(dispositionId.value, payload)
    Message.success(isManualAid ? '人工辅助检查已保存' : '返修处置已保存')
    dispositionVisible.value = false
    fetchList()
  } catch (err) {
    Message.error('处置保存失败: ' + (err.message || '网络异常'))
  } finally {
    dispositionLoading.value = false
  }
}

// 工段末端标准质控点预设映射（Stage-Gate 工业门禁标准）
const STAGE_DEFAULT_QC_STEPS = {
  CUT: { stepName: '自动裁床裁片检验', stepCode: 'PROC_CUT_QC' },
  SEW: { stepName: '车缝半成品流水线中检', stepCode: 'PROC_SEW_QC' },
  PACK: { stepName: '成品包装整烫总检', stepCode: 'PROC_PACK_QC' },
  IRON: { stepName: '成衣大身立体整烫', stepCode: 'PROC_IRON_QC' },
  SAFETY: { stepName: '金属断针与检针检验', stepCode: 'PROC_SAFETY_QC' }
}

function resetEntry() {
  entryForm.planId = null
  entryForm.taskNo = ''
  entryForm.cutPlanNo = ''
  entryForm.productNumber = ''
  entryForm.productName = ''
  entryForm.colorName = ''
  entryForm.sizeCode = ''
  entryForm.bomNumber = ''
  entryForm.bomName = ''
  entryForm.productStyleNo = ''
  entryForm.bedNo = ''
  entryForm.bundleNo = ''
  entryForm.routingStepId = null
  entryForm.stepName = ''
  entryForm.inspectType = ''
  entryForm.planInspectType = ''
  entryPlanRule.value = null
  entryForm.totalBatchQty = 0
  entryForm.sampleQty = 0
  entryForm.inspectorName = ''
  entryForm.inspectResult = 'PASS'
  entryForm.disposition = ''
  entryForm.details = []
  entryStage.value = 'PACK'
  entryStepId.value = undefined
  entryRoutingId.value = undefined
  entryRoutingStepKey.value = undefined
  routingStepOptions.value = []
  planSourceHint.value = ''
  matchedPlans.value = []
}

function onInspectorChange(userId) {
  const ins = inspectorList.value.find(i => i.userId === userId)
  if (ins) {
    entryForm.inspectorName = ins.displayText
  }
}

function onBatchQtyChange() {
  const batch = Number(entryForm.totalBatchQty || 0)
  if (batch <= 0) return
  const r = entryPlanRule.value
  if (!r) {
    entryForm.sampleQty = Math.ceil(batch * 0.15) || 5
    return
  }
  if (r.sampleType === 'FULL') {
    entryForm.sampleQty = batch
  } else if (r.sampleType === 'FIXED_QTY') {
    entryForm.sampleQty = Number(r.fixedSampleQty || 5)
  } else {
    const rate = Number(r.sampleRate || 15)
    entryForm.sampleQty = Math.ceil(batch * rate / 100) || 5
  }
  onSampleChange()
}

function adjustSample(delta) {
  let val = Number(entryForm.sampleQty || 5) + delta
  const max = Number(entryForm.totalBatchQty || 9999)
  if (val < 1) val = 1
  if (val > max) val = max
  entryForm.sampleQty = val
  onSampleChange()
}

const currentDisplayStepName = computed(() => {
  if (entryForm.stepName) return entryForm.stepName
  const preset = STAGE_DEFAULT_QC_STEPS[entryStage.value] || STAGE_DEFAULT_QC_STEPS.CUT
  return preset.stepName
})

const currentWorkOrderNo = computed(() => {
  if (entryForm.cutPlanNo) return entryForm.cutPlanNo
  if (entryForm.taskNo) return entryForm.taskNo
  return '待识别'
})

async function initStageGateWorkflow(stage) {
  entryStage.value = stage || 'PACK'
  entryForm.inspectType = entryStage.value

  // 1. 构建工序质控点候选
  let candidates = []
  if (routingStepOptions.value.length && entryRoutingId.value) {
    candidates = routingStepOptions.value
  } else {
    const preset = STAGE_DEFAULT_QC_STEPS[entryStage.value] || STAGE_DEFAULT_QC_STEPS.CUT
    candidates = [
      {
        tempKey: `k_${preset.stepCode}`,
        stepName: preset.stepName
      }
    ]
    processOptions.value.forEach(p => {
      if (Number(p.isQcPoint) === 1) {
        candidates.push({
          tempKey: `p_${p.id}`,
          id: p.id,
          stepName: p.processName || p.stepName
        })
      }
    })
  }

  const stepMap = new Map()
  candidates.forEach(c => stepMap.set(c.stepName, c))
  routingStepOptions.value = Array.from(stepMap.values())

  const targetStep = routingStepOptions.value[0]
  if (targetStep) {
    entryRoutingStepKey.value = targetStep.tempKey
    entryForm.routingStepId = targetStep.id || null
    entryForm.stepName = targetStep.stepName || ''
  }

  // 只有当已识别扎单或已录入产品/单号时，才拉取方案；未填扎单前不预载假方案与假检验项
  if (entryForm.productNumber || entryForm.taskNo) {
    await loadMatchedPlans(true)
  }
}

async function quickFillBundle(code) {
  entryForm.taskNo = code
  await onBarcodeScan()
}

async function openEntryDrawer() {
  resetEntry()
  entryVisible.value = true

  // 加载质检部门真实人员
  try {
    const res = await fetchInspectors()
    inspectorList.value = Array.isArray(res) ? res : []
    const profile = getProfile()
    const myInspector = inspectorList.value.find(i => i.realName === profile?.realName || i.username === profile?.username)
    if (myInspector) {
      selectedInspectorId.value = myInspector.userId
      entryForm.inspectorName = myInspector.displayText
    } else if (inspectorList.value.length > 0) {
      selectedInspectorId.value = inspectorList.value[0].userId
      entryForm.inspectorName = inspectorList.value[0].displayText
    }
  } catch (err) {
    console.error('加载质检员失败:', err)
  }

  const defaultStage = workSections.value?.[0]?.categoryCode || 'CUT'
  await initStageGateWorkflow(defaultStage)
}

async function onStageChange(stage) {
  await initStageGateWorkflow(stage)
}

/**
 * 扫码/输入工单或扎号后，自动识别并带出产品、BOM 及工艺路线等查看信息
 */
async function onBarcodeScan() {
  const code = entryForm.taskNo?.trim()
  if (!code) {
    Message.warning('请先输入或扫描扎包单号')
    return
  }
  try {
    const res = await scanQcBundle(code)
    if (res && res.found) {
      entryForm.taskNo = res.taskNo || code
      entryForm.cutPlanNo = res.cutPlanNo || ''
      entryForm.productNumber = res.productNumber || ''
      entryForm.productName = res.productName || ''
      entryForm.colorName = res.colorName || ''
      entryForm.sizeCode = res.sizeCode || ''
      entryForm.productStyleNo = res.productNumber || ''
      entryForm.bomNumber = res.bomNumber || ''
      entryForm.bomName = res.bomName || ''
      entryForm.bedNo = res.bedNo || ''
      entryForm.bundleNo = res.bundleNo || ''
      if (res.totalBatchQty) {
        entryForm.totalBatchQty = res.totalBatchQty
      } else {
        entryForm.totalBatchQty = 50
      }
      onBatchQtyChange()

      if (res.routingId) {
        entryRoutingId.value = res.routingId
        await onRoutingChange(res.routingId)
      } else {
        await loadMatchedPlans(true)
      }
      Message.success('已自动识别扎单，并精准带出产品、BOM 与质检标准方案')
      return
    }
  } catch (_) {}

  // 优雅回退：从已加载的工艺路线中智能联想
  const matchedRouting = routingOptions.value.find(r =>
    r.routingCode?.includes(code) || r.productNumber?.includes(code) || r.routingName?.includes(code)
  )
  if (matchedRouting) {
    entryForm.productNumber = matchedRouting.productNumber || code
    entryForm.productName = matchedRouting.productName || ''
    entryForm.productStyleNo = matchedRouting.productNumber || code
    entryRoutingId.value = matchedRouting.id
    await onRoutingChange(matchedRouting.id)
    Message.info(`已按单号联想工艺路线: ${matchedRouting.routingName}`)
  } else {
    Message.warning('未找到对应扎单信息，请确认扎单号是否正确')
  }
}

function onStepChange(val) {
  // 手选工序字典时，清掉路线节点挂载，避免两套来源互相干扰
  entryRoutingStepKey.value = undefined
  routingStepOptions.value = []
  planSourceHint.value = ''
  const step = processOptions.value.find(p => p.id === val)
  entryForm.routingStepId = val || null
  entryForm.stepName = step?.processName || step?.stepName || ''
  loadMatchedPlans()
}

/**
 * 选择工艺路线：拉取该路线下的 QC 质控点，供质检员选择具体工序节点
 */
async function onRoutingChange(routingId) {
  entryRoutingStepKey.value = undefined
  routingStepOptions.value = []
  planSourceHint.value = ''
  // 切换路线时清掉上一次节点带出的方案引用，但不强制清空款号/阶段
  entryForm.routingStepId = null
  entryForm.stepName = ''
  if (!routingId) {
    loadMatchedPlans()
    return
  }
  routingLoading.value = true
  try {
    const res = await fetchRoutingDetail({ routingId })
    const detail = res?.data || res
    const steps = detail?.steps || []
    routingStepOptions.value = steps
      .filter(s => Number(s.isQcPoint) === 1)
      .map(s => ({
        ...s,
        tempKey: s.id != null ? `k_${s.id}` : `k_${s.stepCode}`,
        stepName: s.stepName || s.processName || s.stepCode || '未命名工序'
      }))
    if (routingStepOptions.value.length) {
      const matchedStep = routingStepOptions.value.find(s => s.qcPlanId) || routingStepOptions.value[0]
      entryRoutingStepKey.value = matchedStep.tempKey
      await onRoutingStepChange(matchedStep.tempKey)
    } else {
      await loadMatchedPlans(true)
    }
  } catch (err) {
    Message.error('加载工艺路线工序失败: ' + (err.message || '网络异常'))
  } finally {
    routingLoading.value = false
  }
}

/**
 * 选择 QC 工序节点：优先读取工序挂载的质检方案，未挂载则回退到自动匹配
 */
async function onRoutingStepChange(stepKey) {
  const step = routingStepOptions.value.find(s => s.tempKey === stepKey)
  if (!step) {
    entryForm.routingStepId = null
    entryForm.stepName = ''
    loadMatchedPlans()
    return
  }
  entryForm.routingStepId = step.id || null
  entryForm.stepName = step.stepName || ''
  if (step.qcPlanId) {
    planSourceHint.value = `工序「${step.stepName}」挂载了质检方案「${step.qcPlanName || ''}」，已自动带出检验项。`
    // 保证挂载方案出现在下拉选项中，避免选中值在列表里找不到而显示空白
    if (!matchedPlans.value.some(p => p.id === step.qcPlanId)) {
      matchedPlans.value = [{
        id: step.qcPlanId,
        planCode: step.qcPlanCode || '',
        planName: step.qcPlanName || '',
        inspectStage: entryStage.value
      }, ...matchedPlans.value]
    }
    entryForm.planId = step.qcPlanId
    await onPlanChange(step.qcPlanId)
  } else {
    planSourceHint.value = `工序「${step.stepName}」未挂载质检方案，已按款号 / 阶段自动匹配。`
    loadMatchedPlans()
  }
}

const criticalQty = computed(() => entryForm.details.reduce((sum, d) => sum + (d.grade === 'CRITICAL' && d.hasDefect ? (d.defectQty || 0) : 0), 0))
const majorQty = computed(() => entryForm.details.reduce((sum, d) => sum + (d.grade === 'MAJOR' && d.hasDefect ? (d.defectQty || 0) : 0), 0))
const minorQty = computed(() => entryForm.details.reduce((sum, d) => sum + (d.grade === 'MINOR' && d.hasDefect ? (d.defectQty || 0) : 0), 0))
const totalDefectQty = computed(() => criticalQty.value + majorQty.value + minorQty.value)
const defectRate = computed(() => entryForm.sampleQty > 0 ? ((totalDefectQty.value * 100) / entryForm.sampleQty).toFixed(2) : '0.00')
const suggestResult = computed(() => criticalQty.value > 0 ? 'SCRAP' : (totalDefectQty.value > 0 ? 'REWORK' : 'PASS'))

// ---- 抽检规则（作业指导）----
const sampleRuleText = computed(() => {
  const r = entryPlanRule.value
  if (!r) return ''
  const type = enumLabel('sampleType', r.sampleType, '比例抽检')
  if (r.sampleType === 'FULL') return `${type}（全数检验）`
  if (r.sampleType === 'FIXED_QTY') return `${type}（每批固定 ${r.fixedSampleQty ?? 5} 件）`
  if (r.sampleType === 'AQL') return `${type}（${String(r.aqlStandard || 'AQL_2_5').replace('AQL_', 'AQL ')}）`
  return `${type}（${r.sampleRate ?? 10}%）`
})
// 按规则从报检批量推算建议抽检数：全检=批量；比例=批量×比例(向上取整)；固定件数=固定值；AQL 需查表不猜
const suggestedSampleQty = computed(() => {
  const r = entryPlanRule.value
  if (!r) return null
  const batch = Number(entryForm.totalBatchQty || 0)
  if (r.sampleType === 'FULL') return batch > 0 ? batch : null
  if (r.sampleType === 'FIXED_QTY') return Number(r.fixedSampleQty ?? 5)
  if (r.sampleType === 'PERCENT') {
    if (batch <= 0) return null
    const qty = Math.ceil(batch * Number(r.sampleRate ?? 10) / 100)
    return qty > 0 ? qty : null
  }
  return null
})
const sampleRuleNote = computed(() => {
  const r = entryPlanRule.value
  if (!r) return ''
  if (r.sampleType === 'AQL') return '按 AQL 抽样表（一般检验水平 II）确定样本量与 Ac/Re，此处仅记录标准，不自动计算。'
  if (r.sampleType === 'PERCENT') return '样例：按报检批量的比例抽取，实际抽检数可按现场情况调整。'
  if (r.sampleType === 'FULL') return '全检：报检批量即为抽检数。'
  return '固定件数：每批抽取固定件数。'
})
function applySuggestedSample() {
  const qty = suggestedSampleQty.value
  if (qty && qty > 0) {
    entryForm.sampleQty = qty
    onSampleChange()
    Message.success(`已按方案规则填入抽检数 ${qty} 件`)
  }
}

// ==================== 独立缺陷登记弹窗相关状态与方法 ====================
const defectModalVisible = ref(false)
const currentDefectRow = ref(null)
const defectForm = reactive({
  defectQty: 1,
  defectReason: '',
  photoUrls: []
})

const commonDefectTags = [
  '跳针/断线',
  '缝制起皱/扭曲',
  '刀口不齐/层差',
  '油污/脏污',
  '破损/抽纱/疵点',
  '色差/阴阳色',
  '尺寸公差超标',
  '对格/对条错位'
]

function applyReasonTag(tag) {
  if (!defectForm.defectReason) {
    defectForm.defectReason = tag
  } else if (!defectForm.defectReason.includes(tag)) {
    defectForm.defectReason = `${defectForm.defectReason}，${tag}`
  }
}

function setRowStatus(record, status) {
  if (status === 'PASS') {
    record.hasDefect = false
    record.defectQty = 0
    record.defectReason = ''
    record.photoUrls = []
    Message.success(`已将「${record.itemName}」恢复为合格`)
  } else {
    openDefectModal(record)
  }
}

function openDefectModal(record) {
  currentDefectRow.value = record
  defectForm.defectQty = record.defectQty > 0 ? record.defectQty : 1
  defectForm.defectReason = record.defectReason || ''
  defectForm.photoUrls = Array.isArray(record.photoUrls) ? [...record.photoUrls] : []
  defectModalVisible.value = true
}

function saveDefectModal() {
  if (!currentDefectRow.value) return
  if (!defectForm.defectQty || defectForm.defectQty <= 0) {
    defectForm.defectQty = 1
  }
  currentDefectRow.value.hasDefect = true
  currentDefectRow.value.defectQty = defectForm.defectQty
  currentDefectRow.value.defectReason = defectForm.defectReason?.trim() || ''
  currentDefectRow.value.photoUrls = [...defectForm.photoUrls]
  defectModalVisible.value = false
  Message.warning(`已登记「${currentDefectRow.value.itemName}」不良 ${currentDefectRow.value.defectQty} 件`)
}

function cancelDefectModal() {
  defectModalVisible.value = false
}

async function handleDefectUpload(options) {
  const { fileItem, onSuccess, onError } = options
  try {
    const res = await uploadFile(fileItem.file, 'qc')
    const url = res?.fileUrl || res?.url || (typeof res === 'string' ? res : '')
    if (url) {
      defectForm.photoUrls.push(url)
      Message.success('凭证照片上传成功')
      onSuccess(res)
    } else {
      Message.error('照片上传未返回有效地址')
      onError(new Error('no url'))
    }
  } catch (err) {
    Message.error('照片上传失败: ' + (err.message || '网络异常'))
    onError(err)
  }
}

function removeDefectPhoto(idx) {
  defectForm.photoUrls.splice(idx, 1)
}

function toggleDefect(record) {
  if (record.hasDefect) {
    setRowStatus(record, 'PASS')
  } else {
    setRowStatus(record, 'DEFECT')
  }
}

function markAllPassed() {
  entryForm.details.forEach(d => {
    d.hasDefect = false
    d.defectQty = 0
    d.defectReason = ''
  })
  Message.success('已将当前所有检验项置为合格')
}

async function loadMatchedPlans(forceHint = false) {
  matchLoading.value = true
  try {
    const res = await matchQcPlan({
      styleNo: entryForm.productStyleNo || undefined,
      stepId: entryForm.routingStepId || undefined,
      stage: entryStage.value
    })
    matchedPlans.value = Array.isArray(res) ? res : []

    if (forceHint || !planSourceHint.value) {
      planSourceHint.value = matchedPlans.value.length
        ? '当前方案已由款号与检验工段自动匹配'
        : '未命中可用方案，请先在「质检方案」中配置并启用。'
    }
    if (matchedPlans.value.length) {
      entryForm.planId = matchedPlans.value[0].id
      await onPlanChange(entryForm.planId)
    } else {
      entryForm.planId = null
      entryForm.details = []
      entryPlanRule.value = null
    }
  } catch (err) {
    Message.error('匹配质检方案失败: ' + (err.message || '网络异常'))
  } finally {
    matchLoading.value = false
  }
}

async function onPlanChange(planId) {
  if (!planId) {
    entryForm.details = []
    entryForm.planInspectType = ''
    entryPlanRule.value = null
    return
  }
  try {
    const detail = await fetchQcPlanDetail(planId)
    // 检验阶段 / 检验类型都唯一来源于方案，自动带出、无需手选
    entryForm.inspectType = detail?.inspectStage || entryStage.value || ''
    entryForm.planInspectType = detail?.inspectType || ''
    // 抽检规则作为作业指导展示给检验员（不强制写死实际抽检数）
    entryPlanRule.value = detail ? {
      sampleType: detail.sampleType || 'PERCENT',
      sampleRate: detail.sampleRate ?? 10,
      fixedSampleQty: detail.fixedSampleQty ?? 5,
      aqlStandard: detail.aqlStandard || 'AQL_2_5'
    } : null
    entryForm.details = (detail?.items || []).map(item => ({
      qcItemId: item.qcItemId,
      itemCode: item.itemCode,
      itemName: item.itemName,
      grade: item.grade || 'MAJOR',
      standardDesc: item.standardDesc || '',
      allowDefectQty: item.allowDefectQty ?? 0,
      hasDefect: false,
      defectQty: 0,
      defectReason: '',
      photoUrls: []
    }))
    entryForm.inspectResult = suggestResult.value

    // 自动按方案推算带入建议抽检数
    const batch = Number(entryForm.totalBatchQty || 0)
    let sample = 0
    if (batch > 0) {
      if (entryPlanRule.value?.sampleType === 'FULL') {
        sample = batch
      } else if (entryPlanRule.value?.sampleType === 'FIXED_QTY') {
        sample = Math.min(Number(entryPlanRule.value.fixedSampleQty || 1), batch)
      } else {
        const rate = Number(entryPlanRule.value?.sampleRate ?? 10)
        sample = Math.max(1, Math.min(batch, Math.ceil(batch * rate / 100)))
      }
    }
    entryForm.sampleQty = sample
    onSampleChange()
  } catch (err) {
    Message.error('加载方案检验项失败: ' + (err.message || '网络异常'))
  }
}

function onSampleChange() {
  // 抽检数变化时仅重算展示指标，判定结果由质检员最终确认
  entryForm.inspectResult = suggestResult.value
}

async function uploadPhoto(options, row) {
  try {
    const res = await uploadFile(options.file, 'qc')
    const url = res?.fileUrl || res?.url || ''
    if (!url) throw new Error('未返回图片地址')
    if (!row.photoUrls) row.photoUrls = []
    row.photoUrls.push(url)
    Message.success('现场凭证上传成功')
  } catch (err) {
    Message.error('上传失败: ' + (err.message || '网络异常'))
  }
}

async function submitEntry() {
  if (!entryForm.planId) {
    Message.warning('请先选择质检方案')
    return
  }
  if (!entryForm.sampleQty || entryForm.sampleQty <= 0) {
    Message.warning('请输入有效的抽检件数')
    return
  }
  if (totalDefectQty.value > entryForm.sampleQty) {
    Message.warning('不良件数合计不能超过抽检件数')
    return
  }
  submitLoading.value = true
  try {
    await submitQcRecord({
      planId: entryForm.planId,
      taskNo: entryForm.taskNo || undefined,
      productStyleNo: entryForm.productStyleNo || undefined,
      productName: entryForm.productName || undefined,
      bedNo: entryForm.bedNo || undefined,
      bundleNo: entryForm.bundleNo || undefined,
      routingStepId: entryForm.routingStepId || undefined,
      stepName: entryForm.stepName || undefined,
      inspectType: entryForm.inspectType,
      totalBatchQty: entryForm.totalBatchQty,
      sampleQty: entryForm.sampleQty,
      inspectorName: entryForm.inspectorName || undefined,
      inspectResult: entryForm.inspectResult,
      disposition: entryForm.disposition || undefined,
      details: entryForm.details.filter(d => d.hasDefect && d.defectQty > 0).map(d => ({
        qcItemId: d.qcItemId,
        itemCode: d.itemCode,
        itemName: d.itemName,
        grade: d.grade,
        defectQty: d.defectQty,
        defectReason: d.defectReason || undefined,
        photoUrls: d.photoUrls?.length ? d.photoUrls : undefined,
        reworkStatus: suggestResult.value === 'PASS' ? 'NONE' : 'PENDING'
      }))
    })
    Message.success('质检记录提交成功')
    entryVisible.value = false
    fetchList()
    fetchSummary()
  } catch (err) {
    Message.error('提交失败: ' + (err.message || '网络异常'))
  } finally {
    submitLoading.value = false
  }
}

onMounted(async () => {
  fetchList()
  fetchSummary()
  loadWorkSections()
  try {
    const res = await fetchProcessList({})
    processOptions.value = res?.records || res?.list || (Array.isArray(res) ? res : [])
  } catch (_) {
    processOptions.value = []
  }
  try {
    const res = await fetchCandidateRoutings({})
    routingOptions.value = res?.data || res?.records || res?.list || (Array.isArray(res) ? res : [])
  } catch (_) {
    routingOptions.value = []
  }
})
</script>

<style scoped>
/* 顶部标准工具栏（与质检项库 100% 一致） */
.toolbar {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  flex-wrap: wrap; padding: 10px 14px; margin-bottom: 12px;
  background: var(--color-bg-2, #ffffff); border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 10px;
}
.toolbar-left { display: flex; align-items: center; gap: 10px; flex: 1; min-width: 0; }
.toolbar-right { display: flex; align-items: center; gap: 8px; margin-left: auto; flex: none; }
.list-title { margin: 0; font-size: 15px; font-weight: 600; color: var(--color-text-1, #1d2129); white-space: nowrap; }
.list-count { font-size: 12px; color: var(--color-text-3, #86909c); white-space: nowrap; }
.search-composite {
  display: inline-flex; align-items: center; height: 32px; width: 720px;
  background: var(--color-bg-2, #ffffff); border: 1px solid var(--color-border-2, #e5e6eb);
  border-radius: 8px; box-sizing: border-box; padding: 0 8px 0 0;
  transition: all 0.2s ease; flex: none;
}
.search-composite:hover { border-color: var(--color-border-3, #c9cdd4); }
.search-composite:focus-within { border-color: rgb(var(--primary-6)); box-shadow: 0 0 0 2px rgba(var(--primary-6), 0.12); }
.search-composite :deep(.composite-select) { flex-shrink: 0; }
.search-composite :deep(.composite-select .arco-select-view) {
  background: transparent !important; border: none !important; box-shadow: none !important;
  padding: 0 2px 0 10px !important; font-size: 13px !important; height: 30px !important; line-height: 30px !important;
}
.search-composite :deep(.composite-select .arco-select-view-value) {
  font-size: 13px !important; color: var(--color-text-2, #4e5969) !important; font-weight: 400 !important;
  overflow: visible !important; white-space: nowrap !important; text-overflow: clip !important;
}
.search-composite :deep(.composite-select .arco-select-view-suffix) {
  color: var(--color-text-4, #86909c) !important; font-size: 12px !important; padding-right: 4px !important;
}
.search-composite :deep(.composite-date.arco-picker),
.search-composite :deep(.composite-date.arco-picker:hover),
.search-composite :deep(.composite-date.arco-picker.arco-picker-focused) {
  background: transparent !important; border: none !important; box-shadow: none !important;
  height: 30px !important; padding: 0 !important;
}
.search-composite :deep(.composite-date .arco-picker-input) {
  background: transparent !important; border: none !important; box-shadow: none !important;
  font-size: 13px !important; height: 30px !important; padding: 0 2px !important;
}
.search-composite :deep(.composite-date .arco-picker-input input) {
  font-size: 13px !important; color: var(--color-text-2, #4e5969) !important;
  cursor: pointer; background: transparent !important;
}
.search-composite :deep(.composite-date .arco-picker-suffix) {
  color: var(--color-text-4, #86909c) !important; font-size: 13px !important; margin-left: 2px !important;
}
.btn-action-blend {
  display: inline-flex; align-items: center; gap: 5px; height: 32px; padding: 0 12px;
  font-size: 13px; color: var(--color-text-2, #4e5969); background: var(--color-fill-2, #f2f3f5);
  border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 8px; cursor: pointer;
  transition: all 0.15s ease; white-space: nowrap; font-weight: 500;
}
.btn-action-blend:hover {
  background: var(--color-fill-3, #e5e6eb); color: var(--color-text-1, #1d2129);
  border-color: var(--color-border-3, #c9cdd4);
}
.btn-action-blend.btn-create {
  color: rgb(var(--primary-6)); background: rgba(var(--primary-6), 0.08);
  border: 1px solid rgba(var(--primary-6), 0.24); font-weight: 600;
}
.btn-action-blend.btn-create:hover {
  background: rgba(var(--primary-6), 0.16); border-color: rgba(var(--primary-6), 0.45);
  color: rgb(var(--primary-7)); transform: translateY(-1px); box-shadow: 0 2px 6px rgba(var(--primary-6), 0.15);
}
.btn-action-blend .action-ico { font-size: 14px; }
.composite-divider { width: 1px; height: 16px; background: var(--color-border-2, #e5e6eb); flex: 0 0 1px; margin: 0 4px; }
.search-composite .search-ico {
  color: var(--color-text-4, #86909c); font-size: 14px; flex: 0 0 14px; margin: 0 6px 0 8px; pointer-events: none;
}
.search-composite .composite-input {
  flex: 1 1 auto; min-width: 0; height: 100%; border: none !important; outline: none !important;
  background: transparent !important; font-size: 13px; color: var(--color-text-1, #1d2129); padding: 0; box-sizing: border-box;
}
.search-composite .composite-input::placeholder { color: var(--color-text-4, #86909c); }
.search-composite .search-clear {
  width: 16px; height: 16px; line-height: 14px; text-align: center; color: var(--color-text-3, #86909c);
  background: var(--color-fill-2, #f2f3f5); border: none; border-radius: 50%; cursor: pointer;
  padding: 0; margin-left: 6px; flex: 0 0 16px;
}

/* 主体 */
.qc-record-page {
  height: 100%; min-height: 0; overflow: hidden; display: flex; flex-direction: column; gap: 12px;
  /* 与上方查询条边框留出呼吸感 */
  padding: 12px 0 0; box-sizing: border-box;
}
/* ===== 顶部统计看板：工业 SaaS 质感 ===== */
.metric-row { display: flex; gap: 12px; flex: none; margin-bottom: 2px; }
.metric-card {
  position: relative; overflow: hidden;
  flex: 1; min-width: 0; min-height: 108px; padding: 12px 16px;
  display: flex; flex-direction: column; justify-content: space-between;
  background: var(--color-bg-2, #ffffff);
  border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 12px;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.04);
  transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;
}
.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(15, 23, 42, .08);
  border-color: var(--color-border-3, #c9cdd4);
}
.metric-card.metric-wide { flex: 1.25; }
.metric-card.metric-top { flex: 1.85; }

/* 克制极简白卡：统一中性边框与纯白底色，告别五颜六色大杂烩 */
.metric-tone-blue,
.metric-tone-green,
.metric-tone-red,
.metric-tone-amber,
.metric-tone-violet,
.metric-tone-green.rate-warn {
  background: #ffffff;
  border: 1px solid #e5e7eb;
}

/* 右上角半透明水印图标 */
.metric-watermark {
  position: absolute; top: 10px; right: 12px; font-size: 36px; line-height: 1;
  color: rgba(15, 23, 42, 0.04); pointer-events: none;
}
.metric-tone-red .metric-watermark,
.metric-tone-green .metric-watermark,
.metric-tone-amber .metric-watermark { color: rgba(15, 23, 42, 0.04); }

.metric-label { font-size: 12.5px; font-weight: 600; color: #4e5969; letter-spacing: .2px; }
.metric-value {
  font-size: 28px; font-weight: 800; color: var(--color-text-1, #1d2129);
  line-height: 1.15; letter-spacing: -.5px;
}
.metric-value.good { color: #00b42a; }
.metric-value.warn { color: #ff7d00; }
.metric-value.bad { color: #f53f3f; }
.metric-foot { font-size: 11.5px; color: var(--color-text-3, #86909c); display: flex; align-items: center; gap: 6px; min-height: 18px; }

/* 合格率环形健康度 */
.rate-body { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin: 2px 0; }
.rate-value { font-size: 28px; }
.rate-pct { font-size: 15px; font-weight: 600; margin-left: 1px; opacity: .75; }
.rate-ring { position: relative; width: 46px; height: 46px; flex: 0 0 46px; }
/* 只作用于进度环本身，不能命中环心图标（图标同样是 svg，否则会被拉伸+旋转） */
.ring-gauge { position: absolute; inset: 0; width: 100%; height: 100%; transform: rotate(-90deg); }
.ring-track { fill: none; stroke: rgba(15,23,42,.07); stroke-width: 4; }
.ring-arc {
  fill: none; stroke: var(--ring-color, #00b42a); stroke-width: 4; stroke-linecap: round;
  transition: stroke-dashoffset .6s ease, stroke .3s ease;
}
.rate-excellent .ring-arc { filter: drop-shadow(0 0 4px rgba(0,180,42,.45)); }
.ring-icon {
  position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
  width: 17px; height: 17px; font-size: 17px; line-height: 1;
  color: var(--ring-color, #00b42a);
}
.ring-icon-text { font-size: 13px; font-weight: 700; width: auto; height: auto; }

/* 呼吸小红点 + 待返工角标 */
.mini-flag {
  display: inline-flex; align-items: center; gap: 4px;
  color: #f53f3f; font-size: 11px; font-weight: 600;
  background: rgba(245,63,63,.1); padding: 1px 7px; border-radius: 9px;
}
.breath-dot {
  width: 6px; height: 6px; border-radius: 50%; background: #f53f3f;
  animation: qc-breath 1.6s ease-in-out infinite;
}
@keyframes qc-breath {
  0%, 100% { opacity: 1; box-shadow: 0 0 0 0 rgba(245,63,63,.45); }
  50% { opacity: .55; box-shadow: 0 0 0 4px rgba(245,63,63,0); }
}

/* 可点击下钻卡片 */
.metric-clickable { cursor: pointer; }
.metric-clickable:focus-visible { outline: 2px solid rgba(var(--primary-6), .5); outline-offset: 2px; }
.metric-clickable.is-active {
  border-color: rgb(var(--primary-6));
  box-shadow: 0 0 0 2px rgba(var(--primary-6), .13), 0 6px 18px rgba(15,23,42,.09);
}
.metric-tone-red.is-active { border-color: #f53f3f; box-shadow: 0 0 0 2px rgba(245,63,63,.16), 0 6px 18px rgba(15,23,42,.09); }
.drill-ico { font-size: 12px; color: var(--color-text-4, #86909c); margin-left: auto; opacity: 0; transition: opacity .18s ease; }
.metric-clickable:hover .drill-ico, .metric-clickable.is-active .drill-ico { opacity: 1; }
.metric-clickable.is-active .drill-ico { color: rgb(var(--primary-6)); }

/* 右侧质量诊断卡 */
.insight-head { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
.capsule {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: 11px; font-weight: 600; padding: 2px 9px; border-radius: 11px; letter-spacing: .2px;
}
.capsule-warn { color: #d25f00; background: rgba(255,125,0,.14); }
.capsule-hot  { color: #a4262c; background: rgba(245,63,63,.13); }
.insight-main { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; margin-top: 5px; min-width: 0; }
.insight-name {
  font-size: 14px; font-weight: 600; color: var(--color-text-1, #1d2129);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis; min-width: 0;
}
.insight-figure { font-size: 22px; font-weight: 700; color: #f53f3f; flex: none; }
.insight-figure .pct { font-size: 12px; margin-left: 1px; opacity: .7; }
.insight-bar { height: 6px; border-radius: 4px; background: rgba(15,23,42,.06); overflow: hidden; margin: 6px 0 5px; }
.insight-bar-fill { height: 100%; border-radius: 4px; transition: width .5s ease; }
.bar-amber { background: linear-gradient(90deg, #ff9a2e, #f53f3f); }
.bar-violet { background: linear-gradient(90deg, #9254de, #f53f3f); }
.insight-foot { font-size: 11px; color: var(--color-text-3, #86909c); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.insight-foot b { color: var(--color-text-2, #4e5969); }
.insight-empty { font-size: 12px; margin-top: auto; }

/* 折叠态摘要条 / 下钻提示条 */
.board-hint-bar {
  flex: none; display: flex; align-items: center; gap: 10px; flex-wrap: wrap;
  padding: 7px 12px; background: var(--color-fill-1, #f7f8fa);
  border: 1px solid var(--color-border-2, #e5e6eb); border-radius: 8px; font-size: 12px;
}
.hint-item { color: var(--color-text-3, #86909c); }
.hint-item b { color: var(--color-text-1, #1d2129); }
.hint-sep { width: 1px; height: 12px; background: var(--color-border-2, #e5e6eb); }
.hint-group { display: inline-flex; align-items: center; gap: 10px; }
.hint-group + .hint-group { border-left: 1px solid var(--color-border-2, #e5e6eb); padding-left: 10px; }
.hint-link, .hint-clear {
  border: none; background: transparent; cursor: pointer; font-size: 12px;
  color: rgb(var(--primary-6)); padding: 0;
}
.hint-link:hover, .hint-clear:hover { text-decoration: underline; }
.hint-filter-ico { color: rgb(var(--primary-6)); font-size: 13px; }
.hint-drill-text { color: var(--color-text-2, #4e5969); font-weight: 500; }
.btn-board-toggle { font-weight: 500; }

.table-wrap { flex: 1; min-height: 0; overflow: hidden; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table) { height: 100%; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table-container) {
  flex: 1; min-height: 0; display: flex; flex-direction: column;
  border: 1px solid var(--color-border-2, #e5e6eb) !important; border-radius: 8px;
  background: var(--color-bg-2, #ffffff); box-sizing: border-box;
}
.table-wrap :deep(.arco-table-content) { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.table-wrap :deep(.arco-table-body) { flex: 1; min-height: 0; overflow-y: auto !important; }
.table-wrap :deep(.arco-table-th) { background-color: var(--bg-subtle) !important; color: var(--text-muted); font-weight: 600; }
.table-wrap :deep(.arco-table-th.arco-table-col-fixed-right) { background-color: var(--bg-subtle) !important; }
.table-wrap :deep(.arco-table-td.arco-table-col-fixed-right) {
  background-color: var(--color-bg-2, #ffffff) !important; box-shadow: -6px 0 10px -8px rgba(15, 23, 42, 0.25);
}
.table-actions { display: inline-flex; align-items: center; justify-content: center; gap: 4px; white-space: nowrap; }
.table-actions .table-act-btn { padding: 0 4px !important; font-size: 12px; height: 24px !important; line-height: 24px !important; }
.table-actions .manual-judge-btn { color: rgb(var(--danger-6)) !important; font-weight: 600; }
.mono { font-family: monospace; }
.code-mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: #374151;
}
.plain-cell-text {
  font-size: 12.5px;
  color: #374151;
}
.stage-dot-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.stage-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.stage-label {
  font-size: 12.5px;
  color: #1f2937;
  font-weight: 500;
}
.result-dot-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 500;
  color: #1f2937;
}
.result-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.result-dot-cell.good .result-dot { background-color: #16a34a; }
.result-dot-cell.good { color: #166534; }
.result-dot-cell.warn .result-dot { background-color: #ea580c; }
.result-dot-cell.warn { color: #c2410c; font-weight: 600; }
.result-dot-cell.bad .result-dot { background-color: #dc2626; }
.result-dot-cell.bad { color: #dc2626; font-weight: 700; }
.result-dot-cell.pending .result-dot { background-color: #9ca3af; }
.result-dot-cell.pending { color: #4b5563; }
.code-pill {
  display: inline-block; padding: 1px 6px; border-radius: 4px;
  background: rgba(var(--primary-6), 0.08); color: rgb(var(--primary-6)); font-size: 12px;
}
.text-muted { color: var(--color-text-3, #86909c); }
.text-main { color: var(--color-text-1, #1d2129); }
.font-medium { font-weight: 600; }
.bad { color: #f53f3f !important; }
.warn { color: #ff7d00 !important; }
.good { color: #00b42a !important; }
.cell-sub { font-size: 11px; color: var(--color-text-4, #86909c); margin-top: 2px; }
.result-badge { display: inline-block; font-size: 11px; padding: 2px 7px; border-radius: 10px; font-weight: 600; }
.result-badge.good { background: #e8ffea; color: #00b42a; }
.result-badge.warn { background: #fff7e8; color: #ff7d00; }
.result-badge.bad { background: #fff1f0; color: #f53f3f; }
.result-badge.pending { background: #f2f3f5; color: #4e5969; }
.grade-badge { display: inline-block; font-size: 11px; padding: 1px 6px; border-radius: 4px; font-weight: 600; }
.grade-critical { background: #fff1f0; color: #f53f3f; }
.grade-major { background: #fff7e8; color: #ff7d00; }
.grade-minor { background: #e8f3ff; color: #165dff; }

/* ================= 企业级质检明细与现场凭证弹窗 ================= */
.enterprise-detail-modal :deep(.arco-modal-header) {
  padding: 12px 18px 10px;
  border-bottom: 1px solid #e5e8ef;
}
.enterprise-detail-modal :deep(.arco-modal-title) {
  font-size: 15px;
  font-weight: 700;
  color: #1d2129;
}
.detail-workbench {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-height: calc(85vh - 100px);
  overflow-y: auto;
  padding-right: 4px;
}

/* 1. 顶部 Hero Banner */
.detail-hero-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}
.detail-hero-banner.banner-pass {
  background: linear-gradient(135deg, #f0fdf4 0%, #f6ffed 100%);
  border-color: #b7eb8f;
}
.detail-hero-banner.banner-rework {
  background: linear-gradient(135deg, #fff7e6 0%, #fffbe6 100%);
  border-color: #ffd591;
}
.detail-hero-banner.banner-scrap {
  background: linear-gradient(135deg, #fff1f0 0%, #fff0f0 100%);
  border-color: #ffa39e;
}
.detail-hero-banner.banner-pending {
  background: linear-gradient(135deg, #f0f5ff 0%, #e6f7ff 100%);
  border-color: #adc6ff;
}

.hero-record-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}
.hero-label {
  font-size: 12px;
  color: #64748b;
  font-weight: 500;
}
.hero-code {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
  letter-spacing: 0.5px;
}
.hero-meta-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #64748b;
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.meta-ico {
  font-size: 13px;
}
.meta-sep {
  color: #cbd5e1;
}

/* 状态徽章 */
.conclusion-badge {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 16px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #d9d9d9;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
}
.badge-icon-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  font-size: 15px;
}
.conclusion-badge.badge-pass {
  border-color: #52c41a;
  background: #f6ffed;
}
.conclusion-badge.badge-pass .badge-icon-wrap {
  background: #52c41a;
  color: #fff;
}
.conclusion-badge.badge-pass .badge-title {
  color: #237804;
}

.conclusion-badge.badge-rework {
  border-color: #fa8c16;
  background: #fff7e6;
}
.conclusion-badge.badge-rework .badge-icon-wrap {
  background: #fa8c16;
  color: #fff;
}
.conclusion-badge.badge-rework .badge-title {
  color: #d46b08;
}

.conclusion-badge.badge-scrap {
  border-color: #f5222d;
  background: #fff1f0;
}
.conclusion-badge.badge-scrap .badge-icon-wrap {
  background: #f5222d;
  color: #fff;
}
.conclusion-badge.badge-scrap .badge-title {
  color: #cf1322;
}

.conclusion-badge.badge-pending {
  border-color: #1890ff;
  background: #e6f7ff;
}
.conclusion-badge.badge-pending .badge-icon-wrap {
  background: #1890ff;
  color: #fff;
}
.conclusion-badge.badge-pending .badge-title {
  color: #096dd9;
}

.badge-texts {
  display: flex;
  flex-direction: column;
}
.badge-title {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.2;
}
.badge-sub {
  font-size: 11px;
  color: #8c8c8c;
  margin-top: 2px;
}

/* 2. 通用 Section 标题与网格 */
.detail-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
}
.title-bar {
  width: 3px;
  height: 12px;
  background: #165dff;
  border-radius: 2px;
}
.count-tag {
  margin-left: auto;
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 10px;
  background: #f1f5f9;
  color: #64748b;
  font-weight: normal;
}
.count-tag.warn {
  background: #fff2e8;
  color: #d4380d;
  font-weight: 600;
}

.context-grid-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}
.context-card {
  display: flex;
  flex-direction: column;
  gap: 3px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
  border-radius: 6px;
  padding: 8px 10px;
}
.context-card .card-k {
  font-size: 11px;
  color: #64748b;
}
.context-card .card-v {
  font-size: 12px;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.context-card .card-v.strong {
  font-weight: 600;
}
.sub-plan-name {
  font-size: 11px;
  color: #86909c;
  font-weight: normal;
}
.stat-card {
  background: #f0fdf4;
  border-color: #dcfce7;
}
.stat-highlight {
  color: #0f766e;
  font-size: 13px;
}
.rate-tag {
  display: inline-block;
  margin-left: 6px;
  font-size: 11px;
  padding: 0 5px;
  border-radius: 3px;
  background: #f6ffed;
  color: #52c41a;
}
.rate-tag.bad {
  background: #fff1f0;
  color: #f5222d;
}

/* 3. 全合格放行与不良缺陷卡片 */
.all-pass-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #f6ffed;
  border: 1px solid #b7eb8f;
  border-radius: 8px;
  padding: 14px 18px;
}
.pass-shield-ico {
  font-size: 32px;
  color: #52c41a;
  display: flex;
  align-items: center;
}
.pass-texts .pass-head {
  font-size: 13.5px;
  font-weight: 700;
  color: #237804;
}
.pass-texts .pass-sub {
  font-size: 12px;
  color: #5b8c00;
  margin-top: 3px;
}

.defect-cards-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.detail-defect-card {
  border: 1px solid #ffd591;
  background: #fffbe6;
  border-radius: 7px;
  padding: 10px 12px;
}
.defect-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.head-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.defect-idx {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  background: #d46b08;
  color: #fff;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
}
.defect-title {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
}
.defect-code {
  font-size: 11px;
  padding: 1px 5px;
  background: rgba(0, 0, 0, 0.05);
  border-radius: 3px;
  color: #64748b;
}
.head-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.defect-qty-pill {
  font-size: 12px;
  color: #cf1322;
}
.defect-qty-pill b {
  font-size: 14px;
}
.rework-status-tag {
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 4px;
}
.rework-status-tag.rework-pending {
  background: #fff2e8;
  color: #d4380d;
  border: 1px solid #ffbb96;
}
.rework-status-tag.rework-resolved {
  background: #f6ffed;
  color: #389e0d;
  border: 1px solid #b7eb8f;
}
.rework-status-tag.rework-none {
  background: #f5f5f5;
  color: #8c8c8c;
}

.defect-reason-box {
  margin-top: 6px;
  padding: 6px 10px;
  background: #fff;
  border-radius: 4px;
  font-size: 12px;
  display: flex;
  gap: 6px;
  border: 1px dashed #ffe58f;
}
.reason-lbl {
  color: #8c8c8c;
  white-space: nowrap;
}
.reason-val {
  color: #262626;
  font-weight: 500;
}

.defect-evidence-box {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.evidence-lbl {
  font-size: 11.5px;
  color: #64748b;
}
.evidence-gallery {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.evidence-thumb {
  border-radius: 6px;
  border: 1px solid #d9d9d9;
  cursor: pointer;
  transition: transform 0.2s;
}
.evidence-thumb:hover {
  transform: scale(1.05);
}

/* 4. 处置审核卡片与底部操作栏 */
.audit-trail-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.audit-row {
  display: flex;
  gap: 8px;
  font-size: 12px;
}
.audit-k {
  color: #64748b;
  white-space: nowrap;
}
.audit-v {
  color: #1e293b;
}
.audit-v.strong {
  font-weight: 600;
  color: #0f172a;
}
.detail-footer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 8px;
  border-top: 1px solid #f1f5f9;
}
.btn-detail-disposition {
  font-weight: 600;
}

/* ================= 专业级返修处置弹窗 ================= */
.disposition-modal :deep(.arco-modal-header) {
  padding: 12px 18px 10px;
  border-bottom: 1px solid #e5e8ef;
}
.disposition-modal :deep(.arco-modal-title) {
  font-size: 15px;
  font-weight: 700;
  color: #1d2129;
}
.disposition-workbench {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.target-summary-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.manual-photo-box {
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 8px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.manual-photo-head {
  display: flex;
  align-items: center;
}
.manual-photo-title {
  font-size: 12px;
  font-weight: 600;
  color: #9a3412;
}
.target-row-main {
  display: flex;
  align-items: center;
  gap: 8px;
}
.target-no {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
}
.target-product {
  font-size: 13px;
  color: #0f172a;
}
.target-stage-tag {
  margin-left: auto;
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 4px;
  background: #e2e8f0;
  color: #475569;
}
.target-row-sub {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 11.5px;
  color: #64748b;
}
.decision-cards-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  width: 100%;
}
.decision-card {
  border: 1.5px solid #e2e8f0;
  border-radius: 7px;
  padding: 8px 10px;
  cursor: pointer;
  background: #fff;
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.decision-card:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
}
.decision-card .d-head {
  display: flex;
  align-items: center;
  gap: 6px;
}
.decision-card .d-ico {
  font-size: 14px;
}
.decision-card .d-title {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
}
.decision-card .d-desc {
  font-size: 11px;
  color: #64748b;
  line-height: 1.3;
}

.decision-card.pass.active {
  border-color: #52c41a;
  background: #f6ffed;
}
.decision-card.pass.active .d-title { color: #237804; }
.d-ico.pass { color: #52c41a; }

.decision-card.rework.active {
  border-color: #fa8c16;
  background: #fff7e6;
}
.decision-card.rework.active .d-title { color: #d46b08; }
.d-ico.rework { color: #fa8c16; }

.decision-card.scrap.active {
  border-color: #f5222d;
  background: #fff1f0;
}
.decision-card.scrap.active .d-title { color: #cf1322; }
.d-ico.scrap { color: #f5222d; }

.decision-card.pending.active {
  border-color: #1890ff;
  background: #e6f7ff;
}
.decision-card.pending.active .d-title { color: #096dd9; }
.d-ico.pending { color: #1890ff; }

.opt-label {
  font-size: 12px;
}
.opt-label.pass { color: #52c41a; font-weight: 600; }
.opt-label.warn { color: #fa8c16; font-weight: 600; }

.quick-disposition-templates {
  margin-bottom: 6px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.tpl-lbl {
  font-size: 11px;
  color: #64748b;
}
.tpl-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}
.tpl-chip {
  font-size: 11px;
  padding: 2px 7px;
  background: #f1f5f9;
  border: 1px dashed #cbd5e1;
  border-radius: 4px;
  color: #334155;
  cursor: pointer;
  transition: all 0.15s;
}
.tpl-chip:hover {
  background: #e2e8f0;
  border-color: #94a3b8;
  color: #0f172a;
}

/* ========================================================
   车间质检工作台（100% 还原原型设计与结构）
   ======================================================== */
.qc-workbench-proto-modal :deep(.arco-modal) {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.15);
}
.qc-workbench-proto-modal :deep(.arco-modal-body) {
  padding: 16px 20px 20px !important;
  background-color: #f0f2f5 !important;
}

.workbench-proto-container {
  display: flex;
  flex-direction: column;
  gap: 14px;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  color: #1d2129;
  font-size: 12px;
}

/* 顶栏 */
.proto-top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 2px;
}
.proto-top-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.proto-logo-badge {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  background: #2563eb;
  color: #ffffff;
  font-weight: 900;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 1px 2px rgba(37, 99, 235, 0.2);
}
.proto-logo-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
  letter-spacing: -0.2px;
}
.proto-logo-sub {
  font-size: 11px;
  color: #94a3b8;
}
.proto-btn-close {
  border: none;
  background: transparent;
  font-size: 22px;
  font-weight: 700;
  color: #94a3b8;
  cursor: pointer;
  width: 28px;
  height: 28px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}
.proto-btn-close:hover {
  background: #e2e8f0;
  color: #334155;
}

/* 卡片通用样式 */
.proto-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}

/* 卡片 1 顶部表单网格 */
.proto-op-grid {
  display: grid;
  grid-template-columns: 5fr 3fr 2fr 2.5fr;
  gap: 12px;
  align-items: center;
  margin-bottom: 14px;
}
.proto-op-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.proto-lbl {
  font-size: 12px;
  font-weight: 700;
  color: #475569;
  white-space: nowrap;
}
.proto-lbl.required::before {
  content: '*';
  color: #ef4444;
  margin-right: 2px;
}
.proto-lbl-muted {
  font-size: 12px;
  font-weight: 500;
  color: #64748b;
  white-space: nowrap;
}

/* 原型输入框与选择框 */
.form-input-pc {
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  padding: 5px 8px;
  font-size: 12px;
  height: 32px;
  background-color: #fff;
  transition: all 0.2s ease-in-out;
  box-sizing: border-box;
  color: #0f172a;
}
.form-input-pc:focus {
  border-color: #165dff;
  box-shadow: 0 0 0 2px rgba(22, 93, 255, 0.12);
  outline: none;
}
select.form-input-pc {
  cursor: pointer;
}
.proto-stage-select {
  width: 100%;
  border-color: #60a5fa;
  font-weight: 700;
  color: #1e293b;
}
.proto-inspector-select {
  width: 100%;
  min-width: 220px;
  font-weight: 500;
  color: #1e293b;
}

/* 扫码输入外框与识别带入按钮 */
.proto-scan-wrap {
  position: relative;
  flex: 1;
  display: flex;
  align-items: center;
}
.proto-scan-input {
  width: 100%;
  padding-right: 76px !important;
}
.proto-btn-ident {
  position: absolute;
  right: 2px;
  top: 2px;
  bottom: 2px;
  padding: 0 10px;
  background: #0f172a;
  color: #ffffff;
  border: none;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 3px;
  transition: all 0.15s;
}
.proto-btn-ident:hover {
  background: #1e293b;
}
.proto-scan-hint {
  font-size: 11px;
  color: #94a3b8;
  white-space: nowrap;
}

/* 质控节点徽章 */
.proto-step-badge {
  padding: 4px 10px;
  border-radius: 4px;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 生产信息底框 */
.proto-asset-box {
  background: rgba(248, 250, 252, 0.85);
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px;
}
.proto-asset-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  margin-bottom: 10px;
  border-bottom: 1px solid #edf2f7;
}
.proto-asset-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #475569;
}
.proto-green-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10b981;
}
.proto-asset-note {
  color: #94a3b8;
  font-size: 11px;
}
.proto-order-no {
  font-size: 11px;
  color: #94a3b8;
  font-family: monospace;
}
.proto-asset-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  font-size: 12px;
}
.proto-asset-cell .k {
  display: block;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 2px;
}
.proto-asset-cell .v {
  font-weight: 700;
  color: #1e293b;
}

/* 卡片 2 抽样核定 */
.proto-sampling-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
}
.proto-sampling-left {
  display: flex;
  align-items: center;
  gap: 32px;
}
.proto-batch-qty-box {
  padding: 4px 12px;
  background: #f1f5f9;
  border-radius: 4px;
  border: 1px solid #cbd5e1;
  font-family: monospace;
  font-weight: 700;
  font-size: 12px;
  color: #1e293b;
}
.proto-sub-note {
  font-size: 12px;
  color: #94a3b8;
}
.proto-stepper {
  display: inline-flex;
  align-items: center;
  border: 1px solid #cbd5e1;
  border-radius: 4px;
  overflow: hidden;
  height: 30px;
}
.proto-stepper button {
  width: 28px;
  height: 100%;
  background: #f8fafc;
  border: none;
  color: #475569;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.15s;
}
.proto-stepper button:hover {
  background: #f1f5f9;
}
.proto-stepper input {
  width: 56px;
  height: 100%;
  border: none;
  border-left: 1px solid #e2e8f0;
  border-right: 1px solid #e2e8f0;
  text-align: center;
  font-weight: 700;
  font-size: 12px;
  color: #1e293b;
  outline: none;
}
.proto-unit {
  font-size: 12px;
  color: #94a3b8;
}
.proto-rule-info {
  font-size: 12px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 10px;
}
.proto-rule-name {
  color: #334155;
  font-weight: 700;
}
.proto-divider {
  color: #cbd5e1;
}
.proto-should-sample {
  color: #2563eb;
  font-weight: 700;
  font-family: monospace;
}
.proto-aligned-tag {
  font-size: 11px;
  color: #047857;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}

/* 卡片 3 质检标准明细 */
.proto-table-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  margin-bottom: 12px;
  border-bottom: 1px solid #f1f5f9;
}
.proto-head-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.proto-head-title {
  font-size: 12px;
  font-weight: 700;
  color: #0f172a;
  margin: 0;
}
.proto-head-count {
  font-size: 12px;
  color: #94a3b8;
}
.proto-head-tip {
  font-size: 11px;
  color: #94a3b8;
}
.proto-btn-allpass {
  padding: 4px 12px;
  border-radius: 4px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: all 0.15s;
}
.proto-btn-allpass:hover {
  background: #d1fae5;
}
.pass-ico {
  width: 14px;
  height: 14px;
}
.proto-rows-wrap {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.proto-card-row {
  padding: 14px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  transition: all 0.15s ease;
}
.proto-card-row:hover {
  border-color: #cbd5e1;
}
.proto-card-row.is-defect {
  background: rgba(254, 242, 242, 0.7);
  border-color: #fecaca;
}
.proto-row-left {
  flex: 1;
}
.proto-row-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  flex-wrap: wrap;
}
.proto-row-idx {
  font-family: monospace;
  font-weight: 700;
  color: #94a3b8;
  font-size: 12px;
}
.proto-row-name {
  font-size: 12px;
  font-weight: 700;
  color: #0f172a;
}
.proto-row-tag {
  font-size: 11px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 4px;
  border: 1px solid;
}
.proto-row-tag.tag-crit {
  color: #b91c1c;
  background: #fef2f2;
  border-color: #fecaca;
}
.proto-row-tag.tag-maj {
  color: #c2410c;
  background: #fff7ed;
  border-color: #fed7aa;
}
.proto-row-tag.tag-min {
  color: #475569;
  background: #f8fafc;
  border-color: #e2e8f0;
}
.proto-row-code {
  font-family: monospace;
  font-size: 10.5px;
  color: #94a3b8;
}
.proto-row-ac {
  font-size: 11px;
  color: #94a3b8;
}
.proto-row-desc {
  font-size: 12px;
  color: #64748b;
  line-height: 1.4;
}
.proto-row-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

/* 两态开关胶囊按钮组 */
.segmented-btn-group {
  display: inline-flex;
  background: #f1f5f9;
  padding: 2px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  gap: 2px;
}
.btn-segmented {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 4px 14px;
  font-size: 12px;
  font-weight: 500;
  border-radius: 4px;
  cursor: pointer;
  border: 1px solid transparent;
  transition: all 0.15s ease;
}
.btn-segmented.active-pass {
  background: #ecfdf5;
  color: #059669;
  border-color: #a7f3d0;
  font-weight: 600;
}
.btn-segmented.active-defect {
  background: #fef2f2;
  color: #dc2626;
  border-color: #fecaca;
  font-weight: 600;
}
.btn-segmented.inactive {
  color: #64748b;
  background: transparent;
}
.btn-segmented.inactive:hover {
  background: rgba(0, 0, 0, 0.04);
  color: #0f172a;
}
.proto-defect-badge {
  padding: 4px 10px;
  border-radius: 4px;
  background: #fee2e2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  font-size: 11px;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: all 0.15s;
}
.proto-defect-badge:hover {
  background: #fecaca;
}
.proto-btn-modify {
  font-size: 10px;
  font-weight: 700;
  color: #7f1d1d;
  text-decoration: underline;
}
.proto-empty-items {
  text-align: center;
  padding: 32px 0;
  color: #94a3b8;
  background: #f8fafc;
  border: 1px dashed #e2e8f0;
  border-radius: 6px;
}
.v.text-muted {
  color: #94a3b8 !important;
  font-weight: 500 !important;
}
.proto-empty-standby {
  text-align: center;
  padding: 36px 20px;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}
.standby-icon {
  font-size: 32px;
  margin-bottom: 8px;
}
.standby-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 6px;
}
.standby-desc {
  font-size: 12px;
  color: #64748b;
  line-height: 1.6;
}
.standby-shortcut a {
  color: #2563eb;
  font-weight: 700;
  text-decoration: underline;
  cursor: pointer;
}
.standby-shortcut a:hover {
  color: #1d4ed8;
}

/* 卡片 4 底部实时判定看板 */
.proto-foot-stats {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
}
.proto-stat-items {
  display: flex;
  align-items: center;
  gap: 16px;
  color: #64748b;
}
.proto-stat-items b {
  color: #1e293b;
}
.proto-total-badge {
  background: #f1f5f9;
  padding: 2px 10px;
  border-radius: 4px;
  color: #334155;
  font-weight: 600;
}
.proto-judge-suggest {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}
.judge-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.judge-dot.dot-pass {
  background: #10b981;
}
.judge-dot.dot-warn {
  background: #ef4444;
}
.judge-lbl {
  color: #475569;
  font-weight: 500;
}
.judge-val {
  font-weight: 700;
}
.judge-val.text-pass {
  color: #059669;
}
.judge-val.text-warn {
  color: #dc2626;
}
.judge-explain {
  color: #94a3b8;
}

/* 最终结论与提交栏 */
.proto-foot-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  margin-top: 10px;
  border-top: 1px solid #f1f5f9;
}
.proto-result-group {
  display: flex;
  align-items: center;
  gap: 10px;
}
.proto-result-lbl {
  font-size: 12px;
  font-weight: 700;
  color: #334155;
}
.proto-result-btns {
  display: inline-flex;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 2px;
  gap: 2px;
}
.proto-res-btn {
  padding: 4px 16px;
  border-radius: 4px;
  border: none;
  background: transparent;
  font-size: 12px;
  font-weight: 500;
  color: #475569;
  cursor: pointer;
  transition: all 0.15s;
}
.proto-res-btn.res-pass.active {
  background: #059669;
  color: #ffffff;
  font-weight: 700;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}
.proto-res-btn.res-rework.active {
  background: #d97706;
  color: #ffffff;
  font-weight: 700;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}
.proto-res-btn.res-scrap.active {
  background: #dc2626;
  color: #ffffff;
  font-weight: 700;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}
.proto-action-btns {
  display: flex;
  align-items: center;
  gap: 10px;
}
.proto-btn-reset {
  height: 32px;
  padding: 0 16px;
  border: 1px solid #cbd5e1;
  background: #ffffff;
  color: #334155;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  transition: all 0.15s;
}
.proto-btn-reset:hover {
  background: #f8fafc;
  border-color: #94a3b8;
}
.proto-btn-submit {
  height: 32px;
  padding: 0 20px;
  border: none;
  background: #0f172a;
  color: #ffffff;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.15s;
}
.proto-btn-submit:hover {
  background: #1e293b;
}
.btn-ico {
  width: 14px;
  height: 14px;
}

/* ==================== 独立缺陷登记弹窗样式 ==================== */
.defect-modal-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.defect-item-hero {
  background: #f7f8fa;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.hero-header {
  display: flex;
  align-items: center;
  gap: 8px;
}
.hero-name {
  font-size: 14px;
  font-weight: 600;
  color: #1d2129;
}
.hero-code {
  font-size: 12px;
  color: #86909c;
  background: #fff;
  border: 1px solid #e5e6eb;
  padding: 1px 6px;
  border-radius: 4px;
}
.hero-std {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 12px;
  line-height: 1.5;
}
.hero-std .lbl {
  color: #86909c;
  flex-shrink: 0;
}
.hero-std .val {
  color: #4e5969;
}
.hero-ac {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11px;
}
.hero-ac .ac-tag {
  background: #e8f3ff;
  color: #165dff;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}
.hero-ac .ac-tag.warn {
  background: #fff7e8;
  color: #ff7d00;
}
.sample-scope {
  color: #86909c;
}

.defect-form-block {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.defect-field-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.defect-field-lbl {
  font-size: 13px;
  font-weight: 600;
  color: #1d2129;
}
.defect-field-lbl.required::before {
  content: '* ';
  color: #f53f3f;
}
.field-qty-stepper {
  display: flex;
  align-items: center;
  gap: 12px;
}
.stepper-input {
  width: 140px;
}
.stepper-tip {
  font-size: 12px;
  color: #86909c;
}
.quick-tags-box {
  display: flex;
  flex-direction: column;
  gap: 6px;
  background: #fafafa;
  border: 1px dashed #e5e6eb;
  padding: 8px 10px;
  border-radius: 6px;
  margin-bottom: 6px;
}
.quick-title {
  font-size: 11px;
  color: #86909c;
}
.tags-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.defect-tag-chip {
  font-size: 11px;
  color: #4e5969;
  background: #ffffff;
  border: 1px solid #dcdfe6;
  padding: 2px 8px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.15s ease;
  user-select: none;
}
.defect-tag-chip:hover {
  color: #165dff;
  border-color: #165dff;
  background: #f2f7ff;
}
.defect-textarea {
  font-size: 13px;
}

.photo-upload-gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}
.photo-thumb-card {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #e5e6eb;
}
.photo-thumb-card .thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.btn-del-photo {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  line-height: 1;
}
.btn-del-photo:hover {
  background: #f53f3f;
}
.btn-upload-tile {
  width: 64px;
  height: 64px;
  border: 1px dashed #c9cdd4;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  color: #86909c;
  cursor: pointer;
  background: #fafafa;
  transition: all 0.2s ease;
}
.btn-upload-tile:hover {
  border-color: #165dff;
  color: #165dff;
  background: #f2f7ff;
}
.btn-upload-tile .cam-icon {
  font-size: 18px;
}
.upload-text {
  font-size: 10px;
}
.defect-modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.btn-confirm-defect {
  font-weight: 600;
}

/* AI 视觉质检大模型报告卡片 */
.detail-ai-card {
  margin: 14px 0 16px;
  border-radius: 8px;
  padding: 12px 16px;
  background: var(--color-fill-1);
  border: 1px solid var(--color-border-2);
  border-left: 4px solid rgb(var(--primary-6));
}
.detail-ai-card.ai-box-success {
  border-left-color: rgb(var(--success-6));
}
.detail-ai-card.ai-box-processing {
  border-left-color: rgb(var(--arcoblue-6));
}
.detail-ai-card.ai-box-pending {
  border-left-color: rgb(var(--warning-6));
}
.detail-ai-card.ai-box-failed {
  border-left-color: var(--color-text-4);
}
.ai-card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.ai-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-badge-icon {
  font-size: 16px;
}
.ai-title-text {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-1);
}
.ai-score-pill {
  font-size: 12px;
  color: var(--color-text-2);
  background: var(--color-bg-1);
  padding: 2px 10px;
  border-radius: 12px;
  border: 1px solid var(--color-border-2);
}
.ai-score-pill strong {
  color: rgb(var(--primary-6));
  font-size: 14px;
}
.ai-summary-text {
  font-size: 13px;
  line-height: 1.6;
  color: var(--color-text-1);
  background: var(--color-bg-2);
  padding: 8px 12px;
  border-radius: 6px;
  border: 1px dashed var(--color-border-3);
}
</style>
