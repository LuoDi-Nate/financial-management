#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
java=src/main/java/com/family/finance
shells=(deploy/deploy.sh deploy/_deploy-macos.sh docker/clean-dev-data.sh)
rg -q 'CREATE TABLE futures_roll_book' db/migration/V82__futures_roll_ledger.sql
rg -q "'FUTURES'" db/migration/V83__futures_account_type.sql
rg -q "WHERE type = 'FUTURES'" db/rollback/v1.44.sql
rg -q 'family_id=#\{familyId\} AND account_id=#\{accountId\} AND revision=#\{revision\}' "$java/repository/FuturesRollMapper.java"
rg -q 'futures_roll_book' "$java/service/trash/AccountTrashSpec.java"
rg -q 'futures_roll_books.csv' "$java/service/export/CsvExportService.java"
for script in "${shells[@]}"; do rg -q 'TRUNCATE TABLE futures_roll_book' "$script"; done
rg -q 'entry.submitBalance\(' "$java/service/futures/FuturesRollService.java"
rg -q 'entry.addTransfer\(' "$java/service/futures/FuturesRollService.java"
[[ $(rg -c 'entry\.submitBalance\(' "$java/service/futures/FuturesRollService.java") == 1 ]]
rg -q 'data-open-refresh' src/main/resources/templates/accounts/_futures-roll.html
rg -q 'data-roll-entry' src/main/resources/templates/entry/index.html
rg -q 'type == AccountType.FUTURES' "$java/web/entry/EntryController.java"
rg -q 'scheduler.refreshFuturesQuotes\(\)' "$java/service/stock/ValuationRefreshService.java"
rg -qF 'th:hx-post="@{/entry/refresh-stocks}"' src/main/resources/templates/dashboard/_region.html
rg -qF 'family-assets-refreshed from:body' src/main/resources/templates/dashboard/_region.html
rg -qF 'response.setHeader("HX-Trigger-After-Settle", "family-assets-refreshed")' "$java/web/entry/EntryController.java"
rg -q 'data-roll-close-link' src/main/resources/templates/accounts/futures-roll.html
rg -q 'name="confirmDeletion" value="true" required' src/main/resources/templates/accounts/futures-roll.html
rg -q 'market\.load\(first, today\)' "$java/service/futures/FuturesRollService.java"
rg -q '\.from\(book\.start\(\)\)\.knownNet\(\)' "$java/service/futures/FuturesRollService.java"
if rg -n 'minusYears\(15\)|成交日期早于历史账本起算日' "$java/service/futures" \
    "$java/web/account/FuturesRollController.java" src/main/resources/templates/accounts/{futures-roll,_futures-roll}.html; then
  echo '历史成交录入不能按账本起算日或滚动 15 年限制' >&2
  exit 1
fi
node --check scripts/e2e/flows/64-futures-roll.cjs
node --check src/main/resources/static/js/futures-roll.js
node --check preview/v1.44/futures-account.js
node --check preview/v1.44/futures-roll.js
if rg -n --pcre2 '<datalist\b|<select\b(?![^>]*\bdata-lsel\b)' src/main/resources/templates/accounts/{futures-roll,_futures-roll,_template-wizard}.html; then
  echo '建户与滚贴水表单的下拉须使用 data-lsel' >&2
  exit 1
fi
echo 'PASS v1.44: schema, scope, export, trash, cleanup, entry and browser guards'
