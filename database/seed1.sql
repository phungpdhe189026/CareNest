/* CareNest (AnTâmCare) - Realistic Sample Seed Data (seed1.sql)
   Password for all sample accounts: AnTam2026 */

USE carenest;

-- 1. SystemRules
INSERT IGNORE INTO SystemRules (rule_key, rule_value, description) VALUES
('LATE_CANCEL_HOURS', '12', 'Số giờ tối thiểu trước ca để hủy không bị phạt'),
('DEFAULT_LATE_CANCEL_FEE_PCT', '20', 'Phí hủy muộn mặc định (%)'),
('MAX_LATE_CANCEL_LOCK', '3', 'Số lần hủy muộn tối đa trước khi khóa thanh toán sau'),
('CAREGIVER_SEARCH_RADIUS_KM', '15', 'Bán kính tìm kiếm Caregiver phù hợp (km)'),
('PAY_LATER_DEADLINE_HOURS', '2', 'Hạn thanh toán sau khi hoàn thành ca (giờ)'),
('CAREGIVER_SUSPEND_THRESHOLD', '2', 'Số lần vi phạm của điều dưỡng dẫn tới tạm đình chỉ nhận đơn'),
('CAREGIVER_SUSPEND_DAYS', '7', 'Số ngày tạm đình chỉ nhận đơn khi chạm ngưỡng vi phạm'),
('CAREGIVER_BLOCK_THRESHOLD', '3', 'Số lần vi phạm của điều dưỡng dẫn tới khóa tài khoản vĩnh viễn');

-- 2. Users (MANAGER, STAFF, FAMILY, ELDERLY, CAREGIVER, ADMIN)
INSERT IGNORE INTO Users (phone, email, password_hash, full_name, role, status, easy_mode) VALUES
-- Quản lý & Điều phối
('0901000001', 'manager@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Quản Lý Điều Hành',      'MANAGER',   'ACTIVE',  FALSE),
('0901000002', 'staff@antamcare.vn',      'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nhân Viên Điều Phối',    'STAFF',     'ACTIVE',  FALSE),
('0901000012', 'staff3@antamcare.vn',     'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Thị Thu Hà',        'STAFF',     'BLOCKED', FALSE),

-- Customers: FAMILY (6 tài khoản)
('0901000004', 'family@antamcare.vn',     'pbkdf2$65536$E52xvQrQlg2HZXyNX+qJhA==$EHpesdVGpLZu9Ty0RnxU+iP1Ix39Q/Bh8wFdvrLbk78=', 'Trần Minh Gia Đình',     'FAMILY',    'ACTIVE',  FALSE),
('0901000013', 'family2@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Quốc Huy',        'FAMILY',    'ACTIVE',  FALSE),
('0901000020', 'family3@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Thu Trang',         'FAMILY',    'ACTIVE',  FALSE),
('0901000021', 'family4@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Lê Hoàng Nam',           'FAMILY',    'ACTIVE',  FALSE),
('0901000022', 'family5@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Vũ Thị Minh Anh',        'FAMILY',    'ACTIVE',  FALSE),
('0901000023', 'family6@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Đặng Quang Minh',        'FAMILY',    'ACTIVE',  FALSE),

-- Customers: ELDERLY (5 tài khoản)
('0901000005', 'elderly@antamcare.vn',    'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ông Nguyễn Văn An',      'ELDERLY',   'ACTIVE',  TRUE),
('0901000014', 'elderly2@antamcare.vn',   'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Bà Lê Thị Hoa',          'ELDERLY',   'ACTIVE',  TRUE),
('0901000024', 'elderly3@antamcare.vn',   'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ông Hoàng Văn Bình',     'ELDERLY',   'ACTIVE',  TRUE),
('0901000025', 'elderly4@antamcare.vn',   'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Bà Ngô Thị Lan',         'ELDERLY',   'ACTIVE',  TRUE),
('0901000026', 'elderly5@antamcare.vn',   'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ông Đỗ Văn Hùng',        'ELDERLY',   'ACTIVE',  TRUE),

