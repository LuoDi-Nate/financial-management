#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
java=src/main/java/com/family/finance
bash scripts/qa-v144-static.sh
rg -q 'CREATE TABLE futures_equity_progress' db/migration/V84__futures_equity_progress.sql
rg -q 'UPDATE futures_equity_progress SET paused=TRUE' db/rollback/v1.45.sql
rg -q 'futures_equity_progress.csv' "$java/service/export/CsvExportService.java"
rg -q 'new Table\("futures_equity_progress"' "$java/service/trash/AccountTrashSpec.java"
for script in deploy/deploy.sh deploy/_deploy-macos.sh docker/clean-dev-data.sh; do
  rg -q 'TRUNCATE TABLE futures_equity_progress' "$script"
  bash -n "$script"
done
rg -q 'lockBalancePeriod' "$java/service/futures/FuturesEquityService.java"
rg -qF 'isLabeledNumber(trimmed, matcher.start(), matcher.end())' "$java/service/checkup/llm/OutputValidator.java"
rg -q 'current.net\(\).subtract\(progress.appliedNet\(\)\)' "$java/service/futures/FuturesEquityService.java"
rg -q 'refreshFuturesBalances' "$java/service/stock/StockPriceScheduler.java"
rg -q 'refreshFuturesBalances' "$java/service/stock/ValuationRefreshService.java"
rg -q 'equityService.update\(family, period, account, next, null\)' "$java/service/futures/FuturesRollService.java"
rg -q 'LEFT JOIN futures_equity_progress' "$java/repository/FuturesRollMapper.java"
rg -q 'data-roll-confirm-opening' src/main/resources/templates/accounts/futures-roll.html
rg -q 'data-roll-setup-summary' src/main/resources/templates/accounts/futures-roll.html
rg -q 'saveSetup' "$java/service/futures/FuturesRollService.java"
rg -q 'equity=\$\{v.balance\}' src/main/resources/templates/accounts/futures-roll.html
rg -q 'checkAdoption\(account, book, period, broker' "$java/service/futures/FuturesRollService.java"
rg -qF "tab='records')} + '#reconcile'" src/main/resources/templates/entry/index.html
rg -qF 'return type == AccountType.CASH || type.isInvestment();' "$java/service/goal/RetirementDataService.java"
rg -qF 'cf.expenseIncludesAdjustments()' "$java/service/goal/RetirementRateSources.java"
rg -qF 'factView.cumulativeFamilyTwr(slice, ids)' "$java/service/goal/GoalMetricEvaluator.java"
rg -qF 'factView.liveCashflow(slice, slice.lastPeriodId())' "$java/service/goal/GoalMetricEvaluator.java"
rg -qF 'case PERIOD_PNL -> whole ? nz(kpi.liveMonthlyPnlAmount())' "$java/service/goal/GoalMetricEvaluator.java"
rg -qF 'cf.affects_balance AS affectsBalance' "$java/repository/CashFlowMapper.java"
rg -qF 'if (cashFlowMapper.softDelete(familyId, cashFlowId) == 0)' "$java/service/EntryService.java"
rg -qF 'boolean affectsBalance = cf.isAffectsBalance()' "$java/service/EntryService.java"
for template in _goal-bar _progress-strip detail; do
  rg -qF 'returnBasis()' "src/main/resources/templates/goals/$template.html"
done
rg -qF 'cfBreak.savingsRate()' "$java/web/dashboard/DashboardController.java"
rg -qF 'kpis.liquidAssets(), kpis.avgExpense(), emergencyMonths' "$java/web/dashboard/DashboardController.java"
rg -qF 'cash_adjust_expense' src/main/resources/mapper/FactMapper.xml
rg -qF 'goal-strip-values' src/main/resources/templates/goals/_progress-strip.html
rg -qF 'gp.dashboardProgressPct()' src/main/resources/templates/goals/_progress-strip.html
rg -qF 'gp.dashboardRetirementEstimate()' src/main/resources/templates/goals/_progress-strip.html
rg -qF 'data-estimate-dashboard' src/main/resources/templates/goals/_progress-strip.html
node --check scripts/e2e/flows/61-goal-indicators.cjs
python3 scripts/family-isolation-audit.py
echo 'PASS v1.45: ledger valuation, rollback, family scope, export and cleanup'
