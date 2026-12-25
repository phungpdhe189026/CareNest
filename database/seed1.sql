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

-- ============================================================================
-- 7. BỘ DỮ LIỆU DEMO THUYẾT TRÌNH — SÁNG 26/12/2026 LÚC 07:30
-- Đã loại bỏ toàn bộ dữ liệu cũ bị trùng/lệch; chỉ giữ đúng các case chuẩn cho 7 màn hình.
-- ============================================================================

-- 7a. Bật Online cho 5 Caregiver rảnh (để KPI "Đang bật nhận đơn" & modal Điều phối có ứng viên Online)
UPDATE Caregivers c
JOIN Users u ON u.user_id = c.caregiver_id
SET c.is_online = 1, c.is_available = 1
WHERE u.phone IN ('0901000009', '0901000032', '0901000036', '0901000037', '0901000038');

-- 7b. ĐƠN CHƯA CÓ NGƯỜI (/staff/dispatch -> Tab "Chưa có người")
-- 3 đơn Đặt trước (SCHEDULED - WAIT_CAREGIVER_ACCEPT) + 1 đơn Đặt ngay (INSTANT - SEARCHING_CAREGIVER)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-WAIT-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       '2026-12-26 10:00:00', '2026-12-26 14:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-2612-WAIT-02', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       '2026-12-27 08:00:00', '2026-12-27 12:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-WAIT-03', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       '2026-12-26 13:30:00', '2026-12-26 15:30:00',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Tập vật lý trị liệu tại nhà'
WHERE u.phone = '0901000013' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, search_expires_at, pickup_address, pickup_lat, pickup_lng, total_amount, payment_method, payment_status, booking_status)
SELECT 'CN-2612-INST-01', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       '2026-12-26 07:25:00', '2026-12-26 11:25:00', '2026-12-26 09:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, 'PAY_LATER', 'UNPAID', 'SEARCHING_CAREGIVER'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà'
WHERE u.phone = '0901000020' LIMIT 1;

-- 7c. ĐƠN ĐÃ CÓ NGƯỜI (/staff/dispatch -> Tab "Đã có người" & /manager/shifts)
-- Case 1: Đang trong ca ĐÚNG GIỜ (06:30 - 10:30, Check-in 06:28) — ĐD Nguyễn Thị Mai (0901000003)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-PROG-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-26 06:30:00', '2026-12-26 10:30:00', '2026-12-26 06:28:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

-- Case 2: Đang trong ca VÀO TRỄ 20 PHÚT (06:00 - 10:00, Check-in 06:20) -> badge vàng "Vào trễ 20p" — ĐD Trần Văn Hùng (0901000006)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-PROG-02', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-26 06:00:00', '2026-12-26 10:00:00', '2026-12-26 06:20:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Phục hồi chức năng sau chấn thương' JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000021' LIMIT 1;

-- Case 3: Ca đêm TREO CHECK-OUT quá 1h30 lúc 07:30 (25/12 22:00 - 26/12 06:00) -> demo nút "Đóng ca quá hạn" (force_close) & badge đỏ "Treo Check-out" — ĐD Phạm Quốc Bảo (0901000008)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-STUCK-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-25 22:00:00', '2026-12-26 06:00:00', '2026-12-25 22:02:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Trông nom ca đêm tại nhà' JOIN Users cg ON cg.phone = '0901000008'
WHERE u.phone = '0901000014' LIMIT 1;

-- Case 4: Ca CONFIRMED TRỄ CHECK-IN 30 phút lúc 07:30 (07:00 - 11:00) -> badge đỏ "Trễ Check-in 30p", demo Đổi ĐD / Thu hồi — ĐD Lê Thị Hương (0901000007)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-LATE-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-26 07:00:00', '2026-12-26 11:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'CONFIRMED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000004' LIMIT 1;

-- Case 5: Ca CONFIRMED chiều nay (14:00 - 18:00, Đúng tiến độ) -> demo Đổi ĐD / Thu hồi bình thường — ĐD Bùi Thị Ngọc (0901000030)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status)
SELECT 'CN-2612-CONF-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-26 14:00:00', '2026-12-26 18:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'PAID', 'CONFIRMED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc phục hồi sau phẫu thuật' JOIN Users cg ON cg.phone = '0901000030'
WHERE u.phone = '0901000022' LIMIT 1;

