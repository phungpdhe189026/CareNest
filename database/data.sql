-- ============================================================================
-- CareNest (AnTâmCare) - Comprehensive Sample Operational Data (data.sql)
-- Tương thích 100% với schema.sql và seed1.sql mới nhất trên nhánh main.
-- Bao gồm:
--   1. 10 Caregiver bổ sung (0901000021 -> 0901000030) đang Online
--   2. 10 Ca đang thực hiện trực tuyến (CN-LIVE-001 -> CN-LIVE-010) cho /manager/shifts
--   3. 16 Ca dữ liệu Báo cáo Vận hành (kỳ hiện tại + kỳ trước) cho /manager/reports
--   4. Báo cáo sinh hiệu sau ca (PostShiftReports: ổn định & bất thường lặp lại)
--   5. Đánh giá khách hàng kiểu ShopeeFood (Reviews: 2★ - 5★ & phản hồi CSKH)
-- ============================================================================

USE carenest;

-- ============================================================================
-- 1. THÊM 10 CAREGIVER MẪU (SĐT 0901000021 -> 0901000030, MK: AnTam2026)
-- ============================================================================
INSERT IGNORE INTO Users (phone, email, password_hash, full_name, role, status, easy_mode) VALUES
('0901000021', 'cg21@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Hoàng Thị Thu Hà',    'CAREGIVER', 'ACTIVE', FALSE),
('0901000022', 'cg22@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Ngô Đức Anh',         'CAREGIVER', 'ACTIVE', FALSE),
('0901000023', 'cg23@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Bùi Thị Ngọc Ánh',    'CAREGIVER', 'ACTIVE', FALSE),
('0901000024', 'cg24@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Đinh Văn Long',       'CAREGIVER', 'ACTIVE', FALSE),
('0901000025', 'cg25@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Phan Thị Thanh Thảo', 'CAREGIVER', 'ACTIVE', FALSE),
('0901000026', 'cg26@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Vũ Quang Huy',        'CAREGIVER', 'ACTIVE', FALSE),
('0901000027', 'cg27@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Dương Thị Mỹ Linh',   'CAREGIVER', 'ACTIVE', FALSE),
('0901000028', 'cg28@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Lý Thành Nam',        'CAREGIVER', 'ACTIVE', FALSE),
('0901000029', 'cg29@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Trịnh Thị Kim Chi',   'CAREGIVER', 'ACTIVE', FALSE),
('0901000030', 'cg30@antamcare.vn', 'pbkdf2$65536$CBnvDfnY2E9bolW+VtynPQ==$kWWK1miZgxsu4Aymyt/SKxL7+cpsNumJwuOb4c3ssMw=', 'Nguyễn Hoàng Phúc',   'CAREGIVER', 'ACTIVE', FALSE);

INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 30, 'Điều dưỡng nội khoa, chăm sóc sinh hoạt và theo dõi huyết áp người cao tuổi.', 5, 'CCHN-DD-2026-021', '2030-08-20', 'LABOR_CONTRACT', 'Quận Tây Hồ, TP. Hà Nội', 21.0686500, 105.8249100, 1, 1, 21.0686500, 105.8249100, NOW(), 4.91, 22 FROM Users WHERE phone = '0901000021';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'MALE', 35, 'Kỹ thuật viên phục hồi chức năng sau tai biến và chấn thương chỉnh hình.', 8, 'CCHN-VLTL-2026-022', '2031-05-10', 'LABOR_CONTRACT', 'Quận Long Biên, TP. Hà Nội', 21.0365100, 105.8942100, 1, 1, 21.0365100, 105.8942100, NOW(), 4.87, 16 FROM Users WHERE phone = '0901000022';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 28, 'Chuyên viên chăm sóc tại nhà, đồng hành đi khám chuyên khoa.', 4, 'CCHN-DD-2026-023', '2030-11-12', 'COLLABORATOR_CONTRACT', 'Quận Nam Từ Liêm, TP. Hà Nội', 21.0195800, 105.7644500, 1, 1, 21.0195800, 105.7644500, NOW(), 4.94, 27 FROM Users WHERE phone = '0901000023';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'MALE', 36, 'Điều dưỡng trực đêm và chăm sóc bệnh nhân sau phẫu thuật ngoại khoa.', 9, 'CCHN-DD-2026-024', '2031-07-01', 'LABOR_CONTRACT', 'Quận Hoàng Mai, TP. Hà Nội', 20.9756200, 105.8548300, 1, 1, 20.9756200, 105.8548300, NOW(), 4.89, 30 FROM Users WHERE phone = '0901000024';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 26, 'Điều dưỡng trẻ năng động, tận tình hỗ trợ vệ sinh cá nhân và dinh dưỡng.', 3, 'CCHN-CS-2026-025', '2029-12-31', 'COLLABORATOR_CONTRACT', 'Quận Bắc Từ Liêm, TP. Hà Nội', 21.0694400, 105.7634200, 1, 1, 21.0694400, 105.7634200, NOW(), 4.78, 12 FROM Users WHERE phone = '0901000025';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'MALE', 33, 'Chuyên viên vật lý trị liệu vận động khớp và phục hồi sau đột quỵ.', 6, 'CCHN-VLTL-2026-026', '2030-04-18', 'LABOR_CONTRACT', 'Quận Hà Đông, TP. Hà Nội', 20.9712800, 105.7787500, 1, 1, 20.9712800, 105.7787500, NOW(), 4.93, 21 FROM Users WHERE phone = '0901000026';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 32, 'Điều dưỡng lão khoa, giàu kinh nghiệm chăm sóc bệnh nhân sa sút trí tuệ.', 7, 'CCHN-DD-2026-027', '2031-02-28', 'LABOR_CONTRACT', 'Quận Hoàn Kiếm, TP. Hà Nội', 21.0268900, 105.8513200, 1, 1, 21.0268900, 105.8513200, NOW(), 4.96, 35 FROM Users WHERE phone = '0901000027';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'MALE', 31, 'Điều dưỡng viên đồng hành khám bệnh và hỗ trợ làm thủ tục xét nghiệm.', 5, 'CCHN-DD-2026-028', '2030-10-15', 'COLLABORATOR_CONTRACT', 'Quận Cầu Giấy, TP. Hà Nội', 21.0312100, 105.7988400, 1, 1, 21.0312100, 105.7988400, NOW(), 4.84, 14 FROM Users WHERE phone = '0901000028';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'FEMALE', 29, 'Điều dưỡng đa khoa, nhận ca chăm sóc toàn diện và trực đêm tại nhà.', 4, 'CCHN-DD-2026-029', '2031-06-30', 'COLLABORATOR_CONTRACT', 'Quận Đống Đa, TP. Hà Nội', 21.0154300, 105.8221900, 1, 1, 21.0154300, 105.8221900, NOW(), 4.86, 17 FROM Users WHERE phone = '0901000029';
INSERT IGNORE INTO Caregivers (caregiver_id, gender, age, bio, experience_years, license_number, license_expiry_date, contract_type, base_address, base_lat, base_lng, is_available, is_online, current_lat, current_lng, location_updated_at, rating_avg, total_reviews)
SELECT user_id, 'MALE', 37, 'Điều dưỡng hồi sức cấp cứu, kinh nghiệm xử lý tình huống khẩn cấp cho người cao tuổi.', 10, 'CCHN-DD-2026-030', '2032-01-01', 'LABOR_CONTRACT', 'Quận Ba Đình, TP. Hà Nội', 21.0358200, 105.8189100, 1, 1, 21.0358200, 105.8189100, NOW(), 4.97, 41 FROM Users WHERE phone = '0901000030';

INSERT IGNORE INTO CaregiverServices (caregiver_id, service_id)
SELECT u.user_id, s.service_id
FROM Users u
JOIN Services s ON s.is_active = 1
WHERE u.phone BETWEEN '0901000021' AND '0901000030';

