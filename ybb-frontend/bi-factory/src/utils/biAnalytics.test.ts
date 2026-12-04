import test from 'node:test';
import assert from 'node:assert/strict';
import {
  INITIAL_DEFECTS,
  INITIAL_TEAMS,
  INITIAL_WORKERS,
  INITIAL_WORK_ORDERS,
} from '../data/factoryFixtures';
import {
  buildOrderReport,
  buildPayrollReport,
  computeCategoryBreakdown,
  computeParetoDefects,
  computeProcessFunnel,
  computeScopedBiSummary,
  computeWorkshopMatrix,
  formatReportCsv,
} from './biAnalytics';

test('computeCategoryBreakdown sums to ~100% share and tracks order counts', () => {
  const breakdown = computeCategoryBreakdown(INITIAL_WORK_ORDERS, '30d', 'all');
  assert.ok(breakdown.length >= 4);
  const totalShare = breakdown.reduce((sum, item) => sum + item.sharePct, 0);
  assert.ok(Math.abs(totalShare - 100) < 0.6);
  const totalOrders = breakdown.reduce((sum, item) => sum + item.orderCount, 0);
  assert.equal(totalOrders, INITIAL_WORK_ORDERS.length);
});

test('computeScopedBiSummary narrows order totals when category cross-filter is active', () => {
  const full = computeScopedBiSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '30d',
    'all',
    null,
  );
  const coatOnly = computeScopedBiSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '30d',
    'all',
    '大衣外套',
  );

  assert.equal(coatOnly.activeOrderCount, 2);
  assert.ok(coatOnly.sewTotal < full.sewTotal);
  assert.ok(coatOnly.cutTotal < full.cutTotal);
});

test('computeWorkshopMatrix returns all 3 workshops with valid FPY and WIP', () => {
  const matrix = computeWorkshopMatrix(INITIAL_WORK_ORDERS, INITIAL_TEAMS, '30d', null);
  assert.equal(matrix.length, 3);
  for (const row of matrix) {
    assert.ok(row.activeOrders > 0);
    assert.ok(row.firstPassYieldRate > 80 && row.firstPassYieldRate <= 100);
    assert.ok(row.wipTotal >= 0);
  }
});

test('computeProcessFunnel builds 5 monotonic or valid conversion stages', () => {
  const summary = computeScopedBiSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '30d',
    'all',
    null,
  );
  const funnel = computeProcessFunnel(summary);
  assert.equal(funnel.length, 5);
  assert.equal(funnel[0].conversionPct, 100);
  assert.ok(funnel[4].quantity <= funnel[2].quantity);
});

test('computeParetoDefects accumulates cumulativePct to 100%', () => {
  const pareto = computeParetoDefects(INITIAL_DEFECTS, '30d', 'all');
  assert.equal(pareto.length, INITIAL_DEFECTS.length);
  assert.equal(pareto[pareto.length - 1].cumulativePct, 100);
  for (let i = 1; i < pareto.length; i++) {
    assert.ok(pareto[i].cumulativePct >= pareto[i - 1].cumulativePct);
  }
});

test('buildOrderReport filters by search query and risk status and computes totals', () => {
  const allResult = buildOrderReport(INITIAL_WORK_ORDERS, {
    workshopId: 'all',
    searchQuery: '',
    riskFilter: 'all',
    sortField: 'daysLeft',
    sortDir: 'asc',
  });
  assert.equal(allResult.rows.length, INITIAL_WORK_ORDERS.length);
  assert.ok(allResult.totals.targetQty > 0);

  const urgentResult = buildOrderReport(INITIAL_WORK_ORDERS, {
    workshopId: 'all',
    searchQuery: '',
    riskFilter: 'attention',
    sortField: 'daysLeft',
    sortDir: 'asc',
  });
  assert.equal(urgentResult.rows.length, 2);

  const emptyResult = buildOrderReport(INITIAL_WORK_ORDERS, {
    workshopId: 'all',
    searchQuery: 'NONEXISTENT_STYLE_999',
    riskFilter: 'all',
    sortField: 'daysLeft',
    sortDir: 'asc',
  });
  assert.equal(emptyResult.rows.length, 0);
  assert.equal(emptyResult.totals.targetQty, 0);
});

test('buildPayrollReport and formatReportCsv return accurate totals and UTF-8 BOM CSV', () => {
  const payroll = buildPayrollReport(INITIAL_WORKERS, {
    period: '30d',
    workshopId: 'all',
    searchQuery: '',
    sortField: 'periodWage',
    sortDir: 'desc',
  });
  assert.equal(payroll.rows.length, INITIAL_WORKERS.length);
  assert.ok(payroll.totals.totalWage > 10000);

  const teamScoped = buildPayrollReport(INITIAL_WORKERS, {
    period: '30d',
    workshopId: 'all',
    teamId: 't-sew-1',
    searchQuery: '',
    sortField: 'periodWage',
    sortDir: 'desc',
  });
  assert.equal(teamScoped.rows.length, 2);
  assert.ok(teamScoped.rows.every((r) => r.teamId === 't-sew-1'));

  const csv = formatReportCsv('payroll', { payrollRows: payroll.rows });
  assert.ok(csv.startsWith('\uFEFF工号,姓名,所属车间'));
  assert.ok(csv.includes('陈秀英'));
});
