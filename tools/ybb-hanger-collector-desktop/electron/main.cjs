const { app, BrowserWindow, Menu, dialog, ipcMain } = require('electron');
const path = require('path');
const fs = require('fs');
const mysql = require('mysql2/promise');

// 1. 禁用 GPU 硬件加速，彻底避免工控机/集显环境下 GPU 缓存拒绝访问崩溃
app.disableHardwareAcceleration();
app.commandLine.appendSwitch('disable-gpu');
app.commandLine.appendSwitch('no-sandbox');

// 2. 规范化 Windows 用户数据目录，避免中文名引发权限问题
app.setAppUserModelId('com.ybb.mes.hanger.collector');
const userDataPath = path.join(app.getPath('appData'), 'ybb-hanger-collector');
try {
  if (!fs.existsSync(userDataPath)) {
    fs.mkdirSync(userDataPath, { recursive: true });
  }
  app.setPath('userData', userDataPath);
} catch (e) {
  // 忽略
}

let mainWindow = null;

function createWindow() {
  const iconPath = path.join(__dirname, 'icon.ico');

  mainWindow = new BrowserWindow({
    width: 1080,
    height: 750,
    minWidth: 920,
    minHeight: 640,
    title: '衣帮帮 MES · 车间吊挂数采客户端',
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    autoHideMenuBar: true,
    titleBarStyle: 'hidden',
    titleBarOverlay: {
      color: '#f0f1f3',
      symbolColor: '#18181b',
      height: 44
    },
    show: true,
    center: true,
    backgroundColor: '#fbfcfd',
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      preload: path.join(__dirname, 'preload.cjs'),
    },
  });

  Menu.setApplicationMenu(null);

  // 快捷键支持：按 F12 打开控制台，Ctrl+R 刷新
  mainWindow.webContents.on('before-input-event', (event, input) => {
    if (input.key === 'F12' && input.type === 'keyDown') {
      mainWindow.webContents.toggleDevTools();
      event.preventDefault();
    }
  });

  // 寻址 index.html
  let targetHtml = path.join(__dirname, '../dist/index.html');
  if (!fs.existsSync(targetHtml)) {
    targetHtml = path.join(app.getAppPath(), 'dist/index.html');
  }

  if (fs.existsSync(targetHtml)) {
    mainWindow.loadFile(targetHtml).catch((err) => {
      dialog.showErrorBox('页面加载错误', `加载失败: ${err.message}`);
    });
  } else {
    dialog.showErrorBox('文件缺失', `未找到前端构建文件: ${targetHtml}`);
  }

  mainWindow.show();
  mainWindow.focus();

  mainWindow.on('closed', () => {
    mainWindow = null;
  });
}

function getRealExePath() {
  return process.env.PORTABLE_EXECUTABLE_FILE || app.getPath('exe');
}

// 确保单实例运行
const gotTheLock = app.requestSingleInstanceLock();
if (!gotTheLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore();
      mainWindow.focus();
    }
  });

  app.whenReady().then(() => {
    // 打包环境下默认写入开机自启动（使用 portable 真实 exe 路径，避免写入 Temp 临时目录）
    if (app.isPackaged) {
      try {
        const exePath = getRealExePath();
        const settings = app.getLoginItemSettings({ path: exePath });
        if (!settings.openAtLogin) {
          app.setLoginItemSettings({ openAtLogin: true, path: exePath });
        }
      } catch (e) {
        console.error('Failed to set auto launch on startup:', e);
      }
    }
    createWindow();
  });
}

ipcMain.handle('hanger:getAutoLaunch', () => {
  try {
    const exePath = getRealExePath();
    const settings = app.getLoginItemSettings({ path: exePath });
    return { ok: true, enabled: Boolean(settings.openAtLogin), path: exePath };
  } catch (err) {
    return { ok: false, enabled: false, error: err.message || String(err) };
  }
});

ipcMain.handle('hanger:setAutoLaunch', (_event, enabled) => {
  try {
    const exePath = getRealExePath();
    app.setLoginItemSettings({
      openAtLogin: Boolean(enabled),
      path: exePath,
    });
    return { ok: true, enabled: Boolean(enabled), path: exePath };
  } catch (err) {
    return { ok: false, error: err.message || String(err) };
  }
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') {
    app.quit();
  }
});

// ==================== 吊挂中间库(MySQL) 与 云端网关 IPC ====================

async function createMysqlConn(cfg) {
  return mysql.createConnection({
    host: cfg.host || '127.0.0.1',
    port: Number(cfg.port) || 3306,
    user: cfg.user || 'root',
    password: cfg.password || '',
    database: cfg.database || 'open',
    connectTimeout: 8000,
  });
}

// 1. 测试杰克 IHS-Open 中间库连通性
ipcMain.handle('hanger:testDbConnection', async (_event, jackConfig) => {
  let conn;
  try {
    conn = await createMysqlConn(jackConfig);
    const tableName = (jackConfig.table || 'dg_route_record').replace(/[^a-zA-Z0-9_]/g, '');
    const [rows] = await conn.query(
      `SELECT COUNT(*) AS totalCount, COALESCE(MAX(id), 0) AS maxId FROM \`${tableName}\``
    );
    const stat = rows[0] || { totalCount: 0, maxId: 0 };
    return { ok: true, totalCount: Number(stat.totalCount), maxId: Number(stat.maxId) };
  } catch (err) {
    return { ok: false, error: err.message || String(err) };
  } finally {
    if (conn) await conn.end().catch(() => {});
  }
});

