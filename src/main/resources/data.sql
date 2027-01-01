-- Model School Seed Data (Reference & Catalog Tables Only)
-- H2 / ANSI SQL compatible

-- ============================================================
-- Tier 1: Required Reference & Core Setup
-- ============================================================

-- Academic Years
INSERT INTO academic_year (name) VALUES ('2025-26');
INSERT INTO academic_year (name) VALUES ('2026-27');

-- Relationships
INSERT INTO relationship (name) VALUES ('FATHER');
INSERT INTO relationship (name) VALUES ('MOTHER');
INSERT INTO relationship (name) VALUES ('GUARDIAN');
INSERT INTO relationship (name) VALUES ('GRANDPARENT');
INSERT INTO relationship (name) VALUES ('UNCLE');
INSERT INTO relationship (name) VALUES ('AUNT');

-- Standards (auto-generated IDs: 1 = Grade 8, 2 = Grade 9, 3 = Grade 10)
INSERT INTO standard (name, created_by) VALUES ('Grade 8', 'system');
INSERT INTO standard (name, created_by) VALUES ('Grade 9', 'system');
INSERT INTO standard (name, created_by) VALUES ('Grade 10', 'system');

-- Subjects (auto-generated IDs: 1..6)
INSERT INTO subject (name, created_by) VALUES ('Mathematics', 'system');
INSERT INTO subject (name, created_by) VALUES ('Physics', 'system');
INSERT INTO subject (name, created_by) VALUES ('Chemistry', 'system');
INSERT INTO subject (name, created_by) VALUES ('Biology', 'system');
INSERT INTO subject (name, created_by) VALUES ('English', 'system');
INSERT INTO subject (name, created_by) VALUES ('Social Studies', 'system');

-- Standard-Subject Mappings (core curriculum included in standard fee)
-- Grade 8: Math, Physics, Chemistry, English, Social Studies
INSERT INTO standard_subject (standard_id, subject_id) VALUES (1, 1);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (1, 2);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (1, 3);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (1, 5);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (1, 6);
-- Grade 9: all 6 subjects
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 1);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 2);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 3);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 4);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 5);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (2, 6);
-- Grade 10: all 6 subjects
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 1);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 2);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 3);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 4);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 5);
INSERT INTO standard_subject (standard_id, subject_id) VALUES (3, 6);

-- Standard Fee Structures (base tuition per standard + academic year)
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (1, '2025-26', 23000.00, 'system');
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (2, '2025-26', 26000.00, 'system');
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (3, '2025-26', 30000.00, 'system');
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (1, '2026-27', 25000.00, 'system');
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (2, '2026-27', 28000.00, 'system');
INSERT INTO standard_fee_structure (standard_id, academic_year, amount, created_by) VALUES (3, '2026-27', 32000.00, 'system');

-- Student Classes (6 classes for 2026-27, 6 classes for 2025-26)
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 1, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 1, 'B', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 2, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 2, 'B', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 3, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2026-27', 3, 'B', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 1, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 1, 'B', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 2, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 2, 'B', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 3, 'A', 25, 'system');
INSERT INTO student_class (academic_year, standard_id, section, capacity, created_by) VALUES ('2025-26', 3, 'B', 25, 'system');

-- ============================================================
-- Tier 2: Optional Catalog Setup
-- ============================================================

-- Activities (optional paid add-ons for 2026-27 and 2025-26; 2026-27 inserted first to preserve IDs 1..4)
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Sports', '2026-27', 4000.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Yoga', '2026-27', 2500.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Gym', '2026-27', 5000.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Dance', '2026-27', 3500.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Sports', '2025-26', 3500.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Yoga', '2025-26', 2000.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Gym', '2025-26', 4500.00, 'system');
INSERT INTO activity (name, academic_year, amount, created_by) VALUES ('Dance', '2025-26', 3000.00, 'system');

-- Scholarships (for 2026-27 and 2025-26; 2026-27 inserted first to preserve IDs 1..2)
INSERT INTO scholarship (name, academic_year, amount, created_by) VALUES ('Merit Scholarship', '2026-27', 5000.00, 'system');
INSERT INTO scholarship (name, academic_year, amount, created_by) VALUES ('Sports Scholarship', '2026-27', 3000.00, 'system');
INSERT INTO scholarship (name, academic_year, amount, created_by) VALUES ('Merit Scholarship', '2025-26', 4500.00, 'system');
INSERT INTO scholarship (name, academic_year, amount, created_by) VALUES ('Sports Scholarship', '2025-26', 2500.00, 'system');

-- Teachers (5)
INSERT INTO teacher (employee_id, first_name, middle_name, last_name, email, phone_number, qualification, joined_on, status, created_by) VALUES ('EMP-001', 'Rajesh', 'Kumar', 'Sharma', 'rajesh.sharma@modelschool.edu', '9845001001', 'M.Sc Mathematics, B.Ed', '2020-06-01', 'ACTIVE', 'system');
INSERT INTO teacher (employee_id, first_name, middle_name, last_name, email, phone_number, qualification, joined_on, status, created_by) VALUES ('EMP-002', 'Priya', 'Lakshmi', 'Nair', 'priya.nair@modelschool.edu', '9845001002', 'M.Sc Physics, B.Ed', '2021-06-15', 'ACTIVE', 'system');
INSERT INTO teacher (employee_id, first_name, middle_name, last_name, email, phone_number, qualification, joined_on, status, created_by) VALUES ('EMP-003', 'Suresh', 'Babu', 'Reddy', 'suresh.reddy@modelschool.edu', '9845001003', 'M.Sc Chemistry, B.Ed', '2019-07-01', 'ACTIVE', 'system');
INSERT INTO teacher (employee_id, first_name, middle_name, last_name, email, phone_number, qualification, joined_on, status, created_by) VALUES ('EMP-004', 'Anita', 'Devi', 'Verma', 'anita.verma@modelschool.edu', '9845001004', 'M.A English, B.Ed', '2022-06-01', 'ACTIVE', 'system');
INSERT INTO teacher (employee_id, first_name, middle_name, last_name, email, phone_number, qualification, joined_on, status, created_by) VALUES ('EMP-005', 'Vikram', 'Singh', 'Patel', 'vikram.patel@modelschool.edu', '9845001005', 'M.A History, B.Ed', '2023-06-01', 'ACTIVE', 'system');
