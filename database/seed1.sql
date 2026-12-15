/* CareNest (AnTâmCare) - Optimized Sample Seed Data (seed1.sql)
   Password for all sample accounts: AnTam2026 */

USE carenest;

-- 1. SystemRules
INSERT IGNORE INTO SystemRules (rule_key, rule_value, description) VALUES
('LATE_CANCEL_HOURS', '12', 'Số giờ tối thiểu trước ca để hủy không bị phạt'),
('DEFAULT_LATE_CANCEL_FEE_PCT', '20', 'Phí hủy muộn mặc định (%)'),
('MAX_LATE_CANCEL_LOCK', '3', 'Số lần hủy muộn tối đa trước khi khóa thanh toán sau'),
('CAREGIVER_SEARCH_RADIUS_KM', '15', 'Bán kính tìm kiếm Caregiver phù hợp (km)'),
('PAY_LATER_DEADLINE_HOURS', '2', 'Hạn thanh toán sau khi hoàn thành ca (giờ)');

-- 2. Users (MANAGER, STAFF, FAMILY, ELDERLY, CAREGIVERs)
INSERT IGNORE INTO Users (phone, email, password_hash, full_name, role, status, easy_mode) VALUES
('0901000001', 'manager@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Quản Lý Điều Hành',      'MANAGER',   'ACTIVE',  FALSE),
('0901000002', 'staff@antamcare.vn',      'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nhân Viên Điều Phối',    'STAFF',     'ACTIVE',  FALSE),
('0901000012', 'staff3@antamcare.vn',     'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Thị Thu Hà',        'STAFF',     'BLOCKED', FALSE),
('0901000004', 'family@antamcare.vn',     'pbkdf2$65536$E52xvQrQlg2HZXyNX+qJhA==$EHpesdVGpLZu9Ty0RnxU+iP1Ix39Q/Bh8wFdvrLbk78=', 'Trần Minh Gia Đình',     'FAMILY',    'ACTIVE',  FALSE),
('0901000013', 'family2@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Quốc Huy',        'FAMILY',    'ACTIVE',  FALSE),
('0901000005', 'elderly@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ông Nguyễn Văn An',      'ELDERLY',   'ACTIVE',  TRUE),
('0901000014', 'elderly2@antamcare.vn',   'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Bà Lê Thị Hoa',          'ELDERLY',   'ACTIVE',  TRUE),
('0901000003', 'caregiver1@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Thị Mai',         'CAREGIVER', 'ACTIVE',  FALSE),
('0901000006', 'caregiver2@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Trần Văn Hùng',          'CAREGIVER', 'ACTIVE',  FALSE),
('0901000007', 'caregiver3@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Lê Thị Hương',           'CAREGIVER', 'ACTIVE',  FALSE),
('0901000008', 'caregiver4@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Quốc Bảo',          'CAREGIVER', 'ACTIVE',  FALSE),
('0901000009', 'caregiver5@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Võ Thị Lan Anh',         'CAREGIVER', 'ACTIVE',  FALSE),
('0901000016', 'caregiver8@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Hoàng Văn Đức',          'CAREGIVER', 'BLOCKED', FALSE);