-- Caregivers (15 tài khoản: 11 Online (gồm 3 Caregiver mới chưa có đơn hoạt động), 2 Offline, 2 Blocked)
('0901000003', 'caregiver1@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Thị Mai',         'CAREGIVER', 'ACTIVE',  FALSE),
('0901000006', 'caregiver2@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Trần Văn Hùng',          'CAREGIVER', 'ACTIVE',  FALSE),
('0901000007', 'caregiver3@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Lê Thị Hương',           'CAREGIVER', 'ACTIVE',  FALSE),
('0901000008', 'caregiver4@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Quốc Bảo',          'CAREGIVER', 'ACTIVE',  FALSE),
('0901000009', 'caregiver5@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Võ Thị Lan Anh',         'CAREGIVER', 'ACTIVE',  FALSE),
('0901000030', 'caregiver6@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Bùi Thị Ngọc',           'CAREGIVER', 'ACTIVE',  FALSE),
('0901000031', 'caregiver7@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Đinh Văn Tuấn',          'CAREGIVER', 'ACTIVE',  FALSE),
('0901000032', 'caregiver9@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Thị Thanh',       'CAREGIVER', 'ACTIVE',  FALSE),
('0901000033', 'caregiver10@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Trịnh Văn Phong',        'CAREGIVER', 'ACTIVE',  FALSE),
('0901000034', 'caregiver11@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Lý Thị Hằng',            'CAREGIVER', 'ACTIVE',  FALSE),
('0901000016', 'caregiver8@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Hoàng Văn Đức',          'CAREGIVER', 'BLOCKED', FALSE),
('0901000035', 'caregiver12@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ngô Văn Kiên',           'CAREGIVER', 'BLOCKED', FALSE),
('0901000036', 'caregiver13@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phạm Thị Minh Châu',     'CAREGIVER', 'ACTIVE',  FALSE),
('0901000037', 'caregiver14@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Đặng Quang Hải',         'CAREGIVER', 'ACTIVE',  FALSE),
('0901000038', 'caregiver15@antamcare.vn','pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Vũ Thị Thu Thảo',        'CAREGIVER', 'ACTIVE',  FALSE);

-- Admin mẫu chỉ dùng khi phát triển. Giữ nguyên Admin đã tạo riêng nếu có.
INSERT IGNORE INTO Users (phone, email, password_hash, full_name, role, status, easy_mode)
SELECT '0901000000', 'admin@antamcare.vn', 'pbkdf2$65536$9cPeFdQSGFIN57TWN7/rEg==$VsGWDLEgLe0gM1nnap9Sgr4y7N9QdYJxgoCHqvMixIs=', 'Quản Trị Hệ Thống', 'ADMIN', 'ACTIVE', FALSE
WHERE NOT EXISTS (SELECT 1 FROM Users WHERE role = 'ADMIN');

-- Điểm mẫu trị giá 50.000đ mỗi khách (250 điểm theo cấu hình mặc định).
-- Chỉ khởi tạo số dư trống, không cấp lại cho khách đã dùng hết điểm.
-- Chọn trước các mã khách hàng rồi cập nhật theo khóa chính khi bật Safe Updates.
UPDATE (
    SELECT DISTINCT user_id FROM Users
    WHERE role IN ('FAMILY', 'ELDERLY') AND loyalty_points = 0
) AS customers
STRAIGHT_JOIN Users u ON u.user_id = customers.user_id
JOIN SystemRules step_rule ON step_rule.rule_key = 'LOYALTY_REDEEM_STEP'
JOIN SystemRules value_rule ON value_rule.rule_key = 'LOYALTY_REDEEM_VALUE'
SET u.loyalty_points = (50000 DIV value_rule.rule_value) * step_rule.rule_value
WHERE u.role IN ('FAMILY', 'ELDERLY')
  AND u.loyalty_points = 0
  AND value_rule.rule_value > 0 AND MOD(50000, value_rule.rule_value) = 0
  AND NOT EXISTS (SELECT 1 FROM LoyaltyTransactions t WHERE t.user_id = u.user_id);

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

