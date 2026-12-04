<template>
  <div class="gpt-app">
    <!-- 1. 左侧沉浸式极简侧边栏 (GPT / Codex / Linear 质感) -->
    <aside class="gpt-sidebar">
      <!-- 品牌头部 -->
      <div class="sidebar-header">
        <div class="brand-box">
          <img src="./assets/logo.png" class="brand-logo" alt="衣帮帮" />
          <div class="brand-info">
            <span class="brand-name">衣帮帮 MES</span>
            <span class="brand-desc">制衣车间数采边缘端</span>
          </div>
        </div>
      </div>

      <!-- 状态指示条 -->
      <div class="sidebar-status-banner">
        <span class="pulse-dot" :class="{ 'pulse-active': status.isRunning }"></span>
        <span class="status-text">{{ status.isRunning ? '边缘采集引擎运行中' : '服务已暂停' }}</span>
        <button class="status-toggle-btn" @click="handleToggleRunning">
          {{ status.isRunning ? '暂停' : '启动' }}
        </button>
      </div>

      <!-- 导航项 -->
      <nav class="sidebar-nav">
        <div class="nav-section-title">核心功能</div>
        <button 
          v-for="item in navItems" 
          :key="item.key" 
          class="nav-item" 
          :class="{ active: currentTab === item.key }"
          @click="currentTab = item.key"
        >
          <span class="nav-icon" v-html="item.icon"></span>
          <span class="nav-label">{{ item.label }}</span>
          <span v-if="item.badge" class="nav-badge">{{ item.badge }}</span>
        </button>

        <div class="nav-section-title" style="margin-top: 20px;">系统运维</div>
        <button 
          class="nav-item" 
          :class="{ active: currentTab === 'logs' }"
          @click="currentTab = 'logs'"
        >
          <span class="nav-icon">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/></svg>
          </span>
          <span class="nav-label">控制台日志</span>
        </button>
      </nav>

      <!-- 底部系统概要 -->
      <div class="sidebar-footer">
        <div class="footer-meta">
          <div class="meta-row">
            <span class="meta-label">授权凭证</span>
            <span class="meta-val">{{ config.mesCloud.clientId ? config.mesCloud.clientId.slice(0, 14) + '..' : '未配置' }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">活跃设备</span>
            <span class="meta-val">{{ enabledDeviceCount }} / {{ config.devices.length }} 台</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">开机自启</span>
            <a-switch v-model="autoLaunch" size="small" @change="handleToggleAutoLaunch" />
          </div>
          <div class="meta-row">
            <span class="meta-label">软件版本</span>
            <span class="meta-val">v2.1.0 TS</span>
          </div>
        </div>
        <button class="quick-sync-btn" :disabled="syncing" @click="handleManualSync">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" class="btn-icon" :class="{ rotating: syncing }"><polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/></svg>
          {{ syncing ? '正在轮询全部设备...' : '立即全线同步' }}
        </button>
      </div>
    </aside>

    <!-- 2. 右侧工作区视口 (Main Viewport) -->
    <main class="gpt-main">
      <!-- 视口顶部工具栏 -->
      <header class="main-header">
        <div class="header-left">
          <h2 class="view-title">{{ currentTabTitle }}</h2>
          <span class="view-subtitle">{{ currentTabSubtitle }}</span>
        </div>
        <div class="header-right">
          <button v-if="currentTab === 'hardware'" class="action-btn-secondary" style="margin-right: 8px;" @click="handleAddDevice">
            + 新增吊挂设备
          </button>
          <button v-if="currentTab === 'hardware' || currentTab === 'cloud'" class="action-btn-primary" :disabled="saving" @click="handleSaveConfig">
            {{ saving ? '正在保存...' : '保存并生效' }}
          </button>
          <button v-if="currentTab === 'logs'" class="action-btn-secondary" @click="logs = []">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            清空终端
          </button>
        </div>
      </header>

      <!-- 视口内容容器 -->
      <div class="main-scrollable">
        <!-- 页面 1: 实时采集看板 (Overview) -->
        <div v-if="currentTab === 'dashboard'" class="tab-view dashboard-view">
          <!-- 4 个极简指标卡片 -->
          <div class="kpi-grid">
            <div class="kpi-card">
              <span class="kpi-label">今日全线已入库产量</span>
              <div class="kpi-value-row">
                <span class="kpi-num">{{ totalPushedAll }}</span>
                <span class="kpi-unit">件</span>
              </div>
              <span class="kpi-desc">云端联合键自动幂等校验</span>
            </div>

            <div class="kpi-card">
              <span class="kpi-label">在线并发采集设备</span>
              <div class="kpi-value-row">
                <span class="kpi-num">{{ enabledDeviceCount }}</span>
                <span class="kpi-unit">/ {{ config.devices.length }} 台</span>
              </div>
              <span class="kpi-desc">每台设备独立线程按端口轮询</span>
            </div>

            <div class="kpi-card">
              <span class="kpi-label">断网离线缓存队列</span>
              <div class="kpi-value-row">
                <span class="kpi-num" :class="{ 'text-warn': status.offlineQueueCount > 0 }">{{ status.offlineQueueCount }}</span>
                <span class="kpi-unit">批次</span>
              </div>
              <span class="kpi-desc">网络恢复后优先追加补发</span>
            </div>

            <div class="kpi-card">
              <span class="kpi-label">云端 MES 接口延迟</span>
              <div class="kpi-value-row">
                <span class="kpi-num">{{ status.latencyMs }}</span>
                <span class="kpi-unit">ms</span>
              </div>
              <span class="kpi-desc">单向 HTTPS 生产接入端点</span>
            </div>
          </div>

          <!-- 现场流水表格卡片 -->
          <div class="content-panel" style="margin-top: 18px;">
            <div class="panel-header">
              <div class="panel-title-group">
                <span class="panel-title">车间多设备实时产量流水</span>
                <span class="live-pill">LIVE 心跳</span>
              </div>
              <span class="panel-hint">多产线并发抓取并归一化后统一推送</span>
            </div>

            <div class="table-wrap">
              <table class="clean-table">
                <colgroup>
                  <col style="width: 135px;" />
                  <col style="width: 210px;" />
                  <col style="width: 110px;" />
                  <col style="width: 100px;" />
                  <col style="width: 230px;" />
                  <col style="min-width: 180px;" />
                  <col style="width: 80px;" />
                  <col style="width: 100px;" />
                </colgroup>
                <thead>
                  <tr>
                    <th>过站时间</th>
                    <th>所属产线 / 设备</th>
                    <th>工位 / 衣架</th>
                    <th>员工</th>
                    <th>款式 / 颜色 / 尺码</th>
                    <th>工序名称</th>
                    <th style="text-align: center;">数量</th>
                    <th style="text-align: right;">工价</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-if="recentRecords.length === 0">
                    <td colspan="8" class="empty-table-cell">暂无实时流水数据，正在持续监听吊挂过站...</td>
                  </tr>
                  <tr v-for="r in pagedRecords" :key="r.sourceRecordId + '_' + (r.lineName || '') + '_' + r.recordTime">
                    <td class="mono-text" style="line-height: 1.35; white-space: nowrap;">
                      <div style="font-weight: 600; color: #1e293b;">{{ r.recordTime?.split(' ')[1] || r.recordTime || '-' }}</div>
                      <div style="font-size: 11px; color: #64748b;">{{ r.recordTime?.split(' ')[0] || '' }}</div>
                    </td>
                    <td>
                      <div class="line-device-cell">
                        <span class="semi-bold line-name-text">{{ r.lineName || '1号吊挂线' }}</span>
                        <span class="brand-sub-badge">{{ r.brand || 'JACK' }}</span>
                      </div>
                    </td>
                    <td><span class="pill-badge">{{ r.stationName || ('工位' + r.stationCode) }}</span></td>
                    <td class="semi-bold" style="white-space: nowrap;">{{ r.employeeName }}</td>
                    <td>
                      <div class="style-col">
                        <span class="style-title">{{ r.styleCode }}</span>
                        <span class="style-detail">{{ r.colorName }} / {{ r.sizeName }}</span>
                      </div>
                    </td>
                    <td class="procedure-cell">{{ r.procedureName }}</td>
                    <td style="text-align: center;" class="semi-bold">{{ r.quantity }}</td>
                    <td style="text-align: right;" class="price-text">¥{{ r.standardPrice?.toFixed(2) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <!-- 表格底部独立分页栏 -->
            <div class="table-pagination-bar">
              <div class="table-stat-text">
                共 <span class="semi-bold" style="color: #0f172a;">{{ recentRecords.length }}</span> 条实时产量流水
              </div>
              <a-pagination
                v-model:current="tablePage"
                v-model:page-size="tablePageSize"
                :total="recentRecords.length"
                size="small"
                show-total
                show-page-size
                :page-size-options="[10, 20, 50]"
              />
            </div>
          </div>
        </div>

        <!-- 页面 2: 多台吊挂硬件配置 (Multi-Device Hardware Source) -->
        <div v-if="currentTab === 'hardware'" class="tab-view">
          <div class="multi-device-layout">
            <!-- 左侧：已配置设备节点列表 -->
            <div class="content-panel device-list-panel">
              <div class="panel-header" style="display: flex; justify-content: space-between; align-items: center;">
                <span class="panel-title">吊挂设备节点 ({{ config.devices.length }})</span>
                <button type="button" class="btn-add-device-mini" @click="handleAddDevice">
                  + 新增产线
                </button>
              </div>
              <div class="device-list-body">
                <div
                  v-for="dev in config.devices"
                  :key="dev.id"
                  class="device-item"
                  :class="{ active: selectedDeviceId === dev.id }"
                  @click="selectedDeviceId = dev.id"
                >
                  <div class="device-item-top">
                    <div class="device-name-group">
                      <span class="dev-dot" :class="dev.enabled ? 'dot-on' : 'dot-off'"></span>
                      <span class="dev-name">{{ dev.lineName }}</span>
                    </div>
                    <span class="dev-brand-tag">{{ dev.brand }}</span>
                  </div>
                  <div class="device-item-meta">
                    <span class="dev-endpoint">
                      {{ dev.brand === 'JACK' ? `${dev.jack.host}:${dev.jack.port} (${dev.jack.database})` : dev.brand === 'MOCK' ? '本地仿真模拟器' : dev.api.baseUrl }}
                    </span>
                  </div>
                  <div class="device-item-bottom">
                    <span class="dev-stat">已采 {{ dev.pushedCount }} 件 · 游标 #{{ dev.lastId }}</span>
                    <label class="switch-mini" @click.stop>
                      <input type="checkbox" v-model="dev.enabled" />
                      <span>{{ dev.enabled ? '启用' : '停用' }}</span>
                    </label>
                  </div>
                </div>
              </div>
            </div>

            <!-- 右侧：当前选中设备详细参数编辑 -->
            <div v-if="activeDevice" class="content-panel device-detail-panel">
              <div class="panel-header">
                <div class="panel-title-group">
                  <span class="panel-title">{{ activeDevice.lineName }} — 连接参数</span>
                </div>
                <button v-if="config.devices.length > 1" class="delete-dev-btn" @click="handleDeleteDevice(activeDevice.id)">
                  移除该设备
                </button>
              </div>

              <div class="panel-body">
                <div class="form-grid-2">
                  <div class="form-row">
                    <label class="field-label">产线 / 设备名称</label>
                    <input type="text" v-model="activeDevice.lineName" class="clean-input" placeholder="如：1号吊挂线 / 缝制A线" />
                  </div>
                  <div class="form-row">
                    <label class="field-label">当前状态</label>
                    <div class="enable-toggle-box" @click="activeDevice.enabled = !activeDevice.enabled">
                      <span class="dev-dot" :class="activeDevice.enabled ? 'dot-on' : 'dot-off'"></span>
                      <span>{{ activeDevice.enabled ? '已启用并发采集轮询' : '已停用（不采集该设备）' }}</span>
                    </div>
                  </div>
                </div>

                <div class="form-grid-2">
                  <div class="form-row">
                    <label class="field-label">增量采集游标 (Last ID)</label>
                    <div class="input-with-action">
                      <input type="text" v-model="activeDevice.lastId" class="clean-input mono" placeholder="0" />
                      <button 
                        type="button" 
                        class="btn-input-action" 
                        @click="activeDevice.lastId = '0'; activeDevice.pushedCount = 0; addLog('INFO', `已重置 [${activeDevice.lineName}] 增量游标为 0`)"
                        title="清零重置，重新从第1条流水全量采集"
                      >
                        清零重采
                      </button>
                    </div>
                  </div>
                  <div class="form-row">
                    <label class="field-label">已成功上报记录数</label>
                    <input type="number" v-model="activeDevice.pushedCount" class="clean-input mono" disabled />
                  </div>
                </div>

                <div class="form-row">
                  <label class="field-label">吊挂硬件品牌</label>
                  <div class="brand-fixed-badge">
                    <span class="brand-badge-dot"></span>
                    <span class="brand-badge-title">杰克 (JACK) · IHS-Open 中间库 MySQL 直连采集</span>
                    <span class="brand-badge-tag">车间直连就绪</span>
                  </div>
                </div>

                <!-- 杰克特定表单 -->
                <template v-if="true">
                  <div class="form-grid-2">
                    <div class="form-row">
                      <label class="field-label">内网主机 IP</label>
                      <input type="text" v-model="activeDevice.jack.host" class="clean-input" placeholder="127.0.0.1 或 192.168.x.x" />
                    </div>
                    <div class="form-row">
                      <label class="field-label">独立端口 (Port)</label>
                      <input type="number" v-model="activeDevice.jack.port" class="clean-input" placeholder="3306" />
                    </div>
                  </div>

                  <div class="form-grid-2">
                    <div class="form-row">
                      <label class="field-label">数据库名</label>
                      <input type="text" v-model="activeDevice.jack.database" class="clean-input" placeholder="open" />
                    </div>
                    <div class="form-row">
                      <label class="field-label">产量完工采集表</label>
                      <input 
                        type="text" 
                        v-model="activeDevice.jack.table" 
                        class="clean-input mono" 
                        placeholder="dg_route_record" 
                      />
                    </div>
                  </div>

                  <div class="form-grid-2">
                    <div class="form-row">
                      <label class="field-label">数据库账号</label>
                      <input type="text" v-model="activeDevice.jack.user" class="clean-input" placeholder="ybb_mes 或 root" />
                    </div>
                    <div class="form-row">
                      <label class="field-label">数据库密码</label>
                      <input type="password" v-model="activeDevice.jack.password" class="clean-input" placeholder="••••••••" />
                    </div>
                  </div>
                </template>

                <div class="form-actions">
                  <button class="secondary-btn" :disabled="testingSource" @click="handleTestSource">
                    {{ testingSource ? '正在连接测试...' : '测试该设备连通性' }}
                  </button>
                  <button class="primary-btn" :disabled="saving" @click="handleSaveConfig">
                    保存设备配置
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 页面 3: 云端 MES 接口设置 (OAuth 2.0 永久授权对接) -->
        <div v-if="currentTab === 'cloud'" class="tab-view">
          <div class="content-panel max-w-form">
            <div class="panel-header">
              <span class="panel-title">OAuth 2.0 企业永久授权对接</span>
              <span class="panel-hint">授权码永久有效，重置后新密钥同样永久使用</span>
            </div>

            <div class="panel-body">
              <div class="info-callout">
                请在云端 MES「数据开放中心」获取本厂专属 <strong>Client ID</strong> 与 <strong>Client Secret</strong>（永久授权码）。工控机 7×24 小时免重新登录；若在云端重置密钥，旧凭证立即失效，填入新密钥即可继续永久使用。
              </div>

              <div class="form-row">
                <label class="field-label">云端 MES 服务地址 (Server Base URL)</label>
                <input type="text" v-model="config.mesCloud.serverBaseUrl" class="clean-input" placeholder="https://your-mes-domain.com" />
                <div style="font-size: 11px; color: #64748b; margin-top: 4px; font-family: Consolas, monospace;">
                  推送网关: {{ (config.mesCloud.serverBaseUrl || 'http://localhost:8088').replace(/\/+$/, '') }}/api/open/v1/hanger/push
                </div>
              </div>

              <div class="form-row">
                <label class="field-label">应用 Client ID</label>
                <input type="text" v-model="config.mesCloud.clientId" class="clean-input" placeholder="如：ybb_10000_xxxxxxxx" />
              </div>

              <div class="form-row">
                <label class="field-label">永久授权码 (Client Secret)</label>
                <input type="password" v-model="config.mesCloud.clientSecret" class="clean-input" placeholder="粘贴云端下发的永久授权密钥" />
              </div>

              <div class="form-grid-2">
                <div class="form-row">
                  <label class="field-label">工厂编号 (Factory Code)</label>
                  <input type="text" v-model="config.mesCloud.factoryCode" class="clean-input" placeholder="F001" />
                </div>
                <div class="form-row">
                  <label class="field-label">单次批量上报上限</label>
                  <input type="number" v-model="config.mesCloud.batchSize" class="clean-input" placeholder="200" />
                </div>
              </div>

              <div class="form-actions">
                <button class="secondary-btn" :disabled="testingMes" @click="handleTestMes">
                  {{ testingMes ? '正在校验永久授权...' : '验证永久授权连通性' }}
                </button>
                <button class="primary-btn" :disabled="saving" @click="handleSaveConfig">
                  保存授权配置
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 页面 4: 离线队列管理 (Offline Queue) -->
        <div v-if="currentTab === 'queue'" class="tab-view">
          <div class="content-panel">
            <div class="panel-header">
              <span class="panel-title">断网离线保护队列</span>
              <span class="panel-hint">本地 SQLite 持久化暂存</span>
            </div>
            <div class="panel-body">
              <div v-if="status.offlineQueueCount === 0" class="empty-state">
                <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#9ca3af" stroke-width="1.5"><circle cx="12" cy="12" r="10"/><path d="m9 12 2 2 4-4"/></svg>
                <p class="empty-title">离线队列已清空</p>
                <p class="empty-desc">车间网络通信正常，所有采集批次已全部上报至云端 MES。</p>
              </div>
              <div v-else>
                <p>当前暂存 {{ status.offlineQueueCount }} 个批次，网络恢复后系统会自动补发。</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 页面 5: 日志控制台 (Console Logs) -->
        <div v-if="currentTab === 'logs'" class="tab-view">
          <div class="terminal-container">
            <div class="terminal-header">
              <div class="terminal-dots">
                <span class="dot dot-red"></span>
                <span class="dot dot-yellow"></span>
                <span class="dot dot-green"></span>
              </div>
              <span class="terminal-title">ybb-edge-collector ~ system.log (UTF-8)</span>
              <div class="terminal-status-info">
                <span class="terminal-count">共 {{ logs.length }} 条记录</span>
              </div>
            </div>
            <div class="terminal-body" ref="terminalRef">
              <div v-for="l in logs" :key="l.id" class="terminal-line" :class="'t-' + l.level.toLowerCase()">
                <span class="t-time">{{ l.time }}</span>
                <span class="t-badge">{{ l.level }}</span>
                <span class="t-text">{{ l.message }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { Message } from '@arco-design/web-vue'
import type { AppConfig, SyncStatus, HangerProductionRecord, LogEntry } from './types'

// 标签导航项配置 (仿 Codex/Linear 简洁小图标)
const navItems = [
  {
    key: 'dashboard',
    label: '实时采集看板',
    icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="9"/><rect x="14" y="3" width="7" height="5"/><rect x="14" y="12" width="7" height="9"/><rect x="3" y="16" width="7" height="5"/></svg>'
  },
  {
    key: 'hardware',
    label: '吊挂硬件配置',
    icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>'
  },
  {
    key: 'cloud',
    label: '云端 MES 接口',
    icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>'
  },
  {
    key: 'queue',
    label: '离线缓存队列',
    badge: '0',
    icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>'
  }
]

const currentTab = ref('dashboard')

const currentTabTitle = computed(() => {
  switch (currentTab.value) {
    case 'dashboard': return '实时数采大屏'
    case 'hardware': return '吊挂硬件配置'
    case 'cloud': return '云端 MES 对接'
    case 'queue': return '离线持久化队列'
    case 'logs': return '实时系统日志'
    default: return ''
  }
})

const currentTabSubtitle = computed(() => {
  switch (currentTab.value) {
    case 'dashboard': return '工厂内网吊挂增量抓取、归一化与推送全貌'
    case 'hardware': return '配置车间工控机中间库 (MySQL) 或局域网 API 参数'
    case 'cloud': return 'MES 接收端点 /api/tenant/equipment/hanger/push 参数'
    case 'queue': return '网络断开时的本地 SQLite 自动兜底队列'
    case 'logs': return '边缘端控制台实时滚动输出'
    default: return ''
  }
})

// 配置持久化 Key
const CONFIG_STORAGE_KEY = 'ybb_hanger_collector_config_v2'

// 配置数据（支持同一台电脑连接多台独立IP/端口吊挂设备）
const config = ref<AppConfig>({
  pollIntervalSeconds: 5,
  mesCloud: {
    serverBaseUrl: 'http://localhost:8089',
    apiUrl: 'http://localhost:8089/api/open/v1/hanger/push',
    clientId: '',
    clientSecret: '',
    tenantId: 10000,
    factoryCode: 'F001',
    batchSize: 200
  },
  devices: [
    {
      id: 'dev-1',
      lineName: '1号吊挂线 (生产车间)',
      brand: 'JACK',
      enabled: true,
      status: 'online',
      lastId: '0',
      pushedCount: 0,
      jack: {
        host: '192.168.114.100',
        port: 3307,
        database: 'open',
        user: 'ybb_mes',
        password: '',
        table: 'dg_route_record'
      },
      api: {
        baseUrl: 'http://192.168.1.100:8080',
        dataEndpoint: '/api/Sunrise/GetWorkDetail'
      }
    }
  ]
})

const selectedDeviceId = ref<string>('dev-1')
const activeDevice = computed(() => config.value.devices.find(d => d.id === selectedDeviceId.value) || config.value.devices[0])
const enabledDeviceCount = computed(() => config.value.devices.filter(d => d.enabled).length)
const totalPushedAll = computed(() => config.value.devices.reduce((sum, d) => sum + d.pushedCount, 0))

// 运行状态
const status = ref<SyncStatus>({
  isRunning: true,
  totalPushed: 0,
  activeDevices: 1,
  totalDevices: 1,
  offlineQueueCount: 0,
  latencyMs: 16,
  lastSyncAt: '尚未同步'
})

// 实时流水与分页
const recentRecords = ref<HangerProductionRecord[]>([])
const tablePage = ref(1)
const tablePageSize = ref(10)

const pagedRecords = computed(() => {
  const start = (tablePage.value - 1) * tablePageSize.value
  return recentRecords.value.slice(start, start + tablePageSize.value)
})

// 实时日志
const logs = ref<LogEntry[]>([])

const terminalRef = ref<HTMLElement | null>(null)
const testingSource = ref(false)
const testingMes = ref(false)
const saving = ref(false)
const syncing = ref(false)
const autoLaunch = ref(true)

const addLog = (level: LogEntry['level'], message: string) => {
  const now = new Date().toTimeString().split(' ')[0]
  logs.value.push({ id: Math.random().toString(), time: now, level, message })
  if (logs.value.length > 200) logs.value.shift()
  try {
    localStorage.setItem('ybb_hanger_collector_logs_v1', JSON.stringify(logs.value.slice(-100)))
  } catch {}
  nextTick(() => {
    if (terminalRef.value) terminalRef.value.scrollTop = terminalRef.value.scrollHeight
  })
}

const handleAddDevice = () => {
  const nextIndex = config.value.devices.length + 1
  const newId = 'dev-' + Date.now()
  config.value.devices.push({
    id: newId,
    lineName: `${nextIndex}号吊挂线`,
    brand: 'JACK',
    enabled: true,
    status: 'online',
    lastId: '0',
    pushedCount: 0,
    jack: {
      host: '192.168.1.' + (50 + nextIndex),
      port: 3306,
      database: 'open',
      user: 'root',
      password: '',
      table: 'dg_route_record'
    },
    api: {
      baseUrl: 'http://192.168.1.100:8080',
      dataEndpoint: '/api/Sunrise/GetWorkDetail'
    }
  })
  selectedDeviceId.value = newId
  Message.success(`已新增设备节点 [${nextIndex}号吊挂线]，请填写对应IP和端口`)
}

const handleDeleteDevice = (id: string) => {
  if (config.value.devices.length <= 1) return
  const idx = config.value.devices.findIndex(d => d.id === id)
  if (idx !== -1) {
    const removed = config.value.devices.splice(idx, 1)[0]
    if (selectedDeviceId.value === id) {
      selectedDeviceId.value = config.value.devices[0].id
    }
    Message.info(`已移除设备 [${removed.lineName}]`)
    addLog('WARN', `已移除吊挂设备节点: ${removed.lineName}`)
  }
}

const handleToggleRunning = () => {
  status.value.isRunning = !status.value.isRunning
  if (status.value.isRunning) {
    Message.success('已恢复全线设备并发采集调度')
    addLog('INFO', '多设备并发采集调度引擎已恢复轮询')
  } else {
    Message.warning('已暂停所有设备采集')
    addLog('WARN', '采集调度引擎已暂停')
  }
}

const syncSingleDevice = async (dev: any): Promise<number> => {
  const api = (window as any).electronAPI
  if (!api?.isElectron) {
    addLog('WARN', `⚠ [${dev.lineName}] 检测到当前运行于网页调试环境，请在打包后的桌面客户端窗口中直连采集`)
    return 0
  }
  // 确保品牌锁定为 JACK 直连
  dev.brand = 'JACK'

  // 1. 真实从局域网杰克 IHS-Open 中间库 (dg_route_record) 增量拉取
  const pollRes = await api.pollJackRecords(
    JSON.parse(JSON.stringify(dev.jack)),
    dev.lastId || '0',
    config.value.mesCloud.batchSize || 100
  )
  if (!pollRes.ok) {
    dev.status = 'error'
    addLog('ERROR', `✖ [${dev.lineName}] 读取杰克中间库失败: ${pollRes.error}`)
    return 0
  }

  const records = pollRes.records || []
  if (records.length === 0) {
    dev.status = 'online'
    return 0
  }

  // 2. 主动推送至云端 ybb-open-gateway (无固定IP穿透方案，优先走 Node 端 IPC 保证无跨域与类型安全)
  const baseUrl = (config.value.mesCloud.serverBaseUrl || '').replace(/\/+$/, '')
  const pushUrl = `${baseUrl}/api/open/v1/hanger/push`
  const clientId = (config.value.mesCloud.clientId || '').trim()
  const clientSecret = (config.value.mesCloud.clientSecret || '').trim()

  const safeRecords = records.map((r: any) => ({
    ...r,
    rawData: (r.rawData && typeof r.rawData === 'object' && Object.keys(r.rawData).length > 0)
      ? r.rawData
      : { id: r.sourceRecordId, line: dev.lineName, station: r.stationNo }
  }))

  const pushPayload = {
    hangerBrand: 'JACK',
    lineName: dev.lineName,
    records: safeRecords
  }

  let pushOk = false
  let pushError = ''

  if (api?.pushToCloud) {
    const res = await api.pushToCloud({
      url: pushUrl,
      clientId,
      clientSecret,
      payload: pushPayload
    })
    pushOk = Boolean(res?.ok)
    pushError = res?.error || (res?.data?.msg || res?.data?.message || `HTTP ${res?.status}`)
  } else {
    try {
      const pushResp = await fetch(pushUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Client-Id': clientId,
          'X-Client-Secret': clientSecret
        },
        body: JSON.stringify(pushPayload)
      })
      const pushRes = await pushResp.json().catch(() => null)
      pushOk = pushResp.ok && (pushRes?.code === 200 || pushRes?.code === 0)
      pushError = pushRes?.msg || pushRes?.message || `HTTP ${pushResp.status}`
    } catch (e: any) {
      pushOk = false
      pushError = e.message || String(e)
    }
  }

  if (!pushOk) {
    addLog('ERROR', `✖ [${dev.lineName}] 云端网关(${pushUrl})接收失败: ${pushError}`)
    return 0
  }

  dev.status = 'online'
  dev.pushedCount += records.length
  dev.lastId = String(pollRes.maxId)
  saveConfigToStorage()
  status.value.totalPushed += records.length
  status.value.lastSyncAt = new Date().toLocaleTimeString()

  records.slice(-5).forEach((r: any) => {
    recentRecords.value.unshift({
      lineName: dev.lineName,
      brand: 'JACK',
      sourceRecordId: r.sourceRecordId,
      moCode: r.moNo || '-',
      styleCode: r.styleNo || '-',
      colorName: r.colorName || '-',
      sizeName: r.sizeName || '-',
      workOrderCode: r.orderNo || '-',
      bundleCode: '',
      hangerNo: r.rackCard || '-',
      stationCode: r.stationNo || '-',
      stationName: r.stationNo ? `工位${r.stationNo}` : '-',
      employeeCode: r.empId || '-',
      employeeName: r.empName || '-',
      procedureCode: r.operationCode || '-',
      procedureName: r.operationName || '-',
      quantity: r.qty || 1,
      standardPrice: r.payRate || 0,
      recordTime: r.workTime || new Date().toLocaleString()
    })
  })
  if (recentRecords.value.length > 50) recentRecords.value.length = 50
  try {
    localStorage.setItem('ybb_hanger_collector_records_v1', JSON.stringify(recentRecords.value))
    localStorage.setItem('ybb_hanger_collector_status_v1', JSON.stringify({
      totalPushed: status.value.totalPushed,
      lastSyncAt: status.value.lastSyncAt
    }))
  } catch {}
  addLog('SUCCESS', `✔ [${dev.lineName}] 成功采集并推送 ${records.length} 条记录 (最新ID: ${dev.lastId})`)
  return records.length
}

const handleManualSync = async () => {
  const activeList = config.value.devices.filter(d => d.enabled)
  if (activeList.length === 0) {
    Message.warning('当前没有启用的吊挂设备')
    return
  }
  syncing.value = true
  addLog('INFO', `正在对 ${activeList.length} 台启用设备执行巡检同步...`)
  try {
    let totalNew = 0
    for (const dev of activeList) {
      totalNew += await syncSingleDevice(dev)
    }
    if (recentRecords.value.length > 25) recentRecords.value.length = 25
    Message.success(`同步完成，本次共上报 ${totalNew} 条产量流水`)
  } finally {
    syncing.value = false
  }
}

const handleTestSource = async () => {
  if (!activeDevice.value) return
  const dev = activeDevice.value
  dev.brand = 'JACK'
  const endpoint = `${dev.jack.host}:${dev.jack.port}`
  testingSource.value = true
  addLog('INFO', `正在探测设备 [${dev.lineName}] (JACK @ ${endpoint}) 连通性...`)
  try {
    const api = (window as any).electronAPI
    if (api?.isElectron) {
      const res = await api.testDbConnection(JSON.parse(JSON.stringify(dev.jack)))
      if (res.ok) {
        dev.status = 'online'
        Message.success(`成功连通 [${dev.lineName}]！表共 ${res.totalCount} 条记录，最大ID=${res.maxId}`)
        addLog('SUCCESS', `✔ [${dev.lineName}] MySQL 握手成功 (共 ${res.totalCount} 条，当前最大 ID: ${res.maxId})`)
      } else {
        dev.status = 'error'
        Message.error(`连接失败: ${res.error}`)
        addLog('ERROR', `✖ [${dev.lineName}] 连接失败: ${res.error}`)
      }
    } else {
      Message.warning('当前非桌面客户端环境，请在打包后的程序窗口中运行')
      addLog('WARN', `⚠ [${dev.lineName}] 当前非桌面客户端环境，无法直连局域网 MySQL`)
    }
  } finally {
    testingSource.value = false
  }
}

const handleTestMes = async () => {
  const baseUrl = (config.value.mesCloud.serverBaseUrl || '').replace(/\/+$/, '')
  if (!baseUrl) {
    Message.warning('请先填写云端 MES 服务地址')
    return
  }
  if (!config.value.mesCloud.clientId || !config.value.mesCloud.clientSecret) {
    Message.warning('请先填写 Client ID 与永久授权码 (Client Secret)')
    return
  }
  testingMes.value = true
  const pingUrl = `${baseUrl}/api/open/v1/hanger/ping`
  addLog('INFO', `正在向 ${pingUrl} 验证 OAuth 2.0 永久授权码...`)
  try {
    const api = (window as any).electronAPI
    let isOk = false
    let res: any = null
    let errMsg = ''
    if (api?.pingCloud) {
      const pingResult = await api.pingCloud({
        url: pingUrl,
        clientId: config.value.mesCloud.clientId.trim(),
        clientSecret: config.value.mesCloud.clientSecret.trim()
      })
      isOk = Boolean(pingResult?.ok)
      res = pingResult?.data
      errMsg = pingResult?.error || (res?.msg || res?.message || `HTTP ${pingResult?.status}`)
    } else {
      const resp = await fetch(pingUrl, {
        method: 'GET',
        headers: {
          'X-Client-Id': config.value.mesCloud.clientId.trim(),
          'X-Client-Secret': config.value.mesCloud.clientSecret.trim()
        }
      })
      res = await resp.json().catch(() => null)
      isOk = resp.ok && (res?.code === 200 || res?.code === 0)
      errMsg = res?.message || `HTTP ${resp.status}`
    }

    if (isOk && res && (res.code === 200 || res.code === 0)) {
      config.value.mesCloud.tenantId = res.data?.tenantId || config.value.mesCloud.tenantId
      Message.success(`永久授权校验通过！已绑定企业租户 #${config.value.mesCloud.tenantId}`)
      addLog('SUCCESS', `✔ OAuth 2.0 永久授权验证成功 (TenantId=${config.value.mesCloud.tenantId}, ClientId=${config.value.mesCloud.clientId})`)
    } else {
      Message.error(`授权校验失败: ${errMsg}`)
      addLog('ERROR', `✖ 永久授权验证失败: ${errMsg}`)
    }
  } catch (err: any) {
    Message.warning(`无法直连 ${baseUrl}（请检查网络或确认后端服务已启动）`)
    addLog('WARN', `⚠ 无法连接到云端 MES (${err?.message || 'Network Error'})`)
  } finally {
    testingMes.value = false
  }
}

const saveConfigToStorage = () => {
  try {
    localStorage.setItem(CONFIG_STORAGE_KEY, JSON.stringify(config.value))
  } catch (e) {
    console.error('Failed to save config to localStorage', e)
  }
}

const loadConfigFromStorage = () => {
  try {
    const raw = localStorage.getItem(CONFIG_STORAGE_KEY)
    if (raw) {
      const saved = JSON.parse(raw)
      if (saved && typeof saved === 'object') {
        if (saved.mesCloud) {
          config.value.mesCloud = { ...config.value.mesCloud, ...saved.mesCloud }
        }
        if (Array.isArray(saved.devices) && saved.devices.length > 0) {
          saved.devices.forEach((d: any) => {
            d.brand = 'JACK'
            if (!d.jack) {
              d.jack = { host: '192.168.114.100', port: 3307, database: 'open', user: 'ybb_mes', password: '', table: 'dg_route_record' }
            }
            if (!d.jack.table) d.jack.table = 'dg_route_record'
          })
          config.value.devices = saved.devices
        }
        if (saved.pollIntervalSeconds) {
          config.value.pollIntervalSeconds = saved.pollIntervalSeconds
        }
      }
    }
    const rawRecords = localStorage.getItem('ybb_hanger_collector_records_v1')
    if (rawRecords) {
      const parsed = JSON.parse(rawRecords)
      if (Array.isArray(parsed)) recentRecords.value = parsed
    }
    const rawLogs = localStorage.getItem('ybb_hanger_collector_logs_v1')
    if (rawLogs) {
      const parsed = JSON.parse(rawLogs)
      if (Array.isArray(parsed)) logs.value = parsed
    }
    const rawStatus = localStorage.getItem('ybb_hanger_collector_status_v1')
    if (rawStatus) {
      const parsed = JSON.parse(rawStatus)
      if (parsed && typeof parsed === 'object') {
        if (typeof parsed.totalPushed === 'number') status.value.totalPushed = parsed.totalPushed
        if (parsed.lastSyncAt) status.value.lastSyncAt = parsed.lastSyncAt
      }
    }
  } catch (e) {
    console.error('Failed to load config from localStorage', e)
  }
}

const handleSaveConfig = () => {
  saving.value = true
  saveConfigToStorage()
  setTimeout(() => {
    saving.value = false
    Message.success('多设备节点配置已保存到本地存储，并热重载并发调度！')
    addLog('SUCCESS', `✔ 配置已持久化：当前共纳管 ${config.value.devices.length} 台设备，其中 ${enabledDeviceCount.value} 台启用`)
  }, 300)
}

let pollTimer: any = null
const startAutoPoll = () => {
  if (pollTimer) clearInterval(pollTimer)
  pollTimer = setInterval(async () => {
    if (!status.value.isRunning || syncing.value) return
    const activeList = config.value.devices.filter(d => d.enabled)
    for (const dev of activeList) {
      await syncSingleDevice(dev)
    }
  }, (config.value.pollIntervalSeconds || 5) * 1000)
}

const handleToggleAutoLaunch = async (val: string | number | boolean) => {
  const enabled = Boolean(val)
  const api = (window as any).electronAPI
  if (!api?.setAutoLaunch) return
  const res = await api.setAutoLaunch(enabled)
  if (res?.ok) {
    autoLaunch.value = enabled
    Message.success(enabled ? '已开启开机自启动' : '已关闭开机自启动')
    addLog('INFO', `${enabled ? '✔ 已绑定' : '○ 已取消'} Windows 开机自启动 (${res.path || ''})`)
  } else {
    autoLaunch.value = !enabled
    Message.error(`设置开机自启动失败: ${res?.error || '未知错误'}`)
  }
}

onMounted(async () => {
  loadConfigFromStorage()
  const api = (window as any).electronAPI
  if (api?.getAutoLaunch) {
    const res = await api.getAutoLaunch()
    if (res?.ok) {
      autoLaunch.value = res.enabled
    }
  }
  addLog('INFO', `衣帮帮 MES 吊挂边缘数采客户端已就绪（当前启用 ${enabledDeviceCount.value} 台并发采集）`)
  startAutoPoll()
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.gpt-app {
  display: flex;
  height: 100vh;
  width: 100vw;
  background-color: #eceef2;
  color: #111827;
  overflow: hidden;
}

/* 1. 左侧沉浸式极简侧边栏 (Antigravity 浅石板灰基调) */
.gpt-sidebar {
  width: 240px;
  background-color: #f0f1f3;
  border-right: 1px solid #d4d8df;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  user-select: none;
}

.sidebar-header {
  padding: 14px 16px 12px 16px;
  border-bottom: 1px solid #dfe2e7;
  -webkit-app-region: drag;
}
.brand-box {
  display: flex;
  align-items: center;
  gap: 10px;
}
.brand-logo {
  height: 28px;
  width: auto;
  object-fit: contain;
  border-radius: 6px;
}
.brand-info {
  display: flex;
  flex-direction: column;
}
.brand-name {
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.2px;
}
.brand-desc {
  font-size: 11px;
  font-weight: 500;
  color: #64748b;
  margin-top: 1px;
}

/* 状态胶囊 */
.sidebar-status-banner {
  margin: 12px 12px 10px 12px;
  background: #f8fafc;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 7px 10px;
  display: flex;
  align-items: center;
  gap: 8px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.02);
}
.pulse-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #059669;
}
.pulse-active {
  box-shadow: 0 0 0 0 rgba(5, 150, 105, 0.7);
  animation: pulse-ring 2s infinite;
}
@keyframes pulse-ring {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(5, 150, 105, 0.6); }
  70% { transform: scale(1); box-shadow: 0 0 0 5px rgba(5, 150, 105, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(5, 150, 105, 0); }
}
.status-text {
  font-size: 12px;
  font-weight: 600;
  color: #0f172a;
  flex: 1;
}
.status-toggle-btn {
  font-size: 11px;
  font-weight: 600;
  border: 1px solid #cbd5e1;
  background: #ffffff;
  color: #1e293b;
  padding: 2px 8px;
  border-radius: 5px;
  cursor: pointer;
  transition: all 0.15s;
}
.status-toggle-btn:hover {
  background: #f1f5f9;
  border-color: #94a3b8;
}

/* 侧边导航栏 */
.sidebar-nav {
  flex: 1;
  padding: 6px 10px;
  overflow-y: auto;
}
.nav-section-title {
  font-size: 11px;
  font-weight: 700;
  color: #64748b;
  padding: 10px 10px 4px 10px;
  letter-spacing: 0.5px;
  text-transform: uppercase;
}
.nav-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 7px;
  border: none;
  background: transparent;
  color: #334155;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  margin-bottom: 3px;
  transition: all 0.15s ease;
  text-align: left;
}
.nav-item:hover {
  background: #e5e7ec;
  color: #09090b;
}
.nav-item.active {
  background: #e1e4ea;
  color: #09090b;
  font-weight: 700;
  box-shadow: inset 3px 0 0 #09090b;
}
.nav-icon {
  display: flex;
  align-items: center;
  color: #374151;
}
.nav-item.active .nav-icon {
  color: #09090b;
}
.nav-label {
  flex: 1;
}
.nav-badge {
  font-size: 11px;
  background: #d4d8df;
  color: #111827;
  padding: 1px 7px;
  border-radius: 999px;
  font-weight: 700;
}

/* 侧边栏底部 */
.sidebar-footer {
  padding: 14px 12px;
  border-top: 1px solid #d4d8df;
  background: #e9ebef;
}
.footer-meta {
  margin-bottom: 12px;
}
.meta-row {
  display: flex;
  justify-content: space-between;
  font-size: 11.5px;
  color: #475569;
  margin-bottom: 5px;
}
.meta-label {
  font-weight: 500;
}
.meta-val {
  font-weight: 700;
  color: #0f172a;
  font-family: Consolas, monospace;
}
.quick-sync-btn {
  width: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 8px 12px;
  border-radius: 6px;
  border: 1px solid #cbd5e1;
  background: #ffffff;
  color: #0f172a;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
  transition: all 0.15s;
}
.quick-sync-btn:hover:not(:disabled) {
  background: #f1f5f9;
  border-color: #94a3b8;
}
.quick-sync-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.rotating {
  animation: spin 1s linear infinite;
}
@keyframes spin {
  100% { transform: rotate(360deg); }
}

/* 2. 右侧主工作区 */
.gpt-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #f5f6f8;
  min-width: 0;
  overflow: hidden;
}

