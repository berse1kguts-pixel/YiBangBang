// ybb-app/src/api/index.js
import request from '../utils/request.js'
import { config } from '../config/index.js'
import { appStorage } from '../utils/storage.js'

export const authApi = {
  // 租户员工登录
  login: (data) => request.post('/auth/tenant/login', data),
  // 获取当前登录用户画像与菜单
  getProfile: () => request.get('/tenant/profile')
}

export const sewApi = {
  // 扫码解析扎单及工序路线
  scan: (bundleNo) => request.get('/tenant/sew/scan', { bundleNo }),
  // 今日工况统计（任务/报工/计件口径/质检工作量）
  getTodayStats: () => request.get('/tenant/sew/today-stats'),
  // 提交工序报工
  report: (data) => request.post('/tenant/sew/report', data),
  // 流转台账流水
  getFlows: (params) => request.get('/tenant/sew/flows', params),
  // 流转按扎聚合
  getFlowSummary: (params) => request.get('/tenant/sew/flow-summary', params),
  // 扎单流转轨迹
  trace: (bundleNo) => request.get('/tenant/sew/trace', { bundleNo }),
  // 在制看板
  getBoard: (params) => request.get('/tenant/sew/board', params),
  // 已发扎在制列表（按班组）
  getIssued: (params) => request.get('/tenant/sew/issued', params)
}

export const qcApi = {
  // 质检概览统计 (今日指标)
  getSummary: (params) => request.get('/tenant/qc/records/summary', params),
  // 质检台账分页
  getRecords: (params) => request.get('/tenant/qc/records', params),
  // 质检项标准字典
  getItems: (params) => request.get('/tenant/qc/items', params),
  // 质检方案选项 (按工段)
  getPlanOptions: (params) => request.get('/tenant/qc/plans/options', params),
  // 质检方案详情
  getPlanDetail: (id) => request.get(`/tenant/qc/plans/${id}`),
  // 提交质检记录
  submit: (data) => request.post('/tenant/qc/records', data),
  // AI 拍照快检极简提交（上传照片即完成，后台异步 AI 识图评估）
  submitAiPhoto: (data) => request.post('/tenant/qc/records/ai-photo', data),
  // 扫码识别生产上下文
  scanBundle: (code) => request.get('/tenant/qc/records/scan-bundle', { code }),
  // 质检候选人
  getInspectors: () => request.get('/tenant/qc/records/inspectors')
}

export const cutApi = {
  // 裁剪报工统计
  getSummary: (reportType) => request.get('/tenant/cut-reports/summary', { reportType }),
  // 分包批次列表
  getBatches: (params) => request.get('/tenant/cut-bundles/batches', params),
  // 批次扎包明细
  getBatchDetails: (batchId) => request.get(`/tenant/cut-bundles/batches/${batchId}/details`),
  // 待分包床次
  getPendingBeds: (params) => request.get('/tenant/cut-bundles/pending-beds', params)
}

export const productApi = {
  // 分页查询本地 MES 已入库的 BOM 清单
  getLocalBoms: (params) => request.get('/kingdee/bom/local/page', params),
  // 查询指定 BOM 详情及用料明细分录
  getBomDetail: (id) => request.get('/kingdee/bom/local/detail', { id }),
  // 查询本地商品档案
  getProducts: (params) => request.get('/kingdee/product/local/page', params)
}

export const scheduleApi = {
  // 获取企业端车间生产排产单列表
  getList: (params) => request.get('/tenant/schedules', params),
  // 获取排产单详情
  getDetail: (id) => request.get(`/tenant/schedules/${id}`)
}

export const teamApi = {
  // 选择员工分页（代报工选人用）
  getEmployees: (params) => request.get('/tenant/production-teams/employees', params)
}

export const boardApi = {
  // 车间主任生产大盘：订单完成度/压力/未排产/交付风险/工段在制
  getManagerBoard: () => request.get('/tenant/board/manager'),
  // 老板经营概览：准时交付率/在手订单/产出/合格率/延误风险
  getBossBoard: () => request.get('/tenant/board/boss'),
  // 组长工段任务完成情况（按所属工段/班组过滤）
  getLeaderBoard: () => request.get('/tenant/board/leader')
}

export const sloganApi = {
  // 随机取一条启用的暖心提示语（退出/交接班小结用，管理员可维护）
  getRandom: (scene) => request.get('/tenant/slogans/random', { scene })
}

export const fileApi = {
  // 统一文件与质检凭证拍照上传接口（调用后台 /api/file/upload?category=qc）
  upload: (filePath, category = 'qc') => {
    return new Promise((resolve, reject) => {
      const token = appStorage.get('token')
      const tenantId = appStorage.get('tenant_id', config.defaultTenantId)

      const headers = {
        'tenant-id': String(tenantId)
      }
      if (token) {
        headers['Authorization'] = `Bearer ${token}`
      }

      const url = `${config.baseUrl}/file/upload?category=${encodeURIComponent(category)}`

      // #ifdef H5
      // H5 下 <input type=file> 拿到的是 File 对象，uni.uploadFile 只接受本地路径字符串，
      // 传 File 对象会导致请求根本不发出（Network 无请求）。改用原生 fetch + FormData 上传。
      if (typeof File !== 'undefined' && filePath instanceof File) {
        const form = new FormData()
        form.append('file', filePath, filePath.name)
        fetch(url, { method: 'POST', headers, body: form })
          .then(async (resp) => {
            if (!resp.ok) throw new Error(`HTTP ${resp.status}`)
            const resData = await resp.json()
            if (resData.code === 200 || resData.code === 0 || resData.success) {
              resolve(resData.data !== undefined ? resData.data : resData)
            } else {
              const msg = resData.msg || '上传失败'
              uni.showToast({ title: msg, icon: 'none' })
              reject(new Error(msg))
            }
          })
          .catch((err) => reject(err))
        return
      }
      // #endif

      uni.uploadFile({
        url,
        filePath,
        name: 'file',
        header: headers,
        success: (res) => {
          if (res.statusCode >= 200 && res.statusCode < 300) {
            try {
              const resData = JSON.parse(res.data)
              if (resData.code === 200 || resData.code === 0 || resData.success) {
                const data = resData.data !== undefined ? resData.data : resData
                resolve(data)
              } else {
                const msg = resData.msg || '上传失败'
                uni.showToast({ title: msg, icon: 'none' })
                reject(new Error(msg))
              }
            } catch (e) {
              resolve({ fileUrl: filePath })
            }
          } else {
            uni.showToast({ title: `上传失败(${res.statusCode})`, icon: 'none' })
            reject(new Error(`HTTP ${res.statusCode}`))
          }
        },
        fail: (err) => {
          // 在单机调试或离线环境下 Fail-open 保留本地预览
          resolve({ fileUrl: filePath, local: true })
        }
      })
    })
  }
}

export const messageApi = {
  // 获取个人业务消息列表
  getList: (params) => request.get('/tenant/messages', params),
  // 获取未读消息数
  getUnreadCount: () => request.get('/tenant/messages/unread-count'),
  // 标记消息为已读
  markRead: (ids) => request.post('/tenant/messages/read', ids),
  // 全部标记已读
  markAllRead: () => request.post('/tenant/messages/read-all')
}

