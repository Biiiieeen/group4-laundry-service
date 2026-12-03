-- Existing installations: select laundry_db before importing this file once.
-- Fresh installations: use database/laundry_database.sql instead.
-- Existing policy IDs, settings, and order references are preserved.
ALTER TABLE `shop_policies`
  ADD COLUMN `policy_name` varchar(100) DEFAULT NULL AFTER `policy_id`;