.main-header {
  height: 54px;
  border-bottom: 1px solid #d4d8df;
  background: #f0f1f3;
  padding: 0 155px 0 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  -webkit-app-region: drag;
}
.header-right {
  -webkit-app-region: no-drag;
}
.view-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}
.view-subtitle {
  font-size: 12px;
  font-weight: 500;
  color: #475569;
  margin-left: 10px;
}

.action-btn-primary {
  padding: 6px 14px;
  background: #0f172a;
  color: #ffffff;
  border: 1px solid #0f172a;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.action-btn-primary:hover:not(:disabled) {
  background: #000000;
}
.action-btn-secondary {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  background: #ffffff;
  color: #1e293b;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.action-btn-secondary:hover {
  background: #f1f5f9;
  border-color: #94a3b8;
}

.main-scrollable {
  flex: 1;
  overflow-y: auto;
  padding: 22px 28px;
}

/* KPI 指标卡片 (灰阶高对比风格) */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.kpi-card {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 16px 18px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  display: flex;
  flex-direction: column;
}
.kpi-label {
  font-size: 12px;
  color: #334155;
  font-weight: 600;
}
.kpi-value-row {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin: 8px 0 6px 0;
}
.kpi-num {
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.5px;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto;
}
.kpi-unit {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
}
.text-warn {
  color: #d97706;
}
.kpi-desc {
  font-size: 11.5px;
  font-weight: 500;
  color: #64748b;
}

