# Dashboard and Shop Policies

The dashboard loads today's order count, orders in WASHING/DRYING/FOLDING,
and orders marked READY. Status counts include orders from previous days.
The shop day uses Asia/Shanghai and assumes order_date contains local shop
DATETIME values. Refresh summary reloads the cards; returning to the dashboard
also refreshes them. Queries run in a SwingWorker. Connection failures display
dashes and a useful status message; navigation remains available.

Today's sales displays a dash with “Payment records unavailable”. The current
schema has no payment ledger, so the dashboard cannot report collected revenue.

Shop Policies supports Add Policy, selecting a row, Update Policy, Clear, and
Refresh. IDs are retained internally. Validation requires a trimmed name of
1–100 characters, nonnegative whole day values, and a nonnegative fee within
DECIMAL(10,2) with at most two decimal places. Zero is accepted. Timing fields
are independent thresholds; no reminder scheduler or storage-fee calculation
is introduced. Names are display labels and need not be unique; IDs identify
records. Clear resets the editor. There is no deletion action.

Updates compare the originally loaded values before writing. If another user
changes or removes a record, refresh and select it again before retrying.
Legacy NULL names and fees can be filled in, and NULL day values display as
zero. Changes do not rewrite existing order policy snapshots. Orders/Billing
integration remains with those module owners.

## Database setup

For existing installations missing policy_name, apply
[migration 001](../database/migrations/README.md) once. Fresh installations use
the updated baseline and skip the migration. No policy settings are seeded.

## Verification

Run `mvn clean verify` for the build and policy validation tests.

The explicit database integration check creates a uniquely named disposable
database on the configured server and removes it afterward. It requires
CREATE/DROP DATABASE permissions; run it against a local test server. It does
not insert, update, or delete records in the configured application database.
From the project root after the build, with the JDBC jar location adjusted:

```powershell
$driver = "$env:USERPROFILE/.m2/repository/com/mysql/mysql-connector-j/9.5.0/mysql-connector-j-9.5.0.jar"
java -cp "target/classes;target/test-classes;$driver" com.group4.laundry.DatabaseIntegrationCheck
```

Verified: build, four automated validation tests, and MySQL 8.4 integration
checks covering empty tables, insert/reload, update/reload, stale updates,
unchanged updates, nullable legacy policies, midnight boundaries, status counts
across dates, and preserving order snapshots. Tests used an isolated local
server, not the application's configured database.

Manual review: Run the app, open Shop Policies, add “Fictional Storage” with
3 free days, reminder 2, fee 12.50 and review 7. Select the row, change the fee,
update, refresh and reopen to check persistence. Check blank/negative/nonnumeric
inputs, connection failure recovery, dashboard refresh and all six navigation
buttons. Open both changed Java/form pairs in NetBeans Design before merging.