-- 7d. ĐƠN HOÀN THÀNH (COMPLETED) — Phủ đủ Màn 3 (Đánh giá), Màn 6 (Khiếu nại <24h vs >24h) & Màn 1 (Báo cáo kỳ này vs kỳ trước)
-- Case 6: Hoàn thành chiều 25/12 (cách 07:30 ngày 26/12 là 13.5h < 24h), CÓ PostShiftReports, CHƯA Review & CHƯA Ticket
-- -> Tài khoản 0901000005 (Ông Nguyễn Văn An) dùng để demo Gửi đánh giá 1 lần & Báo cáo sự cố (< 24h)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-NEW-REV', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-25 14:00:00', '2026-12-25 18:00:00', '2026-12-25 13:58:00', '2026-12-25 18:02:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000036'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend, submitted_at)
SELECT b.booking_id, b.caregiver_id, 124, 78, 74, 36.6, 'Không có sự cố bất thường',
       'Ông ăn uống tốt, uống thuốc huyết áp đúng giờ, tinh thần thoải mái, đi lại nhẹ nhàng trong nhà.', 0, '2026-12-25 18:00:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-NEW-REV'
  AND NOT EXISTS (SELECT 1 FROM PostShiftReports r WHERE r.booking_id = b.booking_id);

-- Case 7: Hoàn thành 22/12 (> 24h) cho 0901000005 — ĐÃ có Review 5★ + Staff phản hồi -> chứng minh ẩn nút Báo cáo sự cố (>24h) & chỉ đọc Review
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-DONE-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-22 08:00:00', '2026-12-22 12:00:00', '2026-12-22 07:55:00', '2026-12-22 12:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

-- Các đơn COMPLETED khác trong tháng 12/2026 (ngày 18, 20, 23, 24/12) cho Báo cáo & Đánh giá Staff
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-DONE-02', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-24 08:00:00', '2026-12-24 12:00:00', '2026-12-24 08:22:00', '2026-12-24 12:05:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc sinh hoạt tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-DONE-03', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-23 09:00:00', '2026-12-23 13:00:00', '2026-12-23 09:00:00', '2026-12-23 13:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh' JOIN Users cg ON cg.phone = '0901000032'
WHERE u.phone = '0901000022' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-DONE-04', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-20 08:00:00', '2026-12-20 16:00:00', '2026-12-20 07:58:00', '2026-12-20 16:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc toàn diện tại nhà' JOIN Users cg ON cg.phone = '0901000032'
WHERE u.phone = '0901000024' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2612-DONE-05', 'INSTANT', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-12-18 13:00:00', '2026-12-18 19:00:00', '2026-12-18 13:02:00', '2026-12-18 19:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc phục hồi sau phẫu thuật' JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000021' LIMIT 1;

-- 3 đơn COMPLETED tháng 11/2026 (kỳ trước liền kề để so sánh % PoP trên /manager/reports)
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2611-PREV-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-11-24 08:00:00', '2026-11-24 16:00:00', '2026-11-24 08:00:00', '2026-11-24 16:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc toàn diện tại nhà' JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2611-PREV-02', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-11-20 08:00:00', '2026-11-20 14:00:00', '2026-11-20 08:00:00', '2026-11-20 14:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Chăm sóc phục hồi sau phẫu thuật' JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000013' LIMIT 1;

INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, checkin_time, checkout_time, checkin_method, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status)
SELECT 'CN-2611-PREV-03', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, cg.user_id,
       '2026-11-16 09:00:00', '2026-11-16 13:00:00', '2026-11-16 09:00:00', '2026-11-16 13:00:00', 'OTP_GPS',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, ROUND(s.base_price * 0.8, 2), 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh' JOIN Users cg ON cg.phone = '0901000032'
WHERE u.phone = '0901000020' LIMIT 1;