-- 4. Caregivers (Thông tin chuyên môn, địa chỉ Hà Nội, trạng thái Online/Offline/Blocked)
-- Online + đang thực hiện đơn (IN_PROGRESS)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 29, 'Điều dưỡng đa khoa, tận tâm chăm sóc người cao tuổi tại nhà và đồng hành đi khám.', 5, 'CCHN-DD-2026-001', '2030-12-31', 'LABOR_CONTRACT', 'Quận Hoàn Kiếm, TP. Hà Nội', 21.0285110, 105.8544440, 1, 4.95, 24
FROM Users WHERE phone = '0901000003';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 34, 'Kỹ thuật viên vật lý trị liệu, chuyên chăm sóc phục hồi sau phẫu thuật và tai biến.', 7, 'CCHN-VLTL-2026-002', '2029-06-30', 'LABOR_CONTRACT', 'Quận Ba Đình, TP. Hà Nội', 21.0341350, 105.8371950, 1, 4.90, 18
FROM Users WHERE phone = '0901000006';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 33, 'Điều dưỡng viên chuyên chăm sóc bệnh nhân sau phẫu thuật và theo dõi dinh dưỡng.', 6, 'CCHN-DD-2026-006', '2030-05-20', 'LABOR_CONTRACT', 'Quận Tây Hồ, TP. Hà Nội', 21.0667000, 105.8180000, 1, 4.88, 16
FROM Users WHERE phone = '0901000030';

-- Online + đang có đơn sắp tới (ACCEPTED)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 31, 'Điều dưỡng viên giàu kinh nghiệm đồng hành khám bệnh và chăm sóc sinh hoạt hàng ngày.', 4, 'CCHN-DD-2026-003', '2031-03-15', 'COLLABORATOR_CONTRACT', 'Quận Đống Đa, TP. Hà Nội', 21.0180720, 105.8299490, 1, 4.85, 15
FROM Users WHERE phone = '0901000007';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 38, 'Chuyên viên chăm sóc ca đêm và hỗ trợ bệnh nhân sau tai biến, sức khỏe tốt, cẩn thận.', 8, 'CCHN-DD-2026-004', '2030-09-20', 'LABOR_CONTRACT', 'Quận Hai Bà Trưng, TP. Hà Nội', 21.0090570, 105.8607510, 1, 4.92, 31
FROM Users WHERE phone = '0901000008';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 30, 'Kỹ thuật viên phục hồi chức năng, hỗ trợ tập vận động và đồng hành đi khám.', 5, 'CCHN-VLTL-2026-007', '2030-01-15', 'COLLABORATOR_CONTRACT', 'Quận Thanh Xuân, TP. Hà Nội', 20.9938000, 105.8115000, 1, 4.82, 12
FROM Users WHERE phone = '0901000031';

-- Online + đang rảnh (chưa có đơn active/upcoming)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 27, 'Nhân viên chăm sóc trẻ trung, nhiệt tình, giao tiếp tốt với người lớn tuổi.', 3, 'CCHN-CS-2026-005', '2029-11-30', 'COLLABORATOR_CONTRACT', 'Quận Cầu Giấy, TP. Hà Nội', 21.0362370, 105.7905830, 1, 4.80, 11
FROM Users WHERE phone = '0901000009';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 35, 'Điều dưỡng viên nhiều năm kinh nghiệm chăm sóc toàn diện và trông nom ca đêm.', 8, 'CCHN-DD-2026-009', '2031-08-01', 'LABOR_CONTRACT', 'Quận Hà Đông, TP. Hà Nội', 20.9718000, 105.7788000, 1, 4.94, 22
FROM Users WHERE phone = '0901000032';

-- Offline (ACTIVE nhưng tạm tắt nhận đơn: is_available = 0)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 36, 'Điều dưỡng viên chuyên ca đêm và chăm sóc bệnh nhân nặng (hiện đang nghỉ phép).', 7, 'CCHN-DD-2026-010', '2029-12-31', 'LABOR_CONTRACT', 'Quận Hoàng Mai, TP. Hà Nội', 20.9742000, 105.8548000, 0, 4.75, 14
FROM Users WHERE phone = '0901000033';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 28, 'Chuyên viên chăm sóc sinh hoạt và dinh dưỡng tại nhà (tạm ngưng nhận ca).', 4, 'CCHN-CS-2026-011', '2030-04-30', 'COLLABORATOR_CONTRACT', 'Quận Nam Từ Liêm, TP. Hà Nội', 21.0165000, 105.7640000, 0, 4.70, 9
FROM Users WHERE phone = '0901000034';

-- Blocked (BLOCKED, is_available = 0)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 40, 'Điều dưỡng viên nhiều năm kinh nghiệm chăm sóc tại nhà (đang tạm khóa).', 9, 'CCHN-DD-2026-008', '2028-08-10', 'LABOR_CONTRACT', 'Quận Long Biên, TP. Hà Nội', 21.0450000, 105.8900000, 0, 4.50, 7
FROM Users WHERE phone = '0901000016';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 32, 'Nhân viên chăm sóc tại nhà (tài khoản bị khóa do vi phạm quy định).', 3, 'CCHN-CS-2026-012', '2028-03-15', 'COLLABORATOR_CONTRACT', 'Quận Bắc Từ Liêm, TP. Hà Nội', 21.0695000, 105.7630000, 0, 3.80, 5
FROM Users WHERE phone = '0901000035';

