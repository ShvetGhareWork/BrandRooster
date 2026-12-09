-- Seed Demo Data:
-- 4 pods with 4 pod leads
-- 32 employees
-- 22 brands (18 single-resource, 4 multi-resource: two with 3 employees, two with 2 employees)
-- Mix of calendars: 6 ALL_365, 10 DAILY_EXCEPT_HOLIDAYS, 6 SUNDAYS_AND_HOLIDAYS_OFF
-- Demo month: December 2026 (2026-12)

INSERT INTO pod (id, name) VALUES
(1, 'North Pod'),
(2, 'South Pod'),
(3, 'East Pod'),
(4, 'West Pod');

INSERT INTO employee (id, name, email, pod_id, role, active) VALUES
-- Pod 1: North Pod (8 employees)
(1, 'Aarav Mehta', 'aarav.mehta@roosterops.io', 1, 'Pod Lead', TRUE),
(2, 'Priya Sharma', 'priya.sharma@roosterops.io', 1, 'Senior Specialist', TRUE),
(3, 'Rohan Verma', 'rohan.verma@roosterops.io', 1, 'Operations Specialist', TRUE),
(4, 'Ananya Iyer', 'ananya.iyer@roosterops.io', 1, 'Operations Specialist', TRUE),
(5, 'Kabir Nair', 'kabir.nair@roosterops.io', 1, 'Operations Specialist', TRUE),
(6, 'Meera Joshi', 'meera.joshi@roosterops.io', 1, 'Operations Specialist', TRUE),
(7, 'Vikram Singh', 'vikram.singh@roosterops.io', 1, 'Operations Specialist', TRUE),
(8, 'Sneha Kapoor', 'sneha.kapoor@roosterops.io', 1, 'Operations Specialist', TRUE),

-- Pod 2: South Pod (8 employees)
(9, 'Divya Menon', 'divya.menon@roosterops.io', 2, 'Pod Lead', TRUE),
(10, 'Siddharth Rao', 'siddharth.rao@roosterops.io', 2, 'Senior Specialist', TRUE),
(11, 'Neha Kulkarni', 'neha.kulkarni@roosterops.io', 2, 'Operations Specialist', TRUE),
(12, 'Arjun Reddy', 'arjun.reddy@roosterops.io', 2, 'Operations Specialist', TRUE),
(13, 'Kavya Krishnan', 'kavya.krishnan@roosterops.io', 2, 'Operations Specialist', TRUE),
(14, 'Rahul Bhatia', 'rahul.bhatia@roosterops.io', 2, 'Operations Specialist', TRUE),
(15, 'Pooja Hegde', 'pooja.hegde@roosterops.io', 2, 'Operations Specialist', TRUE),
(16, 'Nikhil Deshmukh', 'nikhil.deshmukh@roosterops.io', 2, 'Operations Specialist', TRUE),

-- Pod 3: East Pod (8 employees)
(17, 'Tanvi Banerjee', 'tanvi.banerjee@roosterops.io', 3, 'Pod Lead', TRUE),
(18, 'Aditya Sen', 'aditya.sen@roosterops.io', 3, 'Senior Specialist', TRUE),
(19, 'Ritu Chatterjee', 'ritu.chatterjee@roosterops.io', 3, 'Operations Specialist', TRUE),
(20, 'Karan Malhotra', 'karan.malhotra@roosterops.io', 3, 'Operations Specialist', TRUE),
(21, 'Ishita Das', 'ishita.das@roosterops.io', 3, 'Operations Specialist', TRUE),
(22, 'Manish Tiwari', 'manish.tiwari@roosterops.io', 3, 'Operations Specialist', TRUE),
(23, 'Shreya Ghosh', 'shreya.ghosh@roosterops.io', 3, 'Operations Specialist', TRUE),
(24, 'Varun Bose', 'varun.bose@roosterops.io', 3, 'Operations Specialist', TRUE),

-- Pod 4: West Pod (8 employees)
(25, 'Zoya Khan', 'zoya.khan@roosterops.io', 4, 'Pod Lead', TRUE),
(26, 'Devansh Patel', 'devansh.patel@roosterops.io', 4, 'Senior Specialist', TRUE),
(27, 'Riya Shah', 'riya.shah@roosterops.io', 4, 'Operations Specialist', TRUE),
(28, 'Harsh Parekh', 'harsh.parekh@roosterops.io', 4, 'Operations Specialist', TRUE),
(29, 'Nandini Modi', 'nandini.modi@roosterops.io', 4, 'Operations Specialist', TRUE),
(30, 'Omkar Gokhale', 'omkar.gokhale@roosterops.io', 4, 'Operations Specialist', TRUE),
(31, 'Sanya Mirza', 'sanya.mirza@roosterops.io', 4, 'Operations Specialist', TRUE),
(32, 'Yashwant Rao', 'yashwant.rao@roosterops.io', 4, 'Operations Specialist', TRUE);