-- 3. Services (Danh mục & Dịch vụ)
INSERT INTO Services (service_name, service_type, description, base_price, duration_hours, target_conditions, late_cancel_fee_pct, is_active)
SELECT * FROM (
    SELECT 'Chăm sóc sinh hoạt tại nhà' AS service_name, 'Chăm sóc tại nhà' AS service_type,
           'Hỗ trợ vệ sinh cá nhân, ăn uống, nhắc uống thuốc và theo dõi sinh hiệu cơ bản tại nhà.' AS description,
           320000.00 AS base_price, 4 AS duration_hours, 'Người cao tuổi đi lại khó khăn, cần hỗ trợ sinh hoạt' AS target_conditions, 20 AS late_cancel_fee_pct, 1 AS is_active
    UNION ALL
    SELECT 'Chăm sóc toàn diện tại nhà', 'Chăm sóc tại nhà',
           'Chăm sóc trọn ngày tại nhà: vệ sinh, nấu ăn nhẹ, tập vận động nhẹ nhàng và trò chuyện.',
           580000.00, 8, 'Người cao tuổi sống một mình hoặc cần người trông nom cả ngày', 20, 1
    UNION ALL
    SELECT 'Chăm sóc ăn uống & dinh dưỡng tại nhà', 'Chăm sóc tại nhà',
           'Chuẩn bị bữa ăn theo chế độ bệnh lý (tiểu đường, cao huyết áp) và hỗ trợ ăn uống.',
           260000.00, 3, 'Người cao tuổi cần chế độ ăn kiêng đặc biệt', 20, 1
    UNION ALL
    SELECT 'Đồng hành đi khám bệnh', 'Đồng hành khám bệnh',
           'Đưa đón tận nhà, làm thủ tục đăng ký khám, hỗ trợ di chuyển trong bệnh viện và ghi chú dặn dò bác sĩ.',
           380000.00, 4, 'Người cao tuổi cần đi tái khám định kỳ', 20, 1
    UNION ALL
    SELECT 'Đồng hành xét nghiệm & cấp cứu', 'Đồng hành khám bệnh',
           'Hỗ trợ xuyên suốt quá trình xét nghiệm, chờ kết quả và nhận thuốc tại bệnh viện.',
           520000.00, 6, 'Bệnh nhân cần làm nhiều xét nghiệm chuyên sâu', 20, 1
    UNION ALL
    SELECT 'Chăm sóc phục hồi sau phẫu thuật', 'Chăm sóc sau phẫu thuật',
           'Theo dõi vết mổ, hỗ trợ thay băng cơ bản, tập vật lý trị liệu nhẹ theo chỉ định bác sĩ.',
           600000.00, 6, 'Bệnh nhân mới xuất viện sau phẫu thuật', 25, 1
    UNION ALL
    SELECT 'Chăm sóc người bệnh tai biến / đột quỵ', 'Chăm sóc sau phẫu thuật',
           'Xoay trở chống loét, hỗ trợ ăn qua sonde hoặc đút ăn, tập phục hồi chức năng cơ bản.',
           750000.00, 8, 'Bệnh nhân sau tai biến mạch máu não', 25, 1
    UNION ALL
    SELECT 'Trông nom ca đêm tại nhà', 'Trông nom ca đêm',
           'Trực đêm theo dõi giấc ngủ, hỗ trợ đi vệ sinh ban đêm và xử lý kịp thời các tình huống khẩn cấp.',
           680000.00, 10, 'Người cao tuổi mất ngủ, hay đi lại ban đêm', 20, 1
    UNION ALL
    SELECT 'Trông nom ca đêm bệnh nhân nặng', 'Trông nom ca đêm',
           'Theo dõi liên tục suốt đêm cho bệnh nhân cần chăm sóc đặc biệt hoặc sau phẫu thuật.',
           820000.00, 12, 'Bệnh nhân cần theo dõi sát vào ban đêm', 25, 1
    UNION ALL
    SELECT 'Tập vật lý trị liệu tại nhà', 'Phục hồi chức năng',
           'Hướng dẫn bài tập phục hồi vận động khớp, cơ bắp và thăng bằng cho người cao tuổi.',
           350000.00, 2, 'Người cao tuổi thoái hóa khớp, sau chấn thương', 20, 1
    UNION ALL
    SELECT 'Phục hồi chức năng sau chấn thương', 'Phục hồi chức năng',
           'Bài tập chuyên sâu phục hồi khả năng đi lại, cầm nắm và sinh hoạt độc lập.',
           540000.00, 4, 'Người cao tuổi sau gãy xương, thay khớp', 20, 1
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM Services LIMIT 1);