-- Online sẵn sàng nhận đơn ngay (chưa có đơn hoạt động nào)
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 29, 'Điều dưỡng viên đa khoa, tận tâm hỗ trợ chăm sóc tại nhà và đồng hành khám bệnh.', 5, 'CCHN-DD-2026-013', '2030-06-30', 'LABOR_CONTRACT', 'Quận Cầu Giấy, TP. Hà Nội', 21.0155000, 105.7995000, 1, 4.90, 12
FROM Users WHERE phone = '0901000036';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'MALE', 34, 'Kỹ thuật viên phục hồi chức năng & chăm sóc sau phẫu thuật, sẵn sàng nhận ca ngay.', 6, 'CCHN-PH-2026-014', '2030-09-15', 'LABOR_CONTRACT', 'Quận Đống Đa, TP. Hà Nội', 21.0180000, 105.8290000, 1, 4.85, 8
FROM Users WHERE phone = '0901000037';

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 26, 'Chuyên viên chăm sóc mới gia nhập, hỗ trợ sinh hoạt tại nhà và trông nom ca đêm.', 2, 'CCHN-CS-2026-015', '2031-01-20', 'COLLABORATOR_CONTRACT', 'Quận Hai Bà Trưng, TP. Hà Nội', 21.0075000, 105.8520000, 1, 0.00, 0
FROM Users WHERE phone = '0901000038';

-- 4b. CaregiverCertificates (Chứng chỉ hành nghề)
INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', '2030-12-31'
FROM Users WHERE phone = '0901000003'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id);

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT user_id, 'https://placehold.co/800x600/png?text=Chung+Chi+So+Cuu', '2028-06-30'
FROM Users WHERE phone = '0901000003'
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = Users.user_id AND cc.file_url LIKE '%Chung+Chi+So+Cuu%');

INSERT IGNORE INTO CaregiverCertificates (caregiver_id, file_url, expiry_date)
SELECT u.user_id, 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', c.license_expiry_date
FROM Users u
JOIN Caregivers c ON c.caregiver_id = u.user_id
WHERE u.phone IN ('0901000006', '0901000007', '0901000008', '0901000009', '0901000016', '0901000030', '0901000031', '0901000032', '0901000033', '0901000034', '0901000035')
  AND NOT EXISTS (SELECT 1 FROM CaregiverCertificates cc WHERE cc.caregiver_id = u.user_id);

-- 5. CaregiverServices
INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc tại nhà', 'Đồng hành khám bệnh')
WHERE u.phone IN ('0901000003', '0901000007', '0901000009', '0901000034');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc sau phẫu thuật', 'Phục hồi chức năng')
WHERE u.phone IN ('0901000006', '0901000016', '0901000030', '0901000031');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Trông nom ca đêm', 'Chăm sóc sau phẫu thuật')
WHERE u.phone IN ('0901000008', '0901000033');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc tại nhà', 'Trông nom ca đêm')
WHERE u.phone IN ('0901000032', '0901000035', '0901000038');

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc tại nhà', 'Đồng hành khám bệnh', 'Phục hồi chức năng')
WHERE u.phone = '0901000036';

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id FROM Users u
JOIN Services s ON s.service_type IN ('Chăm sóc sau phẫu thuật', 'Phục hồi chức năng', 'Đồng hành khám bệnh')
WHERE u.phone = '0901000037';