-- 7e. ĐÁNH GIÁ MẪU (/staff/reviews & /customer/review)
INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, staff_reply, replied_by_staff_id, replied_at, created_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       '[Tiêu chí: Thái độ tận tâm, nhẹ nhàng; Đúng giờ, tác phong chuyên nghiệp] Điều dưỡng Mai chăm sóc rất chu đáo, gia đình rất yên tâm.',
       'AnTâmCare cảm ơn gia đình đã tin tưởng và gửi đánh giá tích cực!',
       stf.user_id, '2026-12-22 15:00:00', '2026-12-22 13:00:00'
FROM Bookings b JOIN Users stf ON stf.phone = '0901000002'
WHERE b.booking_code = 'CN-2612-DONE-01'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, created_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 2,
       '[Tiêu chí: Cần đúng giờ hơn] Điều dưỡng đến trễ khoảng 20 phút so với giờ hẹn, tuy nhiên thái độ chăm sóc vẫn nhẹ nhàng.',
       '2026-12-24 13:15:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-DONE-02'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, created_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 3,
       '[Tiêu chí: Thái độ tận tâm, nhẹ nhàng; Cần chuẩn bị đầy đủ dụng cụ] Chăm sóc tốt nhưng cần mang thêm máy đo huyết áp dự phòng.',
       '2026-12-23 14:30:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-DONE-03'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, staff_reply, replied_by_staff_id, replied_at, created_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       '[Tiêu chí: Hoàn thành tốt công việc; Chăm sóc kỹ lưỡng, sạch sẽ] Chị Thanh làm việc rất chuyên nghiệp, ông rất quý.',
       'Cảm ơn gia đình đã đồng hành cùng AnTâmCare!',
       stf.user_id, '2026-12-20 19:00:00', '2026-12-20 17:00:00'
FROM Bookings b JOIN Users stf ON stf.phone = '0901000002'
WHERE b.booking_code = 'CN-2612-DONE-04'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, created_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       '[Tiêu chí: Kiên nhẫn với người cao tuổi; Theo dõi sức khỏe cẩn thận] Anh Hùng hướng dẫn tập phục hồi rất tận tình.',
       '2026-12-18 20:00:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-DONE-05'
  AND NOT EXISTS (SELECT 1 FROM Reviews r WHERE r.booking_id = b.booking_id);

-- 8. SỰ CỐ HOÀN TIỀN & XỬ LÝ KHIẾU NẠI (/staff/incidents?tab=tickets)
-- 1 đơn hủy đã trả tiền cần đối soát hoàn tiền
INSERT IGNORE INTO Bookings (booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id, caregiver_id, start_time, end_time, pickup_address, pickup_lat, pickup_lng, total_amount, gateway_paid, payment_method, payment_status, booking_status, cancel_reason, cancelled_at)
SELECT 'CN-2612-REF-01', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id, s.service_id, NULL,
       '2026-12-24 09:00:00', '2026-12-24 13:00:00',
       cr.address, cr.lat, cr.lng, s.base_price, s.base_price, 'PAY_NOW', 'REFUND_REQUIRED', 'CANCELLED',
       'Khách hàng thay đổi kế hoạch đi khám', '2026-12-23 15:00:00'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Services s ON s.service_name = 'Đồng hành đi khám bệnh'
WHERE u.phone = '0901000023' LIMIT 1;

-- 2 phiếu khiếu nại CHƯA XỬ LÝ (OPEN) + 1 phiếu ĐÃ XỬ LÝ (RESOLVED)
INSERT IGNORE INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status, created_at)
SELECT b.booking_id, b.creator_user_id, 'EVV_MISMATCH',
       'Điều dưỡng báo đã đến nhưng thực tế chưa thấy tới nơi — Gia đình gọi điện mới thấy 20 phút sau mới vào nhà.',
       'OPEN', '2026-12-25 19:00:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-DONE-02'
  AND NOT EXISTS (SELECT 1 FROM SupportTickets t WHERE t.booking_id = b.booking_id AND t.ticket_type = 'EVV_MISMATCH');

INSERT IGNORE INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status, created_at)
SELECT b.booking_id, b.creator_user_id, 'SHIFT_INCIDENT',
       'Sự cố dịch vụ trong ca chăm sóc — Điều dưỡng đến trễ 20 phút chưa báo trước với gia đình.',
       'OPEN', '2026-12-26 06:45:00'
