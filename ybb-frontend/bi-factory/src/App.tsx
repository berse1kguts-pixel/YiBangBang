import { useEffect, useMemo, useState } from 'react';
import {
  Database,
  FileSpreadsheet,
  LayoutDashboard,
  Maximize2,
  Menu,
  Minimize2,
  Moon,
  Sun,
  X,
} from 'lucide-react';
import { loadFactoryData } from './data/liveData';
import type {
  DashboardView,
  DefectCategory,
  PieceworkWorker,
  ProductionReportInput,
  ReportTabId,
  StyleWorkOrder,
  TeamPerformance,
  TrendPoint,
  WorkshopId,
} from './types/factory';
import { applyProductionReport } from './utils/factoryMetrics';
import {
  computeCategoryBreakdown,
  computeParetoDefects,
  computeProcessFunnel,
  computeScopedBiSummary,
} from './utils/biAnalytics';
import { BiKpiStrip } from './components/BiKpiStrip';
import { BiTrendComboChart } from './components/BiTrendComboChart';
import { BiCategoryCard, BiProcessFunnelCard } from './components/BiCategoryAndFunnel';
import { BiParetoCard, BiRollingOrdersCard } from './components/BiWorkshopAndPareto';
import { ReportCenterView } from './components/ReportCenterView';
import { OrderDetailDrawer } from './components/OrderDetailDrawer';
import { ProductionReportModal } from './components/ProductionReportModal';
import { KingdeeBiView } from './components/KingdeeBiView';
import { useFactoryName } from './config/brand';

const AVATAR_URL = new URL('./assets/images/avatar_analyst_user_1796192345305.jpg', import.meta.url).href;

const NAV_ITEMS: Array<{
  id: DashboardView;
  label: string;
  desc: string;
  icon: typeof LayoutDashboard;
}> = [
  { id: 'bi', label: '生产运营 BI', desc: '全厂产线 / 工序 / 品控总览', icon: LayoutDashboard },
  { id: 'kingdee', label: '金蝶业财 BI', desc: '产销 / 任务 / 库存 / 应收', icon: Database },
  { id: 'reports', label: '生产经营报表', desc: '工单排产 / 核薪 / 品控明细', icon: FileSpreadsheet },
];

const ORDERS_STORAGE_KEY = 'zhizao_orders_state_v1';

function loadStoredProduction(): StyleWorkOrder[] {
  try {
    const raw = window.localStorage.getItem(ORDERS_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed?.orders)) {
        return parsed.orders;
      }
    }
  } catch {
    // 本地缓存读取失败时返回空，随后由真实接口填充
  }
  return [];
}