// 2. 增量轮询杰克中间库 (多表支持: dg_route_record / dg_daily_record / dg_qc_record)
ipcMain.handle('hanger:pollJackRecords', async (_event, { jackConfig, lastId, batchSize }) => {
  let conn;
  try {
    conn = await createMysqlConn(jackConfig);
    const tableName = (jackConfig.table || 'dg_route_record').replace(/[^a-zA-Z0-9_]/g, '');
    const limit = Math.min(Math.max(Number(batchSize) || 100, 1), 1000);
    const minId = Number(lastId) || 0;

    let sql = '';
    if (tableName === 'dg_daily_record') {
      sql = `
        SELECT
          id, hanger_no, barcode, mo_no, order_no, style_no, color, size,
          line_no, station_no, staff_no, staff_name,
          process_code, process_name, process_price,
          quantity AS garments, elapsed,
          DATE_FORMAT(COALESCE(create_time, process_date), '%Y-%m-%d %H:%i:%s') AS work_time_str,
          NULL AS begin_time_str, NULL AS end_time_str
        FROM \`dg_daily_record\`
        WHERE id > ? ORDER BY id ASC LIMIT ?
      `;
    } else if (tableName === 'dg_qc_record') {
      sql = `
        SELECT
          id, hanger_no, barcode, mo_no, order_no, style_no, color, size,
          COALESCE(rework_line, line_no) AS line_no,
          COALESCE(rework_station, station_no) AS station_no,
          COALESCE(rework_staff_no, staff_no) AS staff_no,
          COALESCE(rework_staff_name, staff_name) AS staff_name,
          'QC_REWORK' AS process_code,
          COALESCE(rework_process_name, start_process_name, '质检返修') AS process_name,
          0 AS process_price, garments, 0 AS elapsed,
          DATE_FORMAT(COALESCE(create_time, qc_date), '%Y-%m-%d %H:%i:%s') AS work_time_str,
          NULL AS begin_time_str, NULL AS end_time_str
        FROM \`dg_qc_record\`
        WHERE id > ? ORDER BY id ASC LIMIT ?
      `;
    } else {
      sql = `
        SELECT
          id, hanger_no, barcode, mo_no, order_no, style_no, color, size,
          line_no, station_no, staff_no, staff_name,
          process_code, process_name, process_price,
          garments, elapsed,
          DATE_FORMAT(COALESCE(complete_time, create_time), '%Y-%m-%d %H:%i:%s') AS work_time_str,
          DATE_FORMAT(start_time, '%Y-%m-%d %H:%i:%s') AS begin_time_str,
          DATE_FORMAT(leave_time, '%Y-%m-%d %H:%i:%s') AS end_time_str
        FROM \`${tableName}\`
        WHERE id > ? ORDER BY id ASC LIMIT ?
      `;
    }

    const [rows] = await conn.query(sql, [minId, limit]);
    const records = rows.map((r) => {
      let cleanRaw = {};
      try {
        cleanRaw = JSON.parse(JSON.stringify(r));
      } catch (e) {
        cleanRaw = { id: r.id };
      }
      return {
        sourceRecordId: String(r.id),
        moNo: r.mo_no || '',
        orderNo: r.order_no || '',
        styleNo: r.style_no || '',
        colorName: r.color || '',
        sizeName: r.size || '',
        workLine: r.line_no != null ? String(r.line_no) : '',
        stationNo: r.station_no != null ? String(r.station_no) : '',
        empId: r.staff_no || '',
        empName: r.staff_name || '',
        operationCode: r.process_code || '',
        operationName: r.process_name || '',
        qty: r.garments != null ? Number(r.garments) : 1,
        payRate: r.process_price != null ? Number(r.process_price) : 0,
        workTime: r.work_time_str || '',
        beginTime: r.begin_time_str || null,
        endTime: r.end_time_str || null,
        cycleTimeSeconds: r.elapsed != null ? Number(r.elapsed) : null,
        rackCard: r.hanger_no || r.barcode || '',
        rawData: cleanRaw,
      };
    });

    const maxId = rows.length > 0 ? Number(rows[rows.length - 1].id) : minId;
    return { ok: true, records, maxId };
  } catch (err) {
    return { ok: false, error: err.message || String(err), records: [], maxId: Number(lastId) || 0 };
  } finally {
    if (conn) await conn.end().catch(() => {});
  }
});

// 3. 推送批量数据到云端 ybb-open-gateway (通过 Node.js 主线程发起，突破渲染进程跨域/沙箱限制)
ipcMain.handle('hanger:pushToCloud', async (_event, options) => {
  const { url, clientId, clientSecret, payload } = options || {};
  try {
    const headers = {
      'Content-Type': 'application/json',
    };
    if (clientId) headers['X-Client-Id'] = String(clientId).trim();
    if (clientSecret) headers['X-Client-Secret'] = String(clientSecret).trim();

    const resp = await fetch(url, {
      method: 'POST',
      headers,
      body: JSON.stringify(payload),
    });
    const data = await resp.json().catch(() => ({}));
    return {
      ok: resp.ok && (data.code === 200 || data.code === 0 || data.success),
      status: resp.status,
      data,
    };
  } catch (err) {
    return { ok: false, error: err.message || String(err) };
  }
});

// 4. 云端网关连通性探活
ipcMain.handle('hanger:pingCloud', async (_event, options) => {
  const { url, clientId, clientSecret } = options || {};
  try {
    const headers = {};
    if (clientId) headers['X-Client-Id'] = String(clientId).trim();
    if (clientSecret) headers['X-Client-Secret'] = String(clientSecret).trim();

    const resp = await fetch(url, {
      method: 'GET',
      headers,
    });
    const data = await resp.json().catch(() => ({}));
    return {
      ok: resp.ok && (data.code === 200 || data.code === 0),
      status: resp.status,
      data,
    };
  } catch (err) {
    return { ok: false, error: err.message || String(err) };
  }
});
