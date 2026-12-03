USE laundry_pr_test;
INSERT INTO customers(customer_name,contact_number,address) VALUES ('TEST Customer','09000000000','Fictional test address');
INSERT INTO services(service_name,price_per_kg,max_kg_per_load) VALUES ('TEST Wash',60.00,8.00);
INSERT INTO add_ons(add_on_name,unit_label,price_per_unit,is_active) VALUES ('TEST Detergent','sachet',15.00,1);
INSERT INTO shop_policies(policy_name,free_storage_days,reminder_after_days,storage_fee_per_day,review_after_days) VALUES ('TEST Policy',3,2,20.00,7);