-- ============================================================================
-- 2. 10 CA ĐANG THỰC HIỆN (IN_PROGRESS) CHO MÀN /manager/shifts & BÁO CÁO
-- ============================================================================
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-001', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 35 MINUTE), DATE_ADD(NOW(), INTERVAL 3 HOUR),
       DATE_SUB(NOW(), INTERVAL 32 MINUTE), 'OTP_GPS',
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 320000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000021'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 2),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 50 MINUTE), DATE_ADD(NOW(), INTERVAL 3 HOUR),
       DATE_SUB(NOW(), INTERVAL 30 MINUTE), 'REMOTE_APPROVE',
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       380000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000022'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-003', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 4),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 60 MINUTE), DATE_ADD(NOW(), INTERVAL 5 HOUR),
       DATE_SUB(NOW(), INTERVAL 55 MINUTE), 'OTP_GPS',
       '88 Láng Hạ, Quận Đống Đa, TP. Hà Nội', cr.lat, cr.lng,
       600000.00, 600000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000023'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-004', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 6),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 25 MINUTE), DATE_ADD(NOW(), INTERVAL 9 HOUR),
       DATE_SUB(NOW(), INTERVAL 20 MINUTE), 'GPS_AUTO_OVERRIDE',
       '15 Xuân Thủy, Quận Cầu Giấy, TP. Hà Nội', cr.lat, cr.lng,
       680000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000024'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-005', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 8),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 20 MINUTE), DATE_ADD(NOW(), INTERVAL 2 HOUR),
       DATE_SUB(NOW(), INTERVAL 18 MINUTE), 'OTP_GPS',
       '210 Minh Khai, Quận Hai Bà Trưng, TP. Hà Nội', cr.lat, cr.lng,
       350000.00, 350000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000025'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-006', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 1),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_ADD(NOW(), INTERVAL 7 HOUR),
       DATE_SUB(NOW(), INTERVAL 36 MINUTE), 'OTP_GPS',
       '92 Nguyễn Trãi, Quận Thanh Xuân, TP. Hà Nội', cr.lat, cr.lng,
       580000.00, 580000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000026'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-007', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 3),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 75 MINUTE), DATE_ADD(NOW(), INTERVAL 5 HOUR),
       DATE_SUB(NOW(), INTERVAL 70 MINUTE), 'REMOTE_APPROVE',
       '34 Lạc Long Quân, Quận Tây Hồ, TP. Hà Nội', cr.lat, cr.lng,
       520000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000027'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-008', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 5),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 90 MINUTE), DATE_ADD(NOW(), INTERVAL 6 HOUR),
       DATE_SUB(NOW(), INTERVAL 85 MINUTE), 'OTP_GPS',
       '18 Nguyễn Văn Cừ, Quận Long Biên, TP. Hà Nội', cr.lat, cr.lng,
       750000.00, 750000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000028'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-009', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 4 HOUR),
       DATE_SUB(NOW(), INTERVAL 26 MINUTE), 'GPS_AUTO_OVERRIDE',
       '50 Giải Phóng, Quận Hoàng Mai, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000029'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkin_method,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-LIVE-010', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 7),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 45 MINUTE), DATE_ADD(NOW(), INTERVAL 8 HOUR),
       DATE_SUB(NOW(), INTERVAL 42 MINUTE), 'OTP_GPS',
       '102 Quang Trung, Quận Hà Đông, TP. Hà Nội', cr.lat, cr.lng,
       820000.00, 820000.00, 0.00, 'PAY_NOW', 'PAID', 'IN_PROGRESS'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000030'
WHERE u.phone = '0901000005' LIMIT 1;

-- ============================================================================
-- 3. DỮ LIỆU BÁO CÁO VẬN HÀNH KỲ HIỆN TẠI (12 CA) & KỲ TRƯỚC (4 CA SO SÁNH PoP)
-- ============================================================================