UPDATE pod SET lead_employee_id = 1 WHERE id = 1;
UPDATE pod SET lead_employee_id = 9 WHERE id = 2;
UPDATE pod SET lead_employee_id = 17 WHERE id = 3;
UPDATE pod SET lead_employee_id = 25 WHERE id = 4;

-- 22 Brands:
-- 6 ALL_365 (IDs 1..6)
-- 10 DAILY_EXCEPT_HOLIDAYS (IDs 7..16)
-- 6 SUNDAYS_AND_HOLIDAYS_OFF (IDs 17..22)
-- Multi-resource:
--   Brand 1 (NovaCart, ALL_365): 3 employees
--   Brand 7 (ApexMart, DAILY_EXCEPT_HOLIDAYS): 3 employees
--   Brand 2 (PulsePay, ALL_365): 2 employees
--   Brand 8 (SwiftLogix, DAILY_EXCEPT_HOLIDAYS): 2 employees
-- Single-resource: Brands 3..6 (ALL_365), 9..16 (DAILY_EXCEPT_HOLIDAYS), 17..22 (SUNDAYS_AND_HOLIDAYS_OFF) = 18 brands

INSERT INTO brand (id, name, calendar_type, notes) VALUES
(1, 'NovaCart', 'ALL_365', 'High-volume 24/7 D2C flagship'),
(2, 'PulsePay', 'ALL_365', 'Fintech support desk'),
(3, 'AuraSkin', 'ALL_365', 'Single-resource 365-day beauty brand'),
(4, 'VelvetHome', 'ALL_365', 'Single-resource 365-day home decor'),
(5, 'ZenithFit', 'ALL_365', 'Single-resource 365-day fitness'),
(6, 'KinetixGear', 'ALL_365', 'Single-resource 365-day electronics'),

(7, 'ApexMart', 'DAILY_EXCEPT_HOLIDAYS', 'Multi-process retail marketplace'),
(8, 'SwiftLogix', 'DAILY_EXCEPT_HOLIDAYS', 'Express courier & NDR ops'),
(9, 'BloomBox', 'DAILY_EXCEPT_HOLIDAYS', 'Subscription florals'),
(10, 'CraftBrew', 'DAILY_EXCEPT_HOLIDAYS', 'Artisan beverage D2C'),
(11, 'LoomStudio', 'DAILY_EXCEPT_HOLIDAYS', 'Apparel & returns'),
(12, 'PixelPrint', 'DAILY_EXCEPT_HOLIDAYS', 'Custom print fulfillment'),
(13, 'TerraFoods', 'DAILY_EXCEPT_HOLIDAYS', 'Organic grocery'),
(14, 'UrbanRoast', 'DAILY_EXCEPT_HOLIDAYS', 'Coffee subscription'),
(15, 'PureBotanics', 'DAILY_EXCEPT_HOLIDAYS', 'Wellness supplements'),
(16, 'VibeAudio', 'DAILY_EXCEPT_HOLIDAYS', 'Consumer audio'),

(17, 'CrestDental', 'SUNDAYS_AND_HOLIDAYS_OFF', 'B2B dental supply'),
(18, 'NordicDesk', 'SUNDAYS_AND_HOLIDAYS_OFF', 'Office furniture'),
(19, 'MetroBooks', 'SUNDAYS_AND_HOLIDAYS_OFF', 'Publishing & orders'),
(20, 'harborWatch', 'SUNDAYS_AND_HOLIDAYS_OFF', 'Luxury accessories'),
(21, 'SolsticeSolar', 'SUNDAYS_AND_HOLIDAYS_OFF', 'Clean energy inquiries'),
(22, 'CobaltTools', 'SUNDAYS_AND_HOLIDAYS_OFF', 'Industrial hardware');

UPDATE brand SET name = 'HarborWatch' WHERE id = 20;

