# Database migrations

For an existing database, apply migrations in order, once per database. The
baseline database/laundry_database.sql is for a new empty database only.
Do not import the baseline over existing tables.

## 001: Add policy names

File: 001_add_policy_name.sql

This adds shop_policies.policy_name (VARCHAR(100), nullable) without changing
existing policy settings, policy IDs, or orders. Existing policies initially
have a NULL name; their names must be assigned explicitly later. No policy
records or storage settings are inserted by this migration.

In phpMyAdmin, select the existing laundry_db, open Import, choose
001_add_policy_name.sql, and run the import once. Confirm that policy_name
appears in shop_policies > Structure. If the column already exists, do not
apply this migration again. New databases imported from the updated baseline
already include this column and must skip migration 001.

This is the first migration in this checkout.

## Integration plan

Shop Policies manages named records. OrderForm must display policy names
while retaining policy_id internally for orders.policy_id. Standard Storage
and Premium Storage are planned names; their settings are undecided, so no
seed records are supplied yet. Updating policy dropdowns and implementing
persistence in Orders remain separate work.

The updated baseline has been verified on a disposable MySQL 8.4 database.
Verify the forward migration against a copy of an existing database before
applying it to existing data.
