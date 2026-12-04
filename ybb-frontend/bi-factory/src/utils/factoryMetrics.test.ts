import test from 'node:test';
import assert from 'node:assert/strict';
import {
  INITIAL_DEFECTS,
  INITIAL_TEAMS,
  INITIAL_WORKERS,
  INITIAL_WORK_ORDERS,
} from '../data/factoryFixtures';
import {
  applyProductionReport,
  classifyOrderRisk,
  computeDashboardSummary,
  formatPieceworkCsv,
  getRankedWorkers,
  getScopedDefects,
} from './factoryMetrics';

test('computeDashboardSummary aggregates WIP without double-counting cutting and sewing', () => {
  const summary = computeDashboardSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '30d',
    'all',
  );

  const expectedCut = INITIAL_WORK_ORDERS.reduce((s, o) => s + o.cutQty, 0);
  const expectedSew = INITIAL_WORK_ORDERS.reduce((s, o) => s + o.sewQty, 0);
  const expectedFinish = INITIAL_WORK_ORDERS.reduce((s, o) => s + o.finishQty, 0);

  assert.equal(summary.cutTotal, expectedCut);
  assert.equal(summary.sewTotal, expectedSew);
  assert.equal(summary.finishTotal, expectedFinish);
  assert.equal(summary.wipCuttingToSewing, expectedCut - expectedSew);
  assert.equal(summary.wipSewingToFinishing, expectedSew - expectedFinish);
  assert.ok(summary.firstPassYieldRate > 90 && summary.firstPassYieldRate <= 100);
});

test('workshop filter isolates scoped orders and workers accurately', () => {
  const w1Summary = computeDashboardSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '7d',
    'w1',
  );
  const allSummary = computeDashboardSummary(
    INITIAL_WORK_ORDERS,
    INITIAL_TEAMS,
    INITIAL_WORKERS,
    '7d',
    'all',
  );

  assert.equal(w1Summary.activeOrderCount, 3);
  assert.ok(w1Summary.sewTotal < allSummary.sewTotal);
  assert.ok(w1Summary.totalPieceworkPay < allSummary.totalPieceworkPay);
});

test('classifyOrderRisk detects overdue, urgent, completed, and normal POs', () => {
  const overdueOrder = INITIAL_WORK_ORDERS.find((o) => o.daysLeft < 0)!;
  const urgentOrder = INITIAL_WORK_ORDERS.find((o) => o.daysLeft === 1)!;
  const normalOrder = INITIAL_WORK_ORDERS.find((o) => o.daysLeft >= 5)!;

  assert.equal(classifyOrderRisk(overdueOrder).level, 'overdue');
  assert.equal(classifyOrderRisk(urgentOrder).level, 'urgent');
  assert.equal(classifyOrderRisk(normalOrder).level, 'normal');
  assert.equal(
    classifyOrderRisk({ ...normalOrder, finishQty: normalOrder.targetQty }).level,
    'completed',
  );
});

test('applyProductionReport increments sewing and rework counts on target order', () => {
  const target = INITIAL_WORK_ORDERS[0];
  const updated = applyProductionReport(INITIAL_WORK_ORDERS, {
    orderId: target.id,
    stage: 'sewing',
    quantity: 120,
    reworkCount: 3,
  });

  const nextTarget = updated.find((o) => o.id === target.id)!;
  assert.equal(nextTarget.sewQty, target.sewQty + 120);
  assert.equal(nextTarget.todaySew, target.todaySew + 120);
  assert.equal(nextTarget.weekSew, target.weekSew + 120);
  assert.equal(nextTarget.reworkQty, target.reworkQty + 3);
});

test('getScopedDefects sums to 100% share and formatPieceworkCsv produces BOM CSV', () => {
  const defects = getScopedDefects(INITIAL_DEFECTS, '30d', 'all');
  const shareSum = defects.reduce((acc, d) => acc + d.sharePct, 0);
  assert.ok(Math.abs(shareSum - 100) < 0.5);

  const ranked = getRankedWorkers(INITIAL_WORKERS, '30d', 'all');
  const csv = formatPieceworkCsv(ranked);
  assert.ok(csv.startsWith('\uFEFF工号,姓名,班组'));
  assert.ok(csv.includes('陈秀英'));
});