-- Processes across brands (CS, ACC, NDR, RETENTION)
-- Multi-process brands: NovaCart (CS, NDR, RETENTION), ApexMart (CS, ACC, NDR), PulsePay (CS, ACC), SwiftLogix (CS, NDR)
-- Single-process brands: others have 1 process
INSERT INTO process (id, brand_id, name, calendar_type, default_min_staff) VALUES
-- Multi-resource Brand 1: NovaCart (3 employees)
(1, 1, 'CS', NULL, 2),
(2, 1, 'NDR', NULL, 1),
(3, 1, 'RETENTION', 'DAILY_EXCEPT_HOLIDAYS', 1),
-- Multi-resource Brand 2: PulsePay (2 employees)
(4, 2, 'CS', NULL, 1),
(5, 2, 'ACC', NULL, 1),
-- Single-resource ALL_365 Brands 3..6
(6, 3, 'CS', NULL, 1),
(7, 4, 'CS', NULL, 1),
(8, 5, 'NDR', NULL, 1),
(9, 6, 'CS', NULL, 1),

-- Multi-resource Brand 7: ApexMart (3 employees)
(10, 7, 'CS', NULL, 2),
(11, 7, 'ACC', NULL, 1),
(12, 7, 'NDR', NULL, 1),
-- Multi-resource Brand 8: SwiftLogix (2 employees)
(13, 8, 'CS', NULL, 1),
(14, 8, 'NDR', NULL, 1),

-- Single-resource DAILY_EXCEPT_HOLIDAYS Brands 9..16
(15, 9, 'CS', NULL, 1),
(16, 10, 'ACC', NULL, 1),
(17, 11, 'RETENTION', NULL, 1),
(18, 12, 'CS', NULL, 1),
(19, 13, 'CS', NULL, 1),
(20, 14, 'NDR', NULL, 1),
(21, 15, 'CS', NULL, 1),
(22, 16, 'RETENTION', NULL, 1),

-- Single-resource SUNDAYS_AND_HOLIDAYS_OFF Brands 17..22
(23, 17, 'ACC', NULL, 1),
(24, 18, 'CS', NULL, 1),
(25, 19, 'CS', NULL, 1),
(26, 20, 'RETENTION', NULL, 1),
(27, 21, 'CS', NULL, 1),
(28, 22, 'ACC', NULL, 1);

-- Special day rules: higher minimum on Mondays & December sale day
INSERT INTO process_day_rule (process_id, weekday, specific_date, min_staff) VALUES
(1, 'MONDAY', NULL, 2),
(10, 'MONDAY', NULL, 3),
(1, NULL, '2026-12-12', 3);

-- Assignments:
-- Brand 1 (NovaCart, 3 primary employees: 2, 3, 4; backup: 1)
INSERT INTO assignment (employee_id, process_id, is_backup) VALUES
(2, 1, FALSE), (3, 1, FALSE), (4, 1, FALSE),
(2, 2, FALSE), (3, 3, FALSE),
(1, 1, TRUE),

-- Brand 2 (PulsePay, 2 primary employees: 5, 6; backup: 1)
(5, 4, FALSE), (6, 4, FALSE),
(5, 5, FALSE), (6, 5, FALSE),
(1, 4, TRUE),

-- Single-resource ALL_365 Brands 3..6
-- Brand 3 (AuraSkin): Employee 7 primary, Employee 8 backup (KEY FOR DEMO SCENARIO)
(7, 6, FALSE),
(8, 6, TRUE),
-- Brand 4 (VelvetHome): Employee 8 primary, Employee 7 backup
(8, 7, FALSE),
(7, 7, TRUE),
-- Brand 5 (ZenithFit): Employee 10 primary
(10, 8, FALSE),
-- Brand 6 (KinetixGear): Employee 11 primary
(11, 9, FALSE),

-- Multi-resource Brand 7 (ApexMart, 3 primary employees: 12, 13, 14; backup: 9)
(12, 10, FALSE), (13, 10, FALSE), (14, 10, FALSE),
(12, 11, FALSE), (13, 12, FALSE),
(9, 10, TRUE),

-- Multi-resource Brand 8 (SwiftLogix, 2 primary employees: 15, 16)
(15, 13, FALSE), (16, 13, FALSE),
(15, 14, FALSE), (16, 14, FALSE),

-- Single-resource DAILY_EXCEPT_HOLIDAYS Brands 9..16
-- Multi-brand employees: Employee 18 handles Brand 9 & Brand 10; Employee 19 handles Brand 11 & Brand 12
(18, 15, FALSE),
(18, 16, FALSE),
(19, 17, FALSE),
(19, 18, FALSE),
(20, 19, FALSE),
(21, 20, FALSE),
(22, 21, FALSE),
(23, 22, FALSE),
(17, 15, TRUE),

