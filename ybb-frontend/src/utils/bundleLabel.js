import QRCode from 'qrcode'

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

function buildLabelHtml(bundle, dataUrl) {
  return `<div class="label">
    <div class="main">
      <div class="no">${escapeHtml(bundle.bundleNo)}</div>
      <div class="row"><b>${escapeHtml(bundle.productNumber || '-')}</b> ${escapeHtml(bundle.productName || '')}</div>
      <div class="row spec">${escapeHtml(bundle.colorName || '-')} / ${escapeHtml(bundle.sizeCode || '-')}</div>
      <div class="meta">
        <span class="qty">${qty(bundle.qty)} 件</span>
        <span>${escapeHtml(bundle.cutPlanNo || '')} · 床次 ${escapeHtml(bundle.bedNo || '-')}</span>
      </div>
    </div>
    <div class="qr">
      <img src="${dataUrl}" alt="扎号二维码">
      <span>扎号</span>
    </div>
  </div>`
}

/**
 * 打印扎包标签（50mm × 30mm，一扎一张，支持批量）
 * @param {Array<object>|object} bundles 扎包数据，至少包含 bundleNo / qty
 */
export async function printBundleLabels(bundles) {
  const list = (Array.isArray(bundles) ? bundles : [bundles]).filter(Boolean)
  if (!list.length) {
    throw new Error('没有可打印的扎包标签')
  }

  const blocks = []
  for (const bundle of list) {
    if (!bundle.bundleNo) {
      throw new Error('扎包号为空，无法生成标签')
    }
    const dataUrl = await QRCode.toDataURL(bundle.bundleNo, {
      width: 240,
      margin: 1,
      errorCorrectionLevel: 'M'
    })
    blocks.push(buildLabelHtml(bundle, dataUrl))
  }

  const html = `<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8">
<title>扎包标签 ${escapeHtml(list[0].bundleNo || '')}</title>
<style>
  @page { size: 50mm 30mm; margin: 1.5mm; }
  * { box-sizing: border-box; }
  html, body { margin: 0; padding: 0; }
  body { font-family: "Microsoft YaHei", Arial, sans-serif; color: #1d2129; }
  .label {
    width: 47mm; height: 27mm;
    border: 0.4mm solid #1d2129; border-radius: 1.2mm;
    padding: 1.2mm 1.6mm;
    display: flex; gap: 1.5mm;
    page-break-after: always;
    overflow: hidden;
  }
  .label:last-child { page-break-after: auto; }
  .main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
  .no { font-family: Consolas, monospace; font-size: 10pt; font-weight: 700; line-height: 1.15; letter-spacing: 0.2px; }
  .row { font-size: 6.5pt; line-height: 1.25; margin-top: 0.6mm; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .row b { font-weight: 700; }
  .spec { font-size: 8pt; font-weight: 700; display: flex; align-items: baseline; gap: 1mm; }
  .meta { margin-top: auto; display: flex; flex-direction: column; gap: 0.4mm; font-size: 6pt; color: #4e5969; }
  .qty { font-size: 9pt; font-weight: 700; color: #1d2129; }
  .qr { width: 15mm; flex: none; display: flex; flex-direction: column; align-items: center; justify-content: center; }
  .qr img { width: 14mm; height: 14mm; display: block; }
  .qr span { font-size: 5.5pt; color: #4e5969; margin-top: 0.3mm; }
</style></head>
<body>
  ${blocks.join('\n')}
  <script>
    window.onload = function () { setTimeout(function () { window.print(); }, 200); };
  </script>
</body></html>`

  const win = window.open('', '_blank', 'width=520,height=460')
  if (!win) {
    throw new Error('打印窗口被浏览器拦截，请允许弹出窗口后重试')
  }
  win.document.open()
  win.document.write(html)
  win.document.close()
}