/* 内容面板容器 */
.content-panel {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  overflow: hidden;
}
.max-w-form {
  max-width: 640px;
}
.panel-header {
  padding: 14px 20px;
  border-bottom: 1px solid #e2e8f0;
  background: #fafafa;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel-title-group {
  display: flex;
  align-items: center;
  gap: 8px;
}
.panel-title {
  font-size: 13.5px;
  font-weight: 700;
  color: #0f172a;
}
.live-pill {
  font-size: 10px;
  font-weight: 700;
  background: #fee2e2;
  color: #dc2626;
  padding: 2px 8px;
  border-radius: 999px;
  letter-spacing: 0.5px;
}
.panel-hint {
  font-size: 11.5px;
  font-weight: 500;
  color: #475569;
}
.panel-body {
  padding: 20px;
}

/* 干净的现代表格 (清晰黑字与细腻分割线) */
.table-wrap {
  overflow-x: auto;
  background: #ffffff;
}
.clean-table {
  width: 100%;
  table-layout: fixed;
  border-collapse: collapse;
  font-size: 12.5px;
}
.clean-table th {
  background: #f8fafc;
  color: #1e293b;
  font-weight: 700;
  padding: 10px 14px;
  text-align: left;
  border-bottom: 1px solid #cbd5e1;
  font-size: 12px;
  white-space: nowrap;
}
.clean-table td {
  padding: 10px 14px;
  border-bottom: 1px solid #e2e8f0;
  color: #1e293b;
  vertical-align: middle;
}
.clean-table tr:hover td {
  background: #f8fafc;
}
.line-device-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.line-name-text {
  font-size: 12.5px;
  font-weight: 600;
  color: #0f172a;
  white-space: nowrap;
}
.brand-sub-badge {
  display: inline-block;
  width: fit-content;
  font-size: 10px;
  font-weight: 700;
  color: #166534;
  background: #dcfce7;
  border: 1px solid #bbf7d0;
  padding: 0 5px;
  border-radius: 3px;
  font-family: Consolas, monospace;
}
.procedure-cell {
  font-weight: 500;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.empty-table-cell {
  text-align: center;
  padding: 36px 0 !important;
  color: #94a3b8;
  font-size: 13px;
}
.table-pagination-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #ffffff;
  border-top: 1px solid #e2e8f0;
}
.table-stat-text {
  font-size: 12.5px;
  color: #64748b;
}
.mono-text {
  font-family: Consolas, monospace;
  font-size: 11.5px;
  font-weight: 500;
  color: #334155;
}
.semi-bold { font-weight: 600; color: #0f172a; }
.pill-badge {
  background: #e2e8f0;
  color: #0f172a;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}
.style-col {
  display: flex;
  flex-direction: column;
}
.style-title {
  font-weight: 600;
  color: #0f172a;
  white-space: nowrap;
}
.style-detail {
  font-size: 11px;
  color: #475569;
  margin-top: 1px;
  white-space: nowrap;
}
.price-text {
  font-family: Consolas, monospace;
  font-weight: 700;
  color: #0f172a;
  white-space: nowrap;
}

/* 现代化表单设计 */
.form-row {
  min-width: 0;
  margin-bottom: 16px;
}
.form-grid-2 {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
}
.field-label {
  display: block;
  font-size: 12.5px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 6px;
  white-space: nowrap;
}
.field-label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.input-with-action {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
}
.input-with-action .clean-input {
  padding-right: 76px;
}
.btn-input-action {
  position: absolute;
  right: 6px;
  top: 50%;
  transform: translateY(-50%);
  height: 26px;
  padding: 0 8px;
  font-size: 11.5px;
  font-weight: 600;
  color: #475569;
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.15s;
  white-space: nowrap;
}
.btn-input-action:hover {
  background: #e2e8f0;
  color: #0f172a;
  border-color: #94a3b8;
}
.btn-input-action:active {
  background: #cbd5e1;
}
.btn-add-device-mini {
  padding: 3px 8px;
  font-size: 11px;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.15s;
}
.btn-add-device-mini:hover {
  background: #dbeafe;
  border-color: #93c5fd;
}
.clean-input {
  width: 100%;
  padding: 8px 12px;
  border-radius: 6px;
  border: 1px solid #cbd5e1;
  font-size: 13px;
  color: #0f172a;
  outline: none;
  transition: all 0.15s;
  background: #ffffff;
}
.clean-input:focus {
  border-color: #0f172a;
  box-shadow: 0 0 0 1px #0f172a;
}
.brand-fixed-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #f8fafc;
  border: 1px solid #cbd5e1;
  padding: 8px 12px;
  border-radius: 6px;
}
.brand-badge-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 2px rgba(16, 185, 129, 0.2);
}
.brand-badge-title {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
  flex: 1;
}
.brand-badge-tag {
  font-size: 11px;
  font-weight: 600;
  color: #059669;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  padding: 1px 6px;
  border-radius: 4px;
}
.info-callout {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  padding: 12px 14px;
  border-radius: 8px;
  font-size: 12.5px;
  color: #334155;
  margin-bottom: 16px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
}
.primary-btn {
  padding: 8px 18px;
  background: #0f172a;
  color: #ffffff;
  border: none;
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s;
}
.primary-btn:hover { background: #000000; }
.secondary-btn {
  padding: 8px 14px;
  background: #ffffff;
  color: #1e293b;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}
.secondary-btn:hover { background: #f1f5f9; border-color: #94a3b8; }

/* 终端日志面板 (仿 macOS / GitHub 精工深色终端窗口) */
.terminal-container {
  background: #0d1117;
  border-radius: 8px;
  border: 1px solid #30363d;
  overflow: hidden;
  box-shadow: 0 6px 16px rgba(0,0,0,0.14);
  height: calc(100vh - 145px);
  display: flex;
  flex-direction: column;
}
.terminal-header {
  height: 38px;
  background: #161b22;
  border-bottom: 1px solid #30363d;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  flex-shrink: 0;
}
.terminal-dots {
  display: flex;
  gap: 6px;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.dot-red { background: #ff5f56; }
.dot-yellow { background: #ffbd2e; }
.dot-green { background: #27c93f; }

.terminal-title {
  font-family: Consolas, monospace;
  font-size: 11.5px;
  color: #8b949e;
  font-weight: 500;
}
.terminal-status-info {
  display: flex;
  align-items: center;
}
.terminal-count {
  font-size: 11px;
  color: #8b949e;
  font-family: Consolas, monospace;
}

.terminal-body {
  flex: 1;
  padding: 16px 20px;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12.5px;
  overflow-y: auto;
  line-height: 1.75;
}
.terminal-line {
  display: flex;
  gap: 12px;
}
.t-time { color: #8b949e; flex-shrink: 0; font-weight: 500; }
.t-badge { font-weight: 700; width: 66px; flex-shrink: 0; }
.t-info .t-badge { color: #58a6ff; }
.t-success .t-badge { color: #3fb950; }
.t-warn .t-badge { color: #d29922; }
.t-error .t-badge { color: #f85149; }
.t-text { color: #e6edf3; }

.empty-state {
  text-align: center;
  padding: 40px 0;
}
.empty-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin: 12px 0 4px 0;
}
.empty-desc {
  font-size: 12px;
  color: #475569;
}

/* 多设备节点并发配置布局 */
.multi-device-layout {
  display: grid;
  grid-template-columns: 310px 1fr;
  gap: 18px;
  align-items: start;
}
.device-list-panel {
  display: flex;
  flex-direction: column;
}
.device-list-body {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: calc(100vh - 200px);
  overflow-y: auto;
}
.device-item {
  border: 1px solid #e2e8f0;
  border-radius: 7px;
  padding: 11px 12px;
  background: #ffffff;
  cursor: pointer;
  transition: all 0.15s ease;
}
.device-item:hover {
  border-color: #94a3b8;
  background: #f8fafc;
}
.device-item.active {
  border-color: #0f172a;
  background: #f8fafc;
  box-shadow: 0 0 0 1px #0f172a;
}
.device-item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 5px;
}
.device-name-group {
  display: flex;
  align-items: center;
  gap: 7px;
}
.dev-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
.dot-on { background: #059669; }
.dot-off { background: #94a3b8; }
.dev-name {
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
}
.dev-brand-tag {
  font-size: 10px;
  font-weight: 700;
  background: #e2e8f0;
  color: #1e293b;
  padding: 1px 6px;
  border-radius: 4px;
}
.device-item-meta {
  margin-bottom: 6px;
}
.dev-endpoint {
  font-family: Consolas, monospace;
  font-size: 11px;
  color: #475569;
  word-break: break-all;
}
.device-item-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 6px;
  border-top: 1px dashed #e2e8f0;
}
.dev-stat {
  font-size: 11px;
  color: #64748b;
  font-weight: 500;
}
.switch-mini {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 600;
  color: #334155;
  cursor: pointer;
}
.switch-mini input {
  accent-color: #0f172a;
  cursor: pointer;
}
.delete-dev-btn {
  font-size: 11.5px;
  font-weight: 600;
  color: #dc2626;
  background: #fef2f2;
  border: 1px solid #fecaca;
  padding: 4px 10px;
  border-radius: 5px;
  cursor: pointer;
}
.delete-dev-btn:hover {
  background: #fee2e2;
}
.enable-toggle-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #f8fafc;
  font-size: 12.5px;
  font-weight: 600;
  color: #0f172a;
  cursor: pointer;
}
.enable-toggle-box:hover {
  background: #f1f5f9;
}
</style>