-- 4. Caregivers (Thông tin chuyên môn, giới tính, tuổi, loại hợp đồng, địa chỉ)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 29, 'Điều dưỡng đa khoa, tận tâm chăm sóc người cao tuổi tại nhà và đồng hành đi khám.', 5, 'CCHN-DD-2026-001', '2030-12-31', 'LABOR_CONTRACT', 'Quận Hoàn Kiếm, TP. Hà Nội', 21.0285110, 105.8544440, 1, 4.95, 24
FROM Users WHERE phone = '0901000003';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 34, 'Kỹ thuật viên vật lý trị liệu, chuyên chăm sóc phục hồi sau phẫu thuật và tai biến.', 7, 'CCHN-VLTL-2026-002', '2029-06-30', 'LABOR_CONTRACT', 'Quận Ba Đình, TP. Hà Nội', 21.0341350, 105.8371950, 1, 4.90, 18
FROM Users WHERE phone = '0901000006';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 31, 'Điều dưỡng viên giàu kinh nghiệm đồng hành khám bệnh và chăm sóc sinh hoạt hàng ngày.', 4, 'CCHN-DD-2026-003', '2031-03-15', 'COLLABORATOR_CONTRACT', 'Quận Đống Đa, TP. Hà Nội', 21.0180720, 105.8299490, 1, 4.85, 15
FROM Users WHERE phone = '0901000007';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 38, 'Chuyên viên chăm sóc ca đêm và hỗ trợ bệnh nhân sau tai biến, sức khỏe tốt, cẩn thận.', 8, 'CCHN-DD-2026-004', '2030-09-20', 'LABOR_CONTRACT', 'Quận Hai Bà Trưng, TP. Hà Nội', 21.0090570, 105.8607510, 1, 4.92, 31
FROM Users WHERE phone = '0901000008';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 27, 'Nhân viên chăm sóc trẻ trung, nhiệt tình, giao tiếp tốt với người lớn tuổi.', 3, 'CCHN-CS-2026-005', '2029-11-30', 'COLLABORATOR_CONTRACT', 'Quận Cầu Giấy, TP. Hà Nội', 21.0362370, 105.7905830, 1, 4.80, 11
FROM Users WHERE phone = '0901000009';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 40, 'Điều dưỡng viên nhiều năm kinh nghiệm chăm sóc tại nhà (đang tạm khóa).', 9, 'CCHN-DD-2026-008', '2028-08-10', 'LABOR_CONTRACT', 'Quận Long Biên, TP. Hà Nội', 21.0450000, 105.8900000, 0, 4.50, 7
FROM Users WHERE phone = '0901000016';

-- 4b. CaregiverCertificates (Chứng chỉ hành nghề kèm ngày hết hạn riêng)
INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2030-12-31'
FROM Users WHERE phone = '0901000003'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://placehold.co/800x600/png?text=Chung+Chi+So+Cuu', '2028-06-30'
FROM Users WHERE phone = '0901000003';

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2029-06-30'
FROM Users WHERE phone = '0901000006'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2031-03-15'
FROM Users WHERE phone = '0901000007'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2030-09-20'
FROM Users WHERE phone = '0901000008'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://placehold.co/800x600/png?text=Chung+Chi+Cham+Soc', '2029-11-30'
FROM Users WHERE phone = '0901000009'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2028-08-10'
FROM Users WHERE phone = '0901000016'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

-- 5. CaregiverServices
INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc tại nhà', 'Đồng hành khám bệnh')
WHERE u.phone IN ('0901000003', '0901000007', '0901000009');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc sau phẫu thuật', 'Phục hồi chức năng')
WHERE u.phone IN ('0901000006', '0901000016');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Trông nom ca đêm', 'Chăm sóc sau phẫu thuật')
WHERE u.phone = '0901000008';

-- 6. CareRecipients
INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT u.user_id, NULL, 0, 'NONE', 'Ông Nguyễn Văn An', '1950-05-15', 'MALE', 'Cao huyết áp, Tiểu đường nhẹ', 'Không', '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', 21.0246000, 105.8565000, '0901000005'
FROM Users u WHERE u.phone = '0901000005'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.elderly_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Bà Trần Thị Bình', '1948-09-20', 'FEMALE', 'Thoái hóa khớp gối', 'Hải sản', '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', 21.0315000, 105.8142000, '0901000004'
FROM Users u WHERE u.phone = '0901000004'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT u.user_id, NULL, 0, 'NONE', 'Bà Lê Thị Hoa', '1952-03-10', 'FEMALE', 'Tim mạch nhẹ', 'Phấn hoa', '78 Láng Hạ, Quận Đống Đa, TP. Hà Nội', 21.0155000, 105.8125000, '0901000014'
FROM Users u WHERE u.phone = '0901000014'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.elderly_user_id = u.user_id);

