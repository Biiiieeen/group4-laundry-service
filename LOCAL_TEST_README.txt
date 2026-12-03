LOCAL INTEGRATED TESTING PROJECT

This project combines the reviewed member PR snapshots and subsequent local fixes.
It is published on codex/integrated-local-testing; main and the original member PRs remain separate.

RUN
Open this folder as a Maven project in NetBeans and choose Run Project.
Alternatively double-click RUN_LOCAL_TEST.cmd. A fresh clone needs JDK 17+ and Maven (NetBeans bundled Maven is supported).

DATABASE
Copy config/database.properties.example to config/database.properties and set your own connection details.
The current local setup uses laundry_db on localhost:3306, root, with an empty password.
The actual config is ignored by Git. Existing database records are not included in the repository.
For an existing database missing policy_name, follow database/migrations/README.md.
SETUP_TEST_DATABASE.sql and database/fictional_test_data.sql are optional for a separate laundry_pr_test database.
Do not import the schema into an existing populated database.

FUNCTIONS AND UI
Customer, Services, Add-ons, Orders/Billing, Processing/Pickup, Dashboard, and Shop Policies.
Orders save service lines and selected add-ons in one transaction.
Processing uses PENDING -> WASHING -> DRYING -> FOLDING -> READY -> CLAIMED.
Pickup totals include saved service charges, add-ons, and applicable storage fees.
Customer, Service, and Add-ons editors stay centered when maximized.
All eight tables disallow direct cell editing, column dragging, and manual column resizing.
Customer selection in Orders filters by typing part of a name; select a real matching customer before saving.
The experimental blue theme was reverted.

CHECKS
Run mvn verify. The suite currently contains 58 tests.
Local read-only checks verified record reloads and pickup total selection/refresh against laundry_db.
NetBeans Design loading and a complete live insert-to-pickup workflow still need manual review.

KNOWN LIMITS
Saved-order Edit changes the customer/policy only, not saved service items.
Some database calls still run on the Swing thread.
Order-list totals exclude storage fees; Processing shows pickup totals including fees.
Database imports (40 customer names and sample policies) were local data operations, not source changes.
