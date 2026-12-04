import QRCode from 'qrcode'

const MOBILE_PATH = '/m/cut-report'

export function reportUrl(token) {
  const base = import.meta.env.VITE_PUBLIC_BASE_URL || window.location.origin
  return `${base}${MOBILE_PATH}?token=${encodeURIComponent(token || '')}`
}

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function qty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  return Number.isNaN(num) ? String(value) : String(Math.round(num * 100) / 100)
}

function buildTicketHtml(ticket, dataUrl) {
  const rows = (ticket.sizes || [])
    .map(
      (size) => `<tr>
        <td>${escapeHtml(size.colorName || '-')}</td>
        <td>${escapeHtml(size.sizeCode || '-')}</td>
        <td class="num">${qty(size.planQty)}</td>
        <td class="num">${qty(size.actualQty)}</td>
        <td class="num">${qty(size.remainQty)}</td>
      </tr>`
    )
    .join('')
  return `<div class="ticket">
    <div class="head">
      <div>
        <div class="title">床次工票</div>
        <div class="no">裁剪单号：${escapeHtml(ticket.cutPlanNo)}</div>
        <div class="no">排产单号：${escapeHtml(ticket.scheduleNo || '-')}</div>
      </div>
      <div class="qr">
        <img src="${dataUrl}" alt="报工二维码">
        <span>扫码报工</span>
      </div>
    </div>
    <div class="meta">
      <div>商品：<b>${escapeHtml(ticket.productName || '-')}</b></div>
      <div>编码：<b>${escapeHtml(ticket.productNumber || '-')}</b></div>
      <div>裁剪班组：<b>${escapeHtml(ticket.teamName || '-')}</b></div>
      <div>裁剪日期：<b>${escapeHtml(ticket.cutDate || '-')}</b></div>
    </div>
    <div class="bed">
      <span>床号：<b>${escapeHtml(ticket.bedNo)}</b></span>
      <span>层数：<b>${escapeHtml(ticket.layerCount ?? '-')}</b></span>
      <span>计划：<b>${qty(ticket.planQty)}</b></span>
      <span>已报：<b>${qty(ticket.actualQty)}</b></span>
    </div>
    <table>
      <thead><tr><th>颜色</th><th>尺码</th><th>计划件数</th><th>已报件数</th><th>剩余件数</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
    <div class="foot">
      <span>扫码进入裁剪报工，按实际裁剪数量填写</span>
      <span>二维码令牌：${escapeHtml(ticket.qrToken)}</span>
    </div>
  </div>`
}

/**
 * 打印床次工票（A5），二维码指向移动端报工页
 * @param {Array<object>} tickets 一张或多张工票，多张时自动分页
 */
export async function printBedTickets(tickets) {
  const list = (Array.isArray(tickets) ? tickets : [tickets]).filter(Boolean)
  if (!list.length) {
    throw new Error('没有可打印的床票')
  }
  const blocks = []
  for (const ticket of list) {
    if (!ticket.qrToken) {
      throw new Error(`床次 ${ticket.bedNo || ''} 的工票二维码未生成，请刷新后重试`)
    }
    const dataUrl = await QRCode.toDataURL(reportUrl(ticket.qrToken), {
      width: 360,
      margin: 1,
      errorCorrectionLevel: 'M'
    })
    blocks.push(buildTicketHtml(ticket, dataUrl))
  }

  const html = `<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8">
<title>床次工票 ${escapeHtml(list[0].cutPlanNo || '')}</title>
<style>
  @page { size: A5; margin: 8mm; }
  * { box-sizing: border-box; }
  body { margin: 0; font-family: "Microsoft YaHei", Arial, sans-serif; color: #1d2129; }
  .ticket { width: 100%; border: 1.5px solid #1d2129; border-radius: 6px; padding: 10px 12px; page-break-after: always; }
  .ticket:last-child { page-break-after: auto; }
  .head { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 1px dashed #86909c; padding-bottom: 8px; }
  .title { font-size: 20px; font-weight: 700; letter-spacing: 2px; }
  .no { font-size: 12px; color: #4e5969; margin-top: 4px; }
  .qr { text-align: center; }
  .qr img { width: 108px; height: 108px; display: block; }
  .qr span { font-size: 10px; color: #4e5969; }
  .meta { display: grid; grid-template-columns: 1fr 1fr; gap: 4px 16px; font-size: 12px; padding: 8px 0; }
  .meta b { font-weight: 600; }
  .bed { display: flex; gap: 18px; font-size: 13px; background: #f2f3f5; border-radius: 4px; padding: 6px 10px; margin-bottom: 8px; }
  .bed b { font-weight: 700; }
  table { width: 100%; border-collapse: collapse; font-size: 12px; }
  th, td { border: 1px solid #86909c; padding: 4px 6px; text-align: center; }
  th { background: #f2f3f5; font-weight: 600; }
  td.num { font-family: Consolas, monospace; }
  .foot { margin-top: 8px; font-size: 11px; color: #4e5969; display: flex; justify-content: space-between; }
</style></head>
<body>
  ${blocks.join('\n')}
  <script>
    window.onload = function () { setTimeout(function () { window.print(); }, 200); };
  </script>
</body></html>`

  const win = window.open('', '_blank', 'width=900,height=760')
  if (!win) {
    throw new Error('打印窗口被浏览器拦截，请允许弹出窗口后重试')
  }
  win.document.open()
  win.document.write(html)
  win.document.close()
}