-- Kỳ trước (20-26 ngày trước) để hiển thị % tăng trưởng kỳ trước (PoP)
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-PREV-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 25 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 25 DAY), INTERVAL 4 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 25 DAY), INTERVAL 3 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 25 DAY), INTERVAL 4 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 320000.00, 256000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-PREV-002', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 1),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 22 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 22 DAY), INTERVAL 8 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 22 DAY), INTERVAL 5 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 22 DAY), INTERVAL 8 HOUR),
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       580000.00, 580000.00, 464000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-PREV-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 4),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 20 DAY), INTERVAL 6 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 20 DAY), INTERVAL 15 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 20 DAY), INTERVAL 6 HOUR),
       '88 Láng Hạ, Quận Đống Đa, TP. Hà Nội', cr.lat, cr.lng,
       600000.00, 600000.00, 480000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000004' LIMIT 1;

-- Kỳ hiện tại (1 -> 10 ngày gần đây, rải đều để vẽ biểu đồ xu hướng đẹp)
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 9 DAY), INTERVAL 4 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 9 DAY), INTERVAL 4 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 9 DAY), INTERVAL 4 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 320000.00, 256000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-002', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 2),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 8 DAY), INTERVAL 4 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 8 DAY), INTERVAL 22 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 8 DAY), INTERVAL 4 HOUR),
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       380000.00, 380000.00, 304000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000007'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 4),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL 6 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL 6 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL 6 HOUR),
       '88 Láng Hạ, Quận Đống Đa, TP. Hà Nội', cr.lat, cr.lng,
       600000.00, 600000.00, 480000.00, 'PAY_LATER', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-004', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 6),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 6 DAY), INTERVAL 10 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 6 DAY), INTERVAL 2 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 6 DAY), INTERVAL 10 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       680000.00, 680000.00, 544000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000008'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-005', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 8),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 2 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 5 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 2 HOUR),
       '15 Xuân Thủy, Quận Cầu Giấy, TP. Hà Nội', cr.lat, cr.lng,
       350000.00, 350000.00, 280000.00, 'PAY_LATER', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000006'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-006', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 1),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL 8 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL 18 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL 8 HOUR),
       '210 Minh Khai, Quận Hai Bà Trưng, TP. Hà Nội', cr.lat, cr.lng,
       580000.00, 580000.00, 464000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000009'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-007', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 5),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 8 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 4 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 8 HOUR),
       '92 Nguyễn Trãi, Quận Thanh Xuân, TP. Hà Nội', cr.lat, cr.lng,
       750000.00, 750000.00, 600000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000021'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-008', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 3),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL 6 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL 7 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL 6 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       520000.00, 520000.00, 416000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000023'
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time, checkin_time, checkout_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-RPT-009', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 9),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 4 HOUR),
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 3 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 4 HOUR),
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       540000.00, 540000.00, 432000.00, 'PAY_NOW', 'PAID', 'COMPLETED'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000026'
WHERE u.phone = '0901000004' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status, cancel_reason, cancelled_at
)
SELECT 'CN-RPT-010', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       NULL, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL 4 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'CANCELLED', 'Gia đình dời lịch tái khám', NOW()
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status, cancel_reason, cancelled_at
)
SELECT 'CN-RPT-011', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 2),
       NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 4 HOUR),
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       380000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'CANCELLED', 'Khách hủy trước giờ hẹn', NOW()
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id
WHERE u.phone = '0901000004' LIMIT 1;

-- ============================================================================
-- 4. BÁO CÁO SINH HIỆU SAU CA (PostShiftReports: Ổn định & Cảnh báo bất thường)
-- ============================================================================
-- Các ca sinh hiệu ổn định
INSERT IGNORE INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend)
SELECT b.booking_id, b.caregiver_id, 122, 78, 74, 36.6, 'Không có', 'Người cao tuổi ăn uống tốt, tinh thần minh mẫn, đi lại nhẹ nhàng trong nhà.', 0
FROM Bookings b WHERE b.booking_code IN ('CN-RPT-001', 'CN-RPT-003', 'CN-RPT-005', 'CN-RPT-007', 'CN-RPT-009', 'CN-PREV-001', 'CN-PREV-002') AND b.caregiver_id IS NOT NULL;