-- 6. CareRecipients (Địa chỉ thực tế tại các quận Hà Nội)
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

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Ông Nguyễn Văn Cường', '1946-11-02', 'MALE', 'Sau phẫu thuật thay khớp háng', 'Thuốc kháng sinh Penicillin', '25 Trần Duy Hưng, Quận Cầu Giấy, TP. Hà Nội', 21.0125000, 105.7985000, '0901000013'
FROM Users u WHERE u.phone = '0901000013'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Bà Phạm Thị Dung', '1949-07-18', 'FEMALE', 'Tiểu đường tuýp 2, mất ngủ', 'Không', '112 Xuân Diệu, Quận Tây Hồ, TP. Hà Nội', 21.0635000, 105.8240000, '0901000020'
FROM Users u WHERE u.phone = '0901000020'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Ông Lê Văn Khải', '1945-01-25', 'MALE', 'Phục hồi sau tai biến nhẹ', 'Đậu phộng', '88 Nguyễn Trãi, Quận Thanh Xuân, TP. Hà Nội', 20.9960000, 105.8145000, '0901000021'
FROM Users u WHERE u.phone = '0901000021'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Bà Vũ Thị Tâm', '1951-12-05', 'FEMALE', 'Suy giãn tĩnh mạch, huyết áp thấp', 'Không', '340 Bạch Mai, Quận Hai Bà Trưng, TP. Hà Nội', 20.9995000, 105.8515000, '0901000022'
FROM Users u WHERE u.phone = '0901000022'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT NULL, u.user_id, 1, 'APPROVED', 'Ông Đặng Văn Sơn', '1947-04-12', 'MALE', 'Viêm phế quản mạn tính', 'Bụi mịn', '150 Quang Trung, Quận Hà Đông, TP. Hà Nội', 20.9702000, 105.7755000, '0901000023'
FROM Users u WHERE u.phone = '0901000023'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.guardian_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT u.user_id, NULL, 0, 'NONE', 'Ông Hoàng Văn Bình', '1953-08-30', 'MALE', 'Đau lưng mạn tính', 'Không', '210 Giải Phóng, Quận Hoàng Mai, TP. Hà Nội', 20.9765000, 105.8415000, '0901000024'
FROM Users u WHERE u.phone = '0901000024'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.elderly_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT u.user_id, NULL, 0, 'NONE', 'Bà Ngô Thị Lan', '1950-10-14', 'FEMALE', 'Loãng xương, hay quên nhẹ', 'Sữa bò', '65 Nguyễn Văn Cừ, Quận Long Biên, TP. Hà Nội', 21.0468000, 105.8755000, '0901000025'
FROM Users u WHERE u.phone = '0901000025'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.elderly_user_id = u.user_id);

INSERT IGNORE INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, link_status, full_name, dob, gender, chronic_conditions, allergies, address, lat, lng, home_phone)
SELECT u.user_id, NULL, 0, 'NONE', 'Ông Đỗ Văn Hùng', '1948-06-22', 'MALE', 'Cao huyết áp', 'Không', '18 Lê Đức Thọ, Quận Nam Từ Liêm, TP. Hà Nội', 21.0235000, 105.7685000, '0901000026'
FROM Users u WHERE u.phone = '0901000026'
  AND NOT EXISTS (SELECT 1 FROM CareRecipients cr WHERE cr.elderly_user_id = u.user_id);

-- 7. Bookings (Đa dạng trạng thái, từ nhiều Customer khác nhau, KHÔNG chồng chéo lịch của cùng 1 Caregiver)

-- 7a. WAIT_CAREGIVER_ACCEPT (5 đơn chờ nhận ca - caregiver_id = NULL)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 1 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Tập vật lý trị liệu tại nhà'
WHERE u.phone = '0901000013' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-004', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL (1 + s.duration_hours) HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc ăn uống & dinh dưỡng tại nhà'
WHERE u.phone = '0901000020' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-FUT-005', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 5 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc toàn diện tại nhà'
WHERE u.phone = '0901000026' LIMIT 1;

-- 7b. IN_PROGRESS (3 đơn đang thực hiện - thuộc 3 Caregiver Online khác nhau)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PROG-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PROG-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Phục hồi chức năng sau chấn thương' JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000021' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PROG-003', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc phục hồi sau phẫu thuật' JOIN Users cg ON cg.phone = '0901000030'
WHERE u.phone = '0901000020' LIMIT 1;

-- 7c. ACCEPTED (5 đơn đã nhận ca trong tương lai - không trùng lịch với IN_PROGRESS hay với nhau)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 4 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000014' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 6 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh' JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000022' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Trông nom ca đêm tại nhà' JOIN Users cg ON cg.phone = '0901000008'
WHERE u.phone = '0901000023' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-004', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Tập vật lý trị liệu tại nhà' JOIN Users cg ON cg.phone = '0901000031'
WHERE u.phone = '0901000024' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-ACC-005', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'ACCEPTED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000025' LIMIT 1;