FROM Bookings b WHERE b.booking_code = 'CN-2612-PROG-02'
  AND NOT EXISTS (SELECT 1 FROM SupportTickets t WHERE t.booking_id = b.booking_id AND t.ticket_type = 'SHIFT_INCIDENT');

INSERT IGNORE INTO SupportTickets (booking_id, customer_user_id, ticket_type, description, status, assigned_staff_id, staff_reply, created_at, resolved_at)
SELECT b.booking_id, b.creator_user_id, 'SHIFT_INCIDENT',
       'Sự cố dịch vụ trong ca chăm sóc — Gia đình nhờ bổ sung ghi chú đơn thuốc sau ca.',
       'RESOLVED', stf.user_id,
       'CSKH đã liên hệ xác minh 2 bên, điều dưỡng đã bổ sung đầy đủ thông tin thuốc cho gia đình.',
       '2026-12-21 09:00:00', '2026-12-21 11:30:00'
FROM Bookings b JOIN Users stf ON stf.phone = '0901000002'
WHERE b.booking_code = 'CN-2612-DONE-04'
  AND NOT EXISTS (SELECT 1 FROM SupportTickets t WHERE t.booking_id = b.booking_id AND t.ticket_type = 'SHIFT_INCIDENT');

-- 9. LỊCH SỬ VI PHẠM & ĐÌNH CHỈ ĐIỀU DƯỠNG (CaregiverViolations)
INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, NULL, NULL, 'NO_SHOW', 'WARNING', NULL,
       'Cảnh cáo lần 1: Bỏ ca đột xuất không báo trước.',
       stf.user_id, 'ACTIVE', '2026-12-21 10:00:00'
FROM Users cg JOIN Users stf ON stf.phone = '0901000002'
WHERE cg.phone = '0901000008'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'NO_SHOW');

UPDATE Caregivers c JOIN Users u ON u.user_id = c.caregiver_id
SET c.violation_count = (SELECT COUNT(*) FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE')
WHERE u.phone = '0901000008';

INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, NULL, NULL, 'LATE_CANCEL', 'WARNING', NULL,
       'Hủy ca sát giờ trước ca dưới 12 giờ.',
       stf.user_id, 'ACTIVE', '2026-12-20 14:00:00'
FROM Users cg JOIN Users stf ON stf.phone = '0901000002'
WHERE cg.phone = '0901000031'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'LATE_CANCEL');

INSERT INTO CaregiverViolations (caregiver_id, booking_id, ticket_id, violation_type, action_taken, suspend_until, reason, handled_by_user_id, status, created_at)
SELECT cg.user_id, NULL, NULL, 'FAKE_EVV', 'TEMP_SUSPEND', '2027-01-02 07:30:00',
       'Xác minh khách hàng phản ánh Check-in ngoài vị trí thực tế — tạm đình chỉ nhận ca 7 ngày.',
       stf.user_id, 'ACTIVE', '2026-12-24 16:00:00'
FROM Users cg JOIN Users stf ON stf.phone = '0901000002'
WHERE cg.phone = '0901000031'
  AND NOT EXISTS (SELECT 1 FROM CaregiverViolations v WHERE v.caregiver_id = cg.user_id AND v.violation_type = 'FAKE_EVV');

UPDATE Caregivers c JOIN Users u ON u.user_id = c.caregiver_id
SET c.violation_count = (SELECT COUNT(*) FROM CaregiverViolations v WHERE v.caregiver_id = c.caregiver_id AND v.status = 'ACTIVE'),
    c.suspended_until = '2027-01-02 07:30:00',
    c.is_online = 0
WHERE u.phone = '0901000031';

-- 10. KHO THIẾT BỊ & DOANH THU BÁN THIẾT BỊ (/manager/reports: 2 đơn tháng 12 + 1 đơn tháng 11)
INSERT IGNORE INTO Devices (device_code, device_name, model, sale_price, status, import_date, created_by, notes)
SELECT 'DEV-00001', 'Đồng hồ sức khỏe AnTâm Watch', 'ATW-ESP32-Pro', 1450000.00, 'SOLD', '2026-11-10', m.user_id, 'Lô thiết bị đợt 1'
FROM Users m WHERE m.phone = '0901000001' LIMIT 1;