-- Các ca có cảnh báo sinh hiệu bất thường (Ông Nguyễn Văn An lặp lại >= 2 ca bất thường huyết áp/nhịp tim)
INSERT IGNORE INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend)
SELECT b.booking_id, b.caregiver_id, 156, 94, 114, 37.2, 'Chóng mặt nhẹ khi đứng dậy buổi sáng', 'Huyết áp tâm thu và nhịp tim tăng cao hơn mức nền, đã cho nghỉ ngơi và báo người nhà theo dõi sát.', 1
FROM Bookings b WHERE b.booking_code IN ('CN-RPT-004', 'CN-RPT-008') AND b.caregiver_id IS NOT NULL;

INSERT IGNORE INTO PostShiftReports (booking_id, caregiver_id, systolic_bp, diastolic_bp, heart_rate, temperature, minor_incidents, health_summary, has_abnormal_trend)
SELECT b.booking_id, b.caregiver_id, 148, 90, 96, 38.0, 'Sốt nhẹ về chiều', 'Thân nhiệt 38.0°C kèm huyết áp hơi cao, đã chườm ấm và nhắc gia đình kiểm tra đơn thuốc.', 1
FROM Bookings b WHERE b.booking_code IN ('CN-RPT-002', 'CN-PREV-003') AND b.caregiver_id IS NOT NULL;

-- ============================================================================
-- 5. ĐÁNH GIÁ MẪU (Reviews: Kiểu tiêu chí ShopeeFood, có cả 5★, 4★ và <= 3★)
-- ============================================================================
INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 5,
       '[Tiêu chí: Thái độ tận tâm, nhẹ nhàng; Hoàn thành tốt công việc; Theo dõi sức khỏe cẩn thận] Điều dưỡng rất chu đáo, đo huyết áp và ghi chép đầy đủ.'
FROM Bookings b WHERE b.booking_code IN ('CN-RPT-001', 'CN-RPT-004', 'CN-RPT-007', 'CN-RPT-009', 'CN-PREV-001') AND b.caregiver_id IS NOT NULL;

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 4,
       '[Tiêu chí: Kiên nhẫn với người cao tuổi; Chăm sóc kỹ lưỡng, sạch sẽ] Hỗ trợ tập vận động tốt, ông bà rất quý.'
FROM Bookings b WHERE b.booking_code IN ('CN-RPT-003', 'CN-RPT-005', 'CN-RPT-008', 'CN-PREV-002') AND b.caregiver_id IS NOT NULL;

-- Đánh giá thấp (<= 3 sao) để test lọc phản ánh trên Báo cáo Manager & màn Staff Reviews
INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment, staff_reply, replied_by_staff_id, replied_at)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 2,
       '[Tiêu chí: Đến trễ giờ hẹn] Điều dưỡng check-in trễ hơn 20 phút khiến gia đình phải chờ khi đi khám.',
       'AnTâmCare chân thành xin lỗi gia đình và đã nhắc nhở điều dưỡng rút kinh nghiệm sâu sắc về thời gian di chuyển.',
       (SELECT user_id FROM Users WHERE phone = '0901000002' LIMIT 1), NOW()
FROM Bookings b WHERE b.booking_code = 'CN-RPT-002' AND b.caregiver_id IS NOT NULL;

INSERT IGNORE INTO Reviews (booking_id, customer_user_id, caregiver_id, rating, comment)
SELECT b.booking_id, b.creator_user_id, b.caregiver_id, 3,
       '[Tiêu chí: Đến trễ giờ hẹn; Cần giao tiếp nhẹ nhàng hơn] Đến hơi trễ 18 phút do tắc đường, công việc chăm sóc ổn.'
FROM Bookings b WHERE b.booking_code = 'CN-RPT-006' AND b.caregiver_id IS NOT NULL;