-- 7. Bookings (đủ các trạng thái: WAIT_CAREGIVER_ACCEPT, ACCEPTED, IN_PROGRESS, COMPLETED, CANCELLED)
-- Chờ nhận ca
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_type = 'Đồng hành khám bệnh'
WHERE u.phone = '0901000004' LIMIT 1;

-- Đã nhận ca (ACCEPTED) & Đang thực hiện (IN_PROGRESS)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 4 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà' JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000014' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PROG-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 3 HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

-- Hoàn thành (COMPLETED) + Reviews
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-DONE-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5, 'Điều dưỡng Mai rất tận tâm, chu đáo và đúng giờ.'
FROM Bookings b WHERE b.booking_code = 'CN-DONE-001'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

-- 8. Xử lý sự cố thanh toán & Đơn PAY_NOW + PAID + CANCELLED (/staff/incidents)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PAY-INC-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Payments (booking_id, payer_user_id, gateway_txn_ref, amount, channel, status, paid_at)
SELECT b.booking_id, b.payer_user_id, 'PAYLATER-PEND-9002', b.total_amount, 'CASH', 'PENDING', NULL
FROM Bookings b WHERE b.booking_code = 'CN-PAY-INC-001'
  AND NOT EXISTS (SELECT 1 FROM Payments p WHERE p.booking_id = b.booking_id);

INSERT IGNORE INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status, assigned_staff_id, staff_reply, resolved_at)
SELECT b.booking_id, b.creator_user_id, 'PAYMENT_OVERDUE',
       'Đơn CN-PAY-INC-001 đã hoàn thành ca nhưng quá hạn thanh toán sau 2 giờ.',
       'OPEN', st.user_id, NULL, NULL
FROM Bookings b JOIN Users st ON st.phone = '0901000002'
WHERE b.booking_code = 'CN-PAY-INC-001'
  AND NOT EXISTS (SELECT 1 FROM SupportTickets t WHERE t.booking_id = b.booking_id AND t.ticket_type = 'PAYMENT_OVERDUE');

-- Đơn đã thanh toán trước (PAY_NOW + PAID) nhưng bị hủy (CANCELLED) cho /staff/incidents
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-CANC-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'CANCELLED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_type = 'Chăm sóc tại nhà'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-CANC-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'CANCELLED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_type = 'Trông nom ca đêm' JOIN Users cg ON cg.phone = '0901000008'
WHERE u.phone = '0901000014' LIMIT 1;

-- 8. Sample Completed Bookings & Reviews (Dữ liệu mẫu Báo cáo & Đánh giá)
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT
    'CN-REV-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id,
    cg.user_id, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
    DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
    cr.address, cr.lat, cr.lng,
    s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u
JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id
JOIN Services s ON s.is_active = 1
JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000004'
LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT
    'CN-REV-002', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id,
    cg.user_id, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL s.duration_hours HOUR),
    DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL s.duration_hours HOUR),
    cr.address, cr.lat, cr.lng,
    s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u
JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id
JOIN Services s ON s.is_active = 1
JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000005'
LIMIT 1;

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 2,
       'Điều dưỡng đến trễ khoảng 20 phút so với giờ hẹn, tuy nhiên thái độ chăm sóc vẫn nhẹ nhàng.'
FROM Bookings b
WHERE b.booking_code = 'CN-REV-001' AND b.caregiver_id IS NOT NULL;

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, staff_reply, replied_by_staff_id, replied_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       'Chăm sóc rất chu đáo, hướng dẫn tập vận động nhẹ nhàng, gia đình rất hài lòng.',
       'AnTâmCare cảm ơn gia đình đã tin tưởng và gửi đánh giá tích cực!',
       stf.user_id, NOW()
FROM Bookings b
JOIN Users stf ON stf.phone = '0901000002'
WHERE b.booking_code = 'CN-REV-002' AND b.caregiver_id IS NOT NULL;