INSERT IGNORE INTO Devices (device_code, device_name, model, sale_price, status, import_date, created_by, notes)
SELECT 'DEV-00002', 'Đồng hồ sức khỏe AnTâm Watch', 'ATW-ESP32-Pro', 1450000.00, 'SOLD', '2026-11-10', m.user_id, 'Lô thiết bị đợt 1'
FROM Users m WHERE m.phone = '0901000001' LIMIT 1;

INSERT IGNORE INTO Devices (device_code, device_name, model, sale_price, status, import_date, created_by, notes)
SELECT 'DEV-00003', 'Đồng hồ sức khỏe AnTâm Watch', 'ATW-ESP32-Pro', 1450000.00, 'SOLD', '2026-11-10', m.user_id, 'Lô thiết bị đợt 1'
FROM Users m WHERE m.phone = '0901000001' LIMIT 1;

INSERT IGNORE INTO Devices (device_code, device_name, model, sale_price, status, import_date, created_by, notes)
SELECT 'DEV-00004', 'Đồng hồ sức khỏe AnTâm Watch', 'ATW-ESP32-Pro', 1450000.00, 'AVAILABLE', '2026-12-15', m.user_id, 'Sẵn sàng bán'
FROM Users m WHERE m.phone = '0901000001' LIMIT 1;

INSERT IGNORE INTO DeviceOrders (order_code, customer_id, device_id, staff_id, device_name, model, quantity, total_amount, receiver_name, receiver_phone, delivery_address, order_status, payment_method, payment_status, paid_at, created_at, delivered_at)
SELECT 'DEV-ORD-001', cust.user_id, d.device_id, stf.user_id, d.device_name, d.model, 1, 1450000.00,
       'Ông Nguyễn Văn An', '0901000005', '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội',
       'DELIVERED', 'BANK_TRANSFER', 'PAID', '2026-12-22 10:00:00', '2026-12-22 09:45:00', '2026-12-23 14:00:00'
FROM Users cust JOIN Devices d ON d.device_code = 'DEV-00001' JOIN Users stf ON stf.phone = '0901000002'
WHERE cust.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO DeviceOrders (order_code, customer_id, device_id, staff_id, device_name, model, quantity, total_amount, receiver_name, receiver_phone, delivery_address, order_status, payment_method, payment_status, paid_at, created_at, delivered_at)
SELECT 'DEV-ORD-002', cust.user_id, d.device_id, stf.user_id, d.device_name, d.model, 1, 1450000.00,
       'Bà Trần Thị Bình', '0901000004', '456 Kim Mã, Quận Ba Đình, TP. Hà Nội',
       'DELIVERED', 'COD', 'PAID', '2026-12-24 15:00:00', '2026-12-24 11:00:00', '2026-12-24 15:00:00'
FROM Users cust JOIN Devices d ON d.device_code = 'DEV-00002' JOIN Users stf ON stf.phone = '0901000002'
WHERE cust.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO DeviceOrders (order_code, customer_id, device_id, staff_id, device_name, model, quantity, total_amount, receiver_name, receiver_phone, delivery_address, order_status, payment_method, payment_status, paid_at, created_at, delivered_at)
SELECT 'DEV-ORD-003', cust.user_id, d.device_id, stf.user_id, d.device_name, d.model, 1, 1450000.00,
       'Ông Nguyễn Văn Cường', '0901000013', '25 Trần Duy Hưng, Quận Cầu Giấy, TP. Hà Nội',
       'DELIVERED', 'BANK_TRANSFER', 'PAID', '2026-11-22 10:00:00', '2026-11-22 09:30:00', '2026-11-23 16:00:00'
FROM Users cust JOIN Devices d ON d.device_code = 'DEV-00003' JOIN Users stf ON stf.phone = '0901000002'
WHERE cust.phone = '0901000013' LIMIT 1;

INSERT IGNORE INTO DeviceOrderItems (device_order_id, device_id)
SELECT o.device_order_id, o.device_id FROM DeviceOrders o
WHERE o.order_code IN ('DEV-ORD-001', 'DEV-ORD-002', 'DEV-ORD-003') AND o.device_id IS NOT NULL;