-- ============================================================================
-- 6. DỮ LIỆU MẪU ĐIỀU PHỐI CA STAFF (/staff/dispatch: Trễ 30p, Sắp vào ca, Hủy do ĐD báo sự cố)
-- ============================================================================
-- Ca 1: Đã có ĐD nhưng TRỄ 35 PHÚT CHƯA CHECK-IN
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-DISP-001', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 0),
       cg.user_id, DATE_SUB(NOW(), INTERVAL 35 MINUTE), DATE_ADD(NOW(), INTERVAL 3 HOUR),
       '123 Tràng Tiền, Quận Hoàn Kiếm, TP. Hà Nội', cr.lat, cr.lng,
       320000.00, 320000.00, 0.00, 'PAY_NOW', 'PAID', 'CONFIRMED'
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id JOIN Users cg ON cg.phone = '0901000003'
WHERE u.phone = '0901000005' LIMIT 1;

-- Ca 2: Chưa có ĐD nhận, ĐÃ TRỄ 30 PHÚT SO VỚI GIỜ HẸN
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-DISP-002', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 2),
       NULL, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 4 HOUR),
       '456 Kim Mã, Quận Ba Đình, TP. Hà Nội', cr.lat, cr.lng,
       380000.00, 0.00, 0.00, 'PAY_LATER', 'UNPAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id
WHERE u.phone = '0901000004' LIMIT 1;

-- Ca 3: SẮP VÀO CA (Còn 25 phút nữa bắt đầu mà chưa có ĐD)
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status
)
SELECT 'CN-DISP-003', 'SCHEDULED', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 4),
       NULL, DATE_ADD(NOW(), INTERVAL 25 MINUTE), DATE_ADD(NOW(), INTERVAL 6 HOUR),
       '88 Láng Hạ, Quận Đống Đa, TP. Hà Nội', cr.lat, cr.lng,
       600000.00, 600000.00, 0.00, 'PAY_NOW', 'PAID', 'WAIT_CAREGIVER_ACCEPT'
FROM Users u JOIN CareRecipients cr ON cr.guardian_user_id = u.user_id
WHERE u.phone = '0901000004' LIMIT 1;

-- Ca 4: ĐƠN BỊ HỦY DO CAREGIVER BÁO CÁO SỰ CỐ (hỏng xe / tai nạn nhẹ trên đường)
INSERT IGNORE INTO Bookings (
    booking_code, booking_mode, creator_user_id, payer_user_id, recipient_id, service_id,
    caregiver_id, start_time, end_time,
    pickup_address, pickup_lat, pickup_lng,
    total_amount, gateway_paid, caregiver_payout, payment_method, payment_status, booking_status,
    cancel_reason, cancelled_at
)
SELECT 'CN-DISP-004', 'INSTANT', u.user_id, u.user_id, cr.recipient_id,
       (SELECT service_id FROM Services ORDER BY service_id ASC LIMIT 1 OFFSET 1),
       NULL, DATE_SUB(NOW(), INTERVAL 15 MINUTE), DATE_ADD(NOW(), INTERVAL 7 HOUR),
       '15 Xuân Thủy, Quận Cầu Giấy, TP. Hà Nội', cr.lat, cr.lng,
       580000.00, 580000.00, 0.00, 'PAY_NOW', 'REFUND_REQUIRED', 'CANCELLED',
       'Caregiver báo cáo sự cố hỏng xe trên đường di chuyển, chưa quét được người thay', NOW()
FROM Users u JOIN CareRecipients cr ON cr.elderly_user_id = u.user_id
WHERE u.phone = '0901000005' LIMIT 1;

INSERT IGNORE INTO BookingExcludedCaregivers (booking_id, caregiver_id, cancel_reason, cancelled_at)
SELECT b.booking_id, cg.user_id, 'Điều dưỡng báo hỏng xe giữa đường không kịp đến nhà khách', NOW()
FROM Bookings b JOIN Users cg ON cg.phone = '0901000007'
WHERE b.booking_code = 'CN-DISP-004';