-- 7d. COMPLETED (6 đơn hoàn thành trong quá khứ) + Reviews
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-DONE-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL s.duration_hours HOUR),
       DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-REV-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL s.duration_hours HOUR),
       DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-REV-002', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Tập vật lý trị liệu tại nhà' JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-DONE-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL s.duration_hours HOUR),
       DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc toàn diện tại nhà' JOIN Users cg ON cg.phone = '0901000032'
WHERE u.phone = '0901000022' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-DONE-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 10 DAY), INTERVAL s.duration_hours HOUR),
       DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 10 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Trông nom ca đêm tại nhà' JOIN Users cg ON cg.phone = '0901000033'
WHERE u.phone = '0901000024' LIMIT 1;

-- Reviews cho các đơn COMPLETED
INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5, 'Điều dưỡng Mai rất tận tâm, chu đáo và đúng giờ.'
FROM Bookings b WHERE b.booking_code = 'CN-DONE-001'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 2,
       'Điều dưỡng đến trễ khoảng 20 phút so với giờ hẹn, tuy nhiên thái độ chăm sóc vẫn nhẹ nhàng.'
FROM Bookings b WHERE b.booking_code = 'CN-REV-001' AND b.caregiver_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, staff_reply, replied_by_staff_id, replied_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       'Chăm sóc rất chu đáo, hướng dẫn tập vận động nhẹ nhàng, gia đình rất hài lòng.',
       'AnTâmCare cảm ơn gia đình đã tin tưởng và gửi đánh giá tích cực!',
       stf.user_id, NOW()
FROM Bookings b
JOIN Users stf ON stf.phone = '0901000002'
WHERE b.booking_code = 'CN-REV-002' AND b.caregiver_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5, 'Chị Thanh làm việc rất chuyên nghiệp, mẹ tôi rất quý.'
FROM Bookings b WHERE b.booking_code = 'CN-DONE-002' AND b.caregiver_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

-- 8. Xử lý sự cố thanh toán & Đơn CANCELLED (/staff/incidents)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-PAY-INC-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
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

-- Đơn đã thanh toán trước (PAY_NOW + PAID) hoặc PAY_LATER nhưng bị hủy (CANCELLED)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-CANC-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'CANCELLED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-CANC-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_NOW', 'PAID', 'CANCELLED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Trông nom ca đêm tại nhà' JOIN Users cg ON cg.phone = '0901000008'
WHERE u.phone = '0901000014' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-CANC-004', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL s.duration_hours HOUR),
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'CANCELLED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh'
WHERE u.phone = '0901000023' LIMIT 1;

-- 9. Lịch sử vi phạm mẫu của Caregiver (CaregiverViolations)
INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, b.booking_id, NULL, 'NO_SHOW', 'WARNING', NULL,
       'Bỏ ca đột xuất không báo trước khi khách đã thanh toán.',
       stf.user_id, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM Users cg
JOIN Users stf ON stf.phone = '0901000002'
LEFT JOIN Bookings b ON b.booking_code = 'CN-CANC-003'
WHERE cg.phone = '0901000008'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'NO_SHOW');

UPDATE Caregivers c
JOIN Users u ON u.user_id = c.caregiver_id
SET c.violation_count = (SELECT COUNT(*) FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE')
WHERE u.phone = '0901000008';

INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, NULL, NULL, 'LATE_CANCEL', 'WARNING', NULL,
       'Hủy ca sát giờ trước ca dưới 12 giờ.',
       stf.user_id, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 4 DAY)
FROM Users cg
JOIN Users stf ON stf.phone = '0901000002'
WHERE cg.phone = '0901000031'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'LATE_CANCEL');

INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, NULL, NULL, 'FAKE_EVV', 'TEMP_SUSPEND', DATE_ADD(NOW(), INTERVAL 7 DAY),
       'Xác minh khách hàng phản ánh Check-in ngoài vị trí thực tế — tạm đình chỉ nhận ca 7 ngày.',
       stf.user_id, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM Users cg
JOIN Users stf ON stf.phone = '0901000002'
WHERE cg.phone = '0901000031'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'FAKE_EVV');

UPDATE Caregivers c
JOIN Users u ON u.user_id = c.caregiver_id
SET c.violation_count = (SELECT COUNT(*) FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE'),
    c.suspended_until = DATE_ADD(NOW(), INTERVAL 7 DAY),
    c.is_online = 0
WHERE u.phone = '0901000031';