function formatClock(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

interface AppProps {
  /** 固定视图：锁定只渲染一个页面（独立菜单入口用），隐藏应用内导航 */
  fixedView?: DashboardView;
}

export default function App({ fixedView }: AppProps = {}) {
  const [activeView, setActiveView] = useState<DashboardView>(fixedView ?? 'bi');
  const [reportTab, setReportTab] = useState<ReportTabId>('orders');
  const [darkMode, setDarkMode] = useState(true);
  const [bigScreenMode, setBigScreenMode] = useState(false);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [avatarError, setAvatarError] = useState(false);
  const [nowStr, setNowStr] = useState(() => formatClock(new Date()));

  const [orders, setOrders] = useState<StyleWorkOrder[]>(loadStoredProduction);

  const [liveTeams, setLiveTeams] = useState<TeamPerformance[]>([]);
  const [liveWorkers, setLiveWorkers] = useState<PieceworkWorker[]>([]);
  const [liveDefects, setLiveDefects] = useState<DefectCategory[]>([]);
  const [liveTrend, setLiveTrend] = useState<Record<'today' | '7d' | '30d', Record<WorkshopId, TrendPoint[]>> | null>(null);

  const [selectedOrderId, setSelectedOrderId] = useState<string | null>(null);
  const [reportModalOpen, setReportModalOpen] = useState(false);
  const [reportModalOrderId, setReportModalOrderId] = useState<string | undefined>(undefined);

  const factoryName = useFactoryName();

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const bundle = await loadFactoryData();
        if (cancelled) return;
        setOrders(bundle.orders);
        setLiveTeams(bundle.teams);
        setLiveWorkers(bundle.workers);
        setLiveDefects(bundle.defects);
        setLiveTrend(bundle.trend);
      } catch {
        // 接口异常时保持空数据，不再回退演示种子
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    const root = document.documentElement;
    if (darkMode) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [darkMode]);

  useEffect(() => {
    const timer = window.setInterval(() => {
      setNowStr(formatClock(new Date()));
    }, 1000);
    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    try {
      window.localStorage.setItem(ORDERS_STORAGE_KEY, JSON.stringify({ orders }));
    } catch {
      // Ignore quota errors
    }
  }, [orders]);

  const toggleBigScreen = () => {
    setBigScreenMode((prev) => {
      const next = !prev;
      if (next) {
        if (!fixedView && activeView !== 'kingdee') {
          setActiveView('bi');
        }
        document.documentElement.requestFullscreen?.().catch(() => {});
      } else if (document.fullscreenElement) {
        document.exitFullscreen?.().catch(() => {});
      }
      return next;
    });
  };

  // Unified overall-factory metrics (no workshop split, no period filter)
  const summary = useMemo(
    () =>
      computeScopedBiSummary(
        orders,
        liveTeams,
        liveWorkers,
        '30d',
        'all',
        null,
      ),
    [orders, liveTeams, liveWorkers],
  );

  const trendData = useMemo(() => liveTrend?.['30d']?.all ?? [], [liveTrend]);

  const categoryBreakdown = useMemo(
    () => computeCategoryBreakdown(orders, '30d', 'all'),
    [orders],
  );

  const processFunnel = useMemo(() => computeProcessFunnel(summary), [summary]);

  const paretoDefects = useMemo(
    () => computeParetoDefects(liveDefects, '30d', 'all'),
    [liveDefects],
  );

  const selectedOrder = useMemo(
    () => orders.find((o) => o.id === selectedOrderId) ?? null,
    [orders, selectedOrderId],
  );

  const handleReportSubmit = (input: ProductionReportInput) => {
    setOrders((prev) => applyProductionReport(prev, input));
  };

  const openReportModal = (orderId?: string) => {
    setReportModalOrderId(orderId ?? orders[0]?.id);
    setReportModalOpen(true);
  };

  const activeNavMeta = NAV_ITEMS.find((n) => n.id === activeView) ?? NAV_ITEMS[0];

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 dark:bg-[#0B0F17] dark:text-slate-100">
      <div className="flex min-h-screen">
        {/* Desktop Sidebar (hidden in Big-Screen Kiosk Mode) */}
        {!bigScreenMode && !fixedView && (
          <aside className="hidden w-64 shrink-0 flex-col justify-between border-r border-slate-200 bg-white dark:border-slate-800 dark:bg-[#0E1420] lg:flex no-print">
            <div>
              <div className="flex h-16 items-center gap-2.5 border-b border-slate-200 px-6 dark:border-slate-800">
                <svg
                  viewBox="0 0 24 24"
                  className="h-6 w-6 shrink-0 text-blue-600 dark:text-blue-500"
                  aria-hidden="true"
                >
                  <rect x="3" y="3" width="8" height="8" rx="1.5" fill="currentColor" />
                  <rect
                    x="13"
                    y="3"
                    width="8"
                    height="8"
                    rx="1.5"
                    fill="currentColor"
                    fillOpacity="0.45"
                  />
                  <rect
                    x="3"
                    y="13"
                    width="8"
                    height="8"
                    rx="1.5"
                    fill="currentColor"
                    fillOpacity="0.45"
                  />
                  <rect
                    x="13"
                    y="13"
                    width="8"
                    height="8"
                    rx="1.5"
                    fill="currentColor"
                    fillOpacity="0.8"
                  />
                </svg>
                <span className="text-base font-bold tracking-tight text-slate-900 dark:text-slate-50 whitespace-nowrap shrink-0">
                  {factoryName}
                </span>
              </div>

              <nav aria-label="主工作台导航" className="space-y-1 p-3">
                {NAV_ITEMS.map((item) => {
                  const Icon = item.icon;
                  const active = activeView === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setActiveView(item.id)}
                      aria-current={active ? 'page' : undefined}
                      className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left transition-colors ${
                        active
                          ? 'bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400'
                          : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800/60 dark:hover:text-slate-100'
                      }`}
                    >
                      <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                      <div className="min-w-0">
                        <div className="text-xs font-semibold whitespace-nowrap">{item.label}</div>
                        <div className="truncate text-[11px] opacity-75">{item.desc}</div>
                      </div>
                    </button>
                  );
                })}
              </nav>
            </div>

            <div className="border-t border-slate-200 p-4 dark:border-slate-800">
              <div className="flex items-center gap-3">
                {avatarError ? (
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-blue-600 text-xs font-semibold text-white">
                    张
                  </div>
                ) : (
                  <img
                    src={AVATAR_URL}
                    alt="张明远头像"
                    referrerPolicy="no-referrer"
                    onError={() => setAvatarError(true)}
                    className="h-9 w-9 shrink-0 rounded-full object-cover ring-1 ring-slate-200 dark:ring-slate-700"
                  />
                )}
                <div className="min-w-0">
                  <div className="truncate text-xs font-semibold text-slate-900 dark:text-slate-100">
                    张明远
                  </div>
                  <div className="truncate text-[11px] text-slate-500 dark:text-slate-400">
                    生产运营总监
                  </div>
                </div>
              </div>
            </div>
          </aside>
        )}

        {/* Mobile Slide-Over Navigation */}
        {mobileNavOpen && !bigScreenMode && !fixedView && (
          <div
            className="fixed inset-0 z-50 flex lg:hidden"
            role="dialog"
            aria-modal="true"
            aria-label="移动端导航菜单"
          >
            <div
              className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs"
              onClick={() => setMobileNavOpen(false)}
            />
            <aside className="relative z-10 flex w-64 flex-col justify-between bg-white dark:bg-[#0E1420]">
              <div>
                <div className="flex h-16 items-center justify-between border-b border-slate-200 px-5 dark:border-slate-800">
                  <span className="text-base font-bold text-slate-900 dark:text-slate-50">
                    {factoryName}
                  </span>
                  <button
                    type="button"
                    onClick={() => setMobileNavOpen(false)}
                    aria-label="关闭导航菜单"
                    className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
                  >
                    <X className="h-4 w-4" aria-hidden="true" />
                  </button>
                </div>
                <nav className="space-y-1 p-3">
                  {NAV_ITEMS.map((item) => {
                    const Icon = item.icon;
                    const active = activeView === item.id;
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => {
                          setActiveView(item.id);
                          setMobileNavOpen(false);
                        }}
                        className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-xs font-semibold ${
                          active
                            ? 'bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400'
                            : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800'
                        }`}
                      >
                        <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                        <span>{item.label}</span>
                      </button>
                    );
                  })}
                </nav>
              </div>
            </aside>
          </div>
        )}

        {/* Main Content Viewport */}
        <div className="flex min-w-0 flex-1 flex-col">
          {/* Top Header Bar */}
          <header className="flex h-16 items-center justify-between gap-4 border-b border-slate-200 bg-white px-4 dark:border-slate-800 dark:bg-[#0E1420] sm:px-6 2xl:px-8 no-print">
            <div className="flex min-w-0 items-center gap-3">
              {!bigScreenMode && !fixedView && (
                <button
                  type="button"
                  onClick={() => setMobileNavOpen(true)}
                  aria-label="打开导航菜单"
                  className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800 lg:hidden"
                >
                  <Menu className="h-4 w-4" aria-hidden="true" />
                </button>
              )}
              <nav aria-label="面包屑导航" className="flex items-center gap-2 text-xs whitespace-nowrap">
                <span className="text-slate-400 dark:text-slate-500">{factoryName}</span>
                <span className="text-slate-300 dark:text-slate-700" aria-hidden="true">
                  /
                </span>
                <h1 className="font-semibold text-slate-900 dark:text-slate-100">
                  {bigScreenMode
                    ? activeView === 'kingdee'
                      ? '金蝶产销财一体实时大屏'
                      : '全厂生产运营实时大屏'
                    : activeView === 'bi'
                      ? '生产运营 BI'
                      : activeNavMeta.label}
                </h1>
              </nav>
            </div>

            <div className="flex items-center gap-2.5 shrink-0">
              <span className="hidden xl:inline font-mono-tabular text-xs text-slate-500 dark:text-slate-400 mr-1">
                {nowStr}
              </span>

              <button
                type="button"
                onClick={toggleBigScreen}
                aria-pressed={bigScreenMode}
                className={`hidden md:inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                  bigScreenMode
                    ? 'border-blue-500 bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400'
                    : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800'
                }`}
              >
                {bigScreenMode ? (
                  <Minimize2 className="h-3.5 w-3.5" aria-hidden="true" />
                ) : (
                  <Maximize2 className="h-3.5 w-3.5" aria-hidden="true" />
                )}
                <span>{bigScreenMode ? '退出大屏' : '大屏模式'}</span>
              </button>

              <button
                type="button"
                onClick={() => setDarkMode((prev) => !prev)}
                aria-label={darkMode ? '切换日间模式' : '切换夜间模式'}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 whitespace-nowrap shrink-0"
              >
                {darkMode ? (
                  <Sun className="h-3.5 w-3.5 text-amber-400" aria-hidden="true" />
                ) : (
                  <Moon className="h-3.5 w-3.5 text-slate-600" aria-hidden="true" />
                )}
                <span className="hidden sm:inline">{darkMode ? '日间报表' : '夜间看板'}</span>
              </button>
            </div>
          </header>

          {/* Compact View Strip for <1024px preview widths where sidebar is collapsed */}
          {!bigScreenMode && !fixedView && (
            <nav
              aria-label="视图快速切换"
              className="flex items-center gap-1 overflow-x-auto border-b border-slate-200 bg-white px-4 py-2 dark:border-slate-800 dark:bg-[#0E1420] lg:hidden no-print"
            >
              {NAV_ITEMS.map((item) => {
                const active = activeView === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setActiveView(item.id)}
                    aria-current={active ? 'page' : undefined}
                    className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                      active
                        ? 'bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400'
                        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </nav>
          )}

          {/* Main Workspace Canvas (fluid up to 2400px for 1920px / 2K / 4K monitors) */}
          <main className="flex-1 p-4 sm:p-6 2xl:px-8 2xl:py-6">
            <div className="mx-auto w-full max-w-[2400px] space-y-5">
              {activeView === 'bi' && (
                <>
                  <BiKpiStrip summary={summary} />

                  {/* Adaptive 12-col Grid: 1-col mobile, 2-col at 1440px workspace, full 1-screen command grid at 1920px+ or Big-Screen Mode */}
                  <div className="grid grid-cols-1 gap-4 lg:grid-cols-12 items-stretch">
                    <div
                      className={
                        bigScreenMode
                          ? 'lg:col-span-7'
                          : 'lg:col-span-12 2xl:col-span-7'
                      }
                    >
                      <BiTrendComboChart data={trendData} />
                    </div>

                    <BiCategoryCard
                      categories={categoryBreakdown}
                      className={
                        bigScreenMode
                          ? 'lg:col-span-5'
                          : 'lg:col-span-6 2xl:col-span-5'
                      }
                    />

                    <BiProcessFunnelCard
                      funnel={processFunnel}
                      className={
                        bigScreenMode
                          ? 'lg:col-span-3'
                          : 'lg:col-span-6 2xl:col-span-3'
                      }
                    />

                    <BiRollingOrdersCard
                      orders={orders}
                      className={
                        bigScreenMode
                          ? 'lg:col-span-5'
                          : 'lg:col-span-7 2xl:col-span-5'
                      }
                    />

                    <BiParetoCard
                      paretoDefects={paretoDefects}
                      className={
                        bigScreenMode
                          ? 'lg:col-span-4'
                          : 'lg:col-span-5 2xl:col-span-4'
                      }
                    />
                  </div>
                </>
              )}

              {activeView === 'kingdee' && <KingdeeBiView />}

              {activeView === 'reports' && (
                <ReportCenterView
                  orders={orders}
                  workers={liveWorkers}
                  teams={liveTeams}
                  defects={liveDefects}
                  period="30d"
                  workshopId="all"
                  activeTab={reportTab}
                  onChangeTab={setReportTab}
                  onSelectOrder={(o) => setSelectedOrderId(o.id)}
                />
              )}
            </div>
          </main>
        </div>
      </div>

      {/* Drawers & Modals */}
      <OrderDetailDrawer
        order={selectedOrder}
        onClose={() => setSelectedOrderId(null)}
        onOpenReportModal={openReportModal}
      />

      <ProductionReportModal
        isOpen={reportModalOpen}
        orders={orders}
        initialOrderId={reportModalOrderId}
        onClose={() => setReportModalOpen(false)}
        onSubmit={handleReportSubmit}
      />
    </div>
  );
}