-- Single-resource SUNDAYS_AND_HOLIDAYS_OFF Brands 17..22
-- Multi-brand employee: Employee 26 handles Brand 17 & Brand 18
(26, 23, FALSE),
(26, 24, FALSE),
(27, 25, FALSE),
(28, 26, FALSE),
(29, 27, FALSE),
(30, 28, FALSE),
(25, 25, TRUE),
(31, 27, TRUE),
(32, 28, TRUE);

-- Public Holidays for December 2026
INSERT INTO public_holiday (id, date, name, applies_to_all) VALUES
(1, '2026-12-25', 'Christmas Day', TRUE),
(2, '2026-12-26', 'Boxing Day (Selected Brands)', FALSE);

INSERT INTO holiday_brand (holiday_id, brand_id) VALUES
(2, 7), (2, 8), (2, 17), (2, 18);

-- Weekly Off Rules (default 1 off per week, some preferred days)
INSERT INTO weekly_off_rule (employee_id, offs_per_week, preferred_days, is_mandatory) VALUES
(1, 1, ARRAY['SUNDAY'], TRUE),
(2, 1, ARRAY['WEDNESDAY'], TRUE),
(3, 1, ARRAY['FRIDAY'], TRUE),
(4, 1, ARRAY['TUESDAY'], TRUE),
(5, 1, ARRAY['THURSDAY'], TRUE),
(6, 1, ARRAY['SATURDAY'], TRUE),
(7, 1, ARRAY['SUNDAY'], TRUE),
(8, 1, ARRAY['MONDAY'], TRUE),
(9, 1, ARRAY['SUNDAY'], TRUE),
(10, 1, ARRAY['WEDNESDAY'], TRUE),
(11, 1, ARRAY['THURSDAY'], TRUE),
(12, 1, ARRAY['TUESDAY'], TRUE),
(13, 1, ARRAY['SATURDAY'], TRUE),
(14, 1, ARRAY['FRIDAY'], TRUE),
(15, 1, ARRAY['WEDNESDAY'], TRUE),
(16, 1, ARRAY['SATURDAY'], TRUE),
(17, 1, ARRAY['SUNDAY'], TRUE),
(18, 1, ARRAY['TUESDAY'], TRUE),
(19, 1, ARRAY['THURSDAY'], TRUE),
(20, 1, ARRAY['FRIDAY'], TRUE),
(21, 1, ARRAY['SATURDAY'], TRUE),
(22, 1, ARRAY['WEDNESDAY'], TRUE),
(23, 1, ARRAY['MONDAY'], TRUE),
(24, 1, ARRAY['SUNDAY'], TRUE),
(25, 1, ARRAY['SUNDAY'], TRUE),
(26, 1, ARRAY['SUNDAY'], TRUE),
(27, 1, ARRAY['SUNDAY'], TRUE),
(28, 1, ARRAY['SUNDAY'], TRUE),
(29, 1, ARRAY['SUNDAY'], TRUE),
(30, 1, ARRAY['SUNDAY'], TRUE),
(31, 1, ARRAY['SUNDAY'], TRUE),
(32, 1, ARRAY['SUNDAY'], TRUE);

-- Approved Leaves & Comp-Off in Dec 2026
-- Deliberately creates 2-3 real conflicts on initial generation:
-- 1) Employee 18 (multi-brand: BloomBox & CraftBrew) on approved leave Dec 10 -> MULTI_BRAND_GAP
-- 2) Employee 12 (ApexMart CS, Monday Dec 14 requires 3 staff) on approved leave Dec 14 -> COVERAGE_GAP
-- 3) Employee 10 (ZenithFit ALL_365 single-resource) on comp-off Dec 18 -> SINGLE_RESOURCE_UNAVAILABLE
INSERT INTO time_off (employee_id, start_date, end_date, type, status, reason) VALUES
(18, '2026-12-10', '2026-12-10', 'LEAVE', 'APPROVED', 'Family medical appointment'),
(12, '2026-12-14', '2026-12-14', 'LEAVE', 'APPROVED', 'Personal leave'),
(10, '2026-12-18', '2026-12-18', 'COMP_OFF', 'APPROVED', 'Worked extra shift in November'),
(3, '2026-12-21', '2026-12-21', 'LEAVE', 'APPROVED', 'Planned year-end leave');

-- Sync sequences to max IDs
SELECT setval('pod_id_seq', (SELECT MAX(id) FROM pod));
SELECT setval('employee_id_seq', (SELECT MAX(id) FROM employee));
SELECT setval('brand_id_seq', (SELECT MAX(id) FROM brand));
SELECT setval('process_id_seq', (SELECT MAX(id) FROM process));
SELECT setval('public_holiday_id_seq', (SELECT MAX(id) FROM public_holiday));
