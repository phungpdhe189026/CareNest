-- ============================================================================
-- CareNest - Smart Elderly Home Care Platform (Be-style On-Demand & Scheduled)
-- MySQL 8.0 / 8.4 LTS Schema (UTF-8 / InnoDB)
-- Total Tables: 28
-- Chạy toàn bộ file sẽ xóa dữ liệu cũ. Để nâng cấp kho thiết bị, xem phần cuối file.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS carenest
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE carenest;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS LoyaltyTransactions;
DROP TABLE IF EXISTS DeviceOrderItems;
DROP TABLE IF EXISTS DeviceOrders;
DROP TABLE IF EXISTS Devices;
DROP TABLE IF EXISTS Notifications;
DROP TABLE IF EXISTS SupportTickets;
DROP TABLE IF EXISTS SOSAlerts;
DROP TABLE IF EXISTS DeviceTelemetry;
DROP TABLE IF EXISTS Reviews;
DROP TABLE IF EXISTS CaregiverShiftNotes;
DROP TABLE IF EXISTS PostShiftReports;
DROP TABLE IF EXISTS BookingChecklistResults;
DROP TABLE IF EXISTS Payments;
DROP TABLE IF EXISTS BookingExcludedCaregivers;
DROP TABLE IF EXISTS Bookings;
DROP TABLE IF EXISTS CaregiverServices;
DROP TABLE IF EXISTS ServiceSOPSteps;
DROP TABLE IF EXISTS Services;
DROP TABLE IF EXISTS Caregivers;
DROP TABLE IF EXISTS FamilyLinkInvitations;
DROP TABLE IF EXISTS HealthDailyNotes;
DROP TABLE IF EXISTS HealthDailyLogs;
DROP TABLE IF EXISTS MedicationIntakeLogs;
DROP TABLE IF EXISTS MedicationReminders;
DROP TABLE IF EXISTS CareRecipients;
DROP TABLE IF EXISTS SystemRules;
DROP TABLE IF EXISTS Users;
DROP TABLE IF EXISTS CaregiverCertificates;
DROP TABLE IF EXISTS CaregiverViolations;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- CLUSTER 1: AUTHENTICATION, PROFILES & NOTIFICATIONS (4 tables)
-- ============================================================================

CREATE TABLE Users (
    user_id            INT            AUTO_INCREMENT PRIMARY KEY,
    phone              VARCHAR(20)    NOT NULL UNIQUE,
    email              VARCHAR(100)   NOT NULL UNIQUE,
    password_hash      VARCHAR(255)   NOT NULL,
    full_name          VARCHAR(100)   NOT NULL,
    role               VARCHAR(20)    NOT NULL,
    status             VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    easy_mode          TINYINT(1)     NOT NULL DEFAULT 0,
    late_cancel_count  INT            NOT NULL DEFAULT 0,
    pay_later_locked   TINYINT(1)     NOT NULL DEFAULT 0,
    is_blocked         TINYINT(1)     NOT NULL DEFAULT 0,
    otp_code           VARCHAR(10)    NULL,
    otp_expires_at     DATETIME       NULL,
    created_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_role
        CHECK (role IN ('ELDERLY', 'FAMILY', 'CAREGIVER', 'STAFF', 'MANAGER', 'ADMIN')),
    CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED')),
    CONSTRAINT chk_users_late_cancel_nonneg
        CHECK (late_cancel_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE SystemRules (
    rule_id      INT           AUTO_INCREMENT PRIMARY KEY,
    rule_key     VARCHAR(60)   NOT NULL UNIQUE,
    rule_value   VARCHAR(100)  NOT NULL,
    description  VARCHAR(255)  NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CareRecipients (
    recipient_id               INT            AUTO_INCREMENT PRIMARY KEY,
    elderly_user_id            INT            NULL,
    guardian_user_id           INT            NULL,
    is_dependent               TINYINT(1)     NOT NULL DEFAULT 0,
    link_status                VARCHAR(20)    NOT NULL DEFAULT 'NONE',
    full_name                  VARCHAR(100)   NOT NULL,
    dob                        DATE           NULL,
    gender                     VARCHAR(10)    NULL,
    chronic_conditions         VARCHAR(255)   NULL,
    allergies                  VARCHAR(255)   NULL,
    health_notes               TEXT           NULL,
    medical_examination_json   LONGTEXT       NULL,
    profile_photo              LONGBLOB       NULL,
    profile_photo_content_type VARCHAR(50)    NULL,
    health_pdf                 LONGBLOB       NULL,
    health_pdf_file_name       VARCHAR(255)   NULL,
    address                    VARCHAR(255)   NOT NULL,
    lat                        DECIMAL(10,7)  NOT NULL,
    lng                        DECIMAL(10,7)  NOT NULL,
    home_phone                 VARCHAR(20)    NULL,
    nearest_hospital_name      VARCHAR(150)   NULL,
    nearest_hospital_phone     VARCHAR(20)    NULL,
    smartwatch_device_code     VARCHAR(50)    NULL UNIQUE,
    safety_monitoring_enabled  TINYINT(1)     NOT NULL DEFAULT 0,
    active_mode                TINYINT(1)     NOT NULL DEFAULT 0,
    vital_profile              VARCHAR(30)    NOT NULL DEFAULT 'DEFAULT',
    custom_min_hr              INT            NULL,
    custom_max_hr              INT            NULL,
    custom_min_spo2            INT            NULL,
    quiet_hours_start          TIME           NULL,
    quiet_hours_end            TIME           NULL,
    last_safety_confirmed_at   DATETIME       NULL,
    is_blocked                 TINYINT(1)     NOT NULL DEFAULT 0,

    CONSTRAINT fk_recipient_elderly_user
        FOREIGN KEY (elderly_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_recipient_guardian_user
        FOREIGN KEY (guardian_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_recipient_link_status
        CHECK (link_status IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_recipient_gender
        CHECK (gender IN ('MALE', 'FEMALE', 'OTHER') OR gender IS NULL),
    CONSTRAINT chk_recipient_vital_profile
        CHECK (vital_profile IN ('DEFAULT', 'BRADYCARDIA', 'COPD', 'CUSTOM'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE FamilyLinkInvitations (
    invitation_id  INT          AUTO_INCREMENT PRIMARY KEY,
    family_user_id INT          NOT NULL,
    elderly_user_id INT         NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at   DATETIME     NULL,

    CONSTRAINT fk_family_invitation_family
        FOREIGN KEY (family_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_family_invitation_elderly
        FOREIGN KEY (elderly_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_family_invitation_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE HealthDailyLogs (
    log_id            INT          AUTO_INCREMENT PRIMARY KEY,
    recipient_id      INT          NOT NULL,
    logged_by_user_id INT          NOT NULL,
    log_date          DATE         NOT NULL,
    sleep_quality     VARCHAR(10)  NOT NULL,
    appetite          VARCHAR(10)  NOT NULL,
    activity_level    VARCHAR(10)  NOT NULL,
    mood              VARCHAR(10)  NOT NULL,
    symptoms          TEXT         NULL,
    note              TEXT         NULL,
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_health_daily_log_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_health_daily_log_user
        FOREIGN KEY (logged_by_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT uq_health_daily_log_recipient_date UNIQUE (recipient_id, log_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE HealthDailyNotes (
    note_id             INT          AUTO_INCREMENT PRIMARY KEY,
    recipient_id        INT          NOT NULL,
    family_user_id      INT          NOT NULL,
    note_date           DATE         NOT NULL,
    note_text           VARCHAR(2000) NOT NULL,
    visible_to_elderly  TINYINT(1)   NOT NULL DEFAULT 0,
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_health_daily_note_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_health_daily_note_family
        FOREIGN KEY (family_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT uq_health_daily_note_recipient_family_date UNIQUE (recipient_id, family_user_id, note_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- MEDICATION REMINDERS (2 tables)
-- ============================================================================

CREATE TABLE MedicationReminders (
    reminder_id          INT AUTO_INCREMENT PRIMARY KEY,
    recipient_id         INT NOT NULL,
    created_by_user_id   INT NOT NULL,
    medication_name      VARCHAR(150) NOT NULL,
    dosage_instruction   VARCHAR(255) NOT NULL,
    reminder_time        TIME NOT NULL,
    start_date           DATE NOT NULL,
    end_date             DATE NULL,
    note                 VARCHAR(500) NULL,
    is_active            TINYINT(1) NOT NULL DEFAULT 1,
    created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_medication_reminder_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_medication_reminder_creator
        FOREIGN KEY (created_by_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_medication_reminder_dates
        CHECK (end_date IS NULL OR end_date >= start_date),
    INDEX idx_medication_reminder_recipient_active (recipient_id, is_active, reminder_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE MedicationIntakeLogs (
    intake_log_id       INT AUTO_INCREMENT PRIMARY KEY,
    reminder_id         INT NOT NULL,
    scheduled_date      DATE NOT NULL,
    status              VARCHAR(10) NOT NULL,
    recorded_by_user_id INT NOT NULL,
    recorded_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_medication_intake_reminder
        FOREIGN KEY (reminder_id) REFERENCES MedicationReminders(reminder_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_medication_intake_user
        FOREIGN KEY (recorded_by_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uq_medication_intake_day UNIQUE (reminder_id, scheduled_date),
    CONSTRAINT chk_medication_intake_status
        CHECK (status IN ('TAKEN', 'SKIPPED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- CLUSTER 2: CAREGIVERS, SERVICES, SOPs & CRITERIA (7 + SystemRules = 8 tables)
-- ============================================================================

CREATE TABLE Caregivers (
    caregiver_id         INT            PRIMARY KEY,
    gender               VARCHAR(10)    NULL,
    age                  INT            NULL,
    bio                  VARCHAR(500)   NULL,
    experience_years     INT            NOT NULL DEFAULT 0,
    license_number       VARCHAR(50)    NULL,
    license_file_url     VARCHAR(255)   NULL,
    license_expiry_date  DATE           NOT NULL,
    contract_type        VARCHAR(30)    NOT NULL DEFAULT 'LABOR_CONTRACT',
    base_address         VARCHAR(255)   NOT NULL,
    base_lat             DECIMAL(10,7)  NOT NULL,
    base_lng             DECIMAL(10,7)  NOT NULL,
    is_available         TINYINT(1)     NOT NULL DEFAULT 1,
    is_online            TINYINT(1)     NOT NULL DEFAULT 0,
    current_lat          DECIMAL(10,7)  NULL,
    current_lng          DECIMAL(10,7)  NULL,
    location_updated_at  DATETIME       NULL,
    rating_avg           DECIMAL(3,2)   NOT NULL DEFAULT 5.00,
    total_reviews        INT            NOT NULL DEFAULT 0,
    violation_count      INT            NOT NULL DEFAULT 0,
    suspended_until      DATETIME       NULL,

    CONSTRAINT fk_caregiver_user
        FOREIGN KEY (caregiver_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_caregiver_gender
        CHECK (gender IN ('MALE', 'FEMALE', 'OTHER') OR gender IS NULL),
    CONSTRAINT chk_caregiver_age
        CHECK (age >= 18 OR age IS NULL),
    CONSTRAINT chk_caregiver_exp
        CHECK (experience_years >= 0),
    CONSTRAINT chk_caregiver_rating
        CHECK (rating_avg >= 0.00 AND rating_avg <= 5.00),
    CONSTRAINT chk_caregiver_reviews
        CHECK (total_reviews >= 0),
    CONSTRAINT chk_caregiver_violation_count
        CHECK (violation_count >= 0),
    CONSTRAINT chk_caregiver_contract_type
        CHECK (contract_type IN ('LABOR_CONTRACT', 'COLLABORATOR_CONTRACT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE Services (
    service_id           INT            AUTO_INCREMENT PRIMARY KEY,
    service_name         VARCHAR(150)   NOT NULL,
    service_type         VARCHAR(30)    NOT NULL,
    description          VARCHAR(500)   NULL,
    base_price           DECIMAL(12,2)  NOT NULL,
    duration_hours       DECIMAL(5,2)   NOT NULL,
    target_conditions    VARCHAR(255)   NULL,
    late_cancel_fee_pct  INT            NOT NULL DEFAULT 20,
    is_active            TINYINT(1)     NOT NULL DEFAULT 1,

    CONSTRAINT chk_service_type
        CHECK (CHAR_LENGTH(TRIM(service_type)) > 0),
    CONSTRAINT chk_service_price
        CHECK (base_price >= 0),
    CONSTRAINT chk_service_duration
        CHECK (duration_hours > 0),
    CONSTRAINT chk_service_late_fee
        CHECK (late_cancel_fee_pct BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ServiceSOPSteps (
    sop_step_id       INT           AUTO_INCREMENT PRIMARY KEY,
    service_id        INT           NOT NULL,
    step_order        INT           NOT NULL,
    step_title        VARCHAR(150)  NOT NULL,
    step_description  VARCHAR(500)  NULL,
    is_required       TINYINT(1)    NOT NULL DEFAULT 1,

    CONSTRAINT fk_sop_service
        FOREIGN KEY (service_id) REFERENCES Services(service_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_sop_order
        CHECK (step_order >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverServices (
    caregiver_id  INT  NOT NULL,
    service_id    INT  NOT NULL,

    PRIMARY KEY (caregiver_id, service_id),
    CONSTRAINT fk_cs_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cs_service
        FOREIGN KEY (service_id) REFERENCES Services(service_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverCertificates (
    certificate_id  INT           AUTO_INCREMENT PRIMARY KEY,
    caregiver_id    INT           NOT NULL,
    file_url        VARCHAR(255)  NOT NULL,
    expiry_date     DATE          NOT NULL,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_caregiver_cert_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- CLUSTER 3: BOOKINGS, MATCHING EXCLUSIONS & PAYMENTS (3 tables)
-- ============================================================================

CREATE TABLE Bookings (
    booking_id            INT            AUTO_INCREMENT PRIMARY KEY,
    booking_code          VARCHAR(30)    NOT NULL UNIQUE,
    booking_mode          VARCHAR(20)    NOT NULL DEFAULT 'SCHEDULED',
    creator_user_id       INT            NOT NULL,
    payer_user_id         INT            NOT NULL,
    recipient_id          INT            NOT NULL,
    service_id            INT            NOT NULL,
    caregiver_id          INT            NULL,
    start_time            DATETIME       NOT NULL,
    end_time              DATETIME       NOT NULL,
    search_expires_at     DATETIME       NULL,
    accepted_at           DATETIME       NULL,
    pickup_address        VARCHAR(255)   NOT NULL,
    pickup_lat            DECIMAL(10,7)  NOT NULL,
    pickup_lng            DECIMAL(10,7)  NOT NULL,
    dropoff_address       VARCHAR(255)   NULL,
    dropoff_lat           DECIMAL(10,7)  NULL,
    dropoff_lng           DECIMAL(10,7)  NULL,
    total_amount          DECIMAL(12,2)  NOT NULL,
    gateway_paid          DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    caregiver_payout      DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    payment_method        VARCHAR(20)    NOT NULL,
    payment_status        VARCHAR(25)    NOT NULL DEFAULT 'UNPAID',
    payment_deadline_at   DATETIME       NULL,
    booking_status        VARCHAR(30)    NOT NULL DEFAULT 'PENDING_PAYMENT',
    evv_otp               VARCHAR(6)     NULL,
    checkin_method        VARCHAR(30)    NULL,
    checkin_time          DATETIME       NULL,
    checkin_lat           DECIMAL(10,7)  NULL,
    checkin_lng           DECIMAL(10,7)  NULL,
    early_checkin_reason  VARCHAR(255)   NULL,
    checkout_time         DATETIME       NULL,
    checkout_lat          DECIMAL(10,7)  NULL,
    checkout_lng          DECIMAL(10,7)  NULL,
    is_late_cancel        TINYINT(1)     NOT NULL DEFAULT 0,
    cancel_reason         VARCHAR(255)   NULL,
    cancelled_at          DATETIME       NULL,
    created_at            DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_booking_creator
        FOREIGN KEY (creator_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_payer
        FOREIGN KEY (payer_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_service
        FOREIGN KEY (service_id) REFERENCES Services(service_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_booking_mode
        CHECK (booking_mode IN ('INSTANT', 'SCHEDULED')),
    CONSTRAINT chk_booking_time
        CHECK (end_time > start_time),
    CONSTRAINT chk_booking_amounts
        CHECK (total_amount >= 0 AND gateway_paid >= 0 AND caregiver_payout >= 0),
    CONSTRAINT chk_booking_payment_method
        CHECK (payment_method IN ('PAY_NOW', 'FAMILY_PAY', 'PAY_LATER')),
    CONSTRAINT chk_booking_payment_status
        CHECK (payment_status IN ('UNPAID', 'PAID', 'REFUND_REQUIRED', 'REFUNDED_EXTERNAL')),
    CONSTRAINT chk_booking_status
        CHECK (booking_status IN (
            'PENDING_PAYMENT', 'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT',
            'CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE',
            'IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT',
            'READY_TO_CHECKOUT', 'COMPLETED', 'CANCELLED'
        )),
    CONSTRAINT chk_booking_checkin_method
        CHECK (checkin_method IN ('OTP_GPS', 'REMOTE_APPROVE', 'GPS_AUTO_OVERRIDE')
               OR checkin_method IS NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE BookingExcludedCaregivers (
    booking_id     INT           NOT NULL,
    caregiver_id   INT           NOT NULL,
    cancel_reason  VARCHAR(255)  NULL,
    cancelled_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (booking_id, caregiver_id),
    CONSTRAINT fk_bec_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bec_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE Payments (
    payment_id       INT            AUTO_INCREMENT PRIMARY KEY,
    booking_id       INT            NOT NULL,
    payer_user_id    INT            NOT NULL,
    gateway_txn_ref  VARCHAR(100)   NULL,
    amount           DECIMAL(12,2)  NOT NULL,
    channel          VARCHAR(30)    NOT NULL,
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    paid_at          DATETIME       NULL,

    CONSTRAINT fk_payment_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_payment_payer
        FOREIGN KEY (payer_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_payment_amount
        CHECK (amount > 0),
    CONSTRAINT chk_payment_status
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- CLUSTER 4: EXECUTION, SAFETY MONITORING, SUPPORT & NOTIFICATIONS (7 tables)
-- ============================================================================

CREATE TABLE BookingChecklistResults (
    result_id     INT           AUTO_INCREMENT PRIMARY KEY,
    booking_id    INT           NOT NULL,
    sop_step_id   INT           NOT NULL,
    is_completed  TINYINT(1)    NOT NULL DEFAULT 0,
    completed_at  DATETIME      NULL,
    note          VARCHAR(500)  NULL,

    UNIQUE KEY uq_checklist_booking_step (booking_id, sop_step_id),
    CONSTRAINT fk_bcr_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bcr_sop_step
        FOREIGN KEY (sop_step_id) REFERENCES ServiceSOPSteps(sop_step_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE PostShiftReports (
    report_id             INT            AUTO_INCREMENT PRIMARY KEY,
    booking_id            INT            NOT NULL UNIQUE,
    caregiver_id          INT            NOT NULL,
    systolic_bp           INT            NULL,
    diastolic_bp          INT            NULL,
    heart_rate            INT            NULL,
    temperature           DECIMAL(4,1)   NULL,
    minor_incidents       VARCHAR(500)   NULL,
    health_summary        VARCHAR(1000)  NULL,
    prescription_img_url  VARCHAR(255)   NULL,
    has_abnormal_trend    TINYINT(1)     NOT NULL DEFAULT 0,
    submitted_at          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_report_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_report_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverShiftNotes (
    booking_id   INT           PRIMARY KEY,
    caregiver_id INT           NOT NULL,
    note_text    VARCHAR(2000) NOT NULL,
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_caregiver_shift_note_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_caregiver_shift_note_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE Reviews (
    review_id            INT           AUTO_INCREMENT PRIMARY KEY,
    booking_id           INT           NOT NULL UNIQUE,
    customer_user_id     INT           NOT NULL,
    caregiver_id         INT           NOT NULL,
    rating               INT           NOT NULL,
    comment              VARCHAR(500)  NULL,
    is_auto_hidden       TINYINT(1)    NOT NULL DEFAULT 0,
    hidden_reason        VARCHAR(255)  NULL,
    staff_reply          VARCHAR(500)  NULL,
    replied_by_staff_id  INT           NULL,
    replied_at           DATETIME      NULL,
    created_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_review_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_review_customer
        FOREIGN KEY (customer_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_review_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_review_staff
        FOREIGN KEY (replied_by_staff_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_review_rating
        CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE DeviceTelemetry (
    telemetry_id  INT          AUTO_INCREMENT PRIMARY KEY,
    recipient_id  INT          NOT NULL,
    device_code   VARCHAR(50)  NOT NULL,
    heart_rate    INT          NOT NULL,
    spo2          INT          NULL,
    recorded_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_telemetry_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE SOSAlerts (
    alert_id              INT            AUTO_INCREMENT PRIMARY KEY,
    recipient_id          INT            NOT NULL,
    booking_id            INT            NULL,
    triggered_by_user_id  INT            NULL,
    alert_source          VARCHAR(30)    NOT NULL,
    status                VARCHAR(30)    NOT NULL DEFAULT 'WAITING_ELDERLY',
    alert_lat             DECIMAL(10,7)  NULL,
    alert_lng             DECIMAL(10,7)  NULL,
    next_escalate_at      DATETIME       NULL,
    handled_by_staff_id   INT            NULL,
    resolution_note       VARCHAR(500)   NULL,
    created_at            DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at           DATETIME       NULL,

    CONSTRAINT fk_sos_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sos_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_sos_trigger_user
        FOREIGN KEY (triggered_by_user_id) REFERENCES Users(user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_sos_staff
        FOREIGN KEY (handled_by_staff_id) REFERENCES Users(user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_sos_source
        CHECK (alert_source IN ('SMARTWATCH_HR', 'SAFETY_TIMER_5M', 'MANUAL_ELDERLY', 'CAREGIVER_SOP')),
    CONSTRAINT chk_sos_status
        CHECK (status IN ('WAITING_ELDERLY', 'ESCALATED_FAMILY', 'ESCALATED_STAFF', 'RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE SupportTickets (
    ticket_id          INT            AUTO_INCREMENT PRIMARY KEY,
    booking_id         INT            NULL,
    customer_user_id   INT            NOT NULL,
    ticket_type        VARCHAR(30)    NOT NULL,
    description        VARCHAR(1000)  NOT NULL,
    status             VARCHAR(20)    NOT NULL DEFAULT 'OPEN',
    assigned_staff_id  INT            NULL,
    staff_reply        VARCHAR(1000)  NULL,
    created_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at        DATETIME       NULL,

    CONSTRAINT fk_ticket_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_ticket_customer
        FOREIGN KEY (customer_user_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_ticket_staff
        FOREIGN KEY (assigned_staff_id) REFERENCES Users(user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_ticket_type
        CHECK (ticket_type IN ('LOW_RATING', 'EVV_MISMATCH', 'SHIFT_INCIDENT', 'PAYMENT_OVERDUE', 'CUSTOMER_COMPLAINT')),
    CONSTRAINT chk_ticket_status
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverViolations (
    violation_id       INT           AUTO_INCREMENT PRIMARY KEY,
    caregiver_id       INT           NOT NULL,
    booking_id         INT           NULL,
    ticket_id          INT           NULL,
    violation_type     VARCHAR(30)   NOT NULL,
    action_taken       VARCHAR(30)   NOT NULL,
    suspend_until      DATETIME      NULL,
    reason             VARCHAR(500)  NOT NULL,
    handled_by_user_id INT           NULL,
    status             VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_cg_violation_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_ticket
        FOREIGN KEY (ticket_id) REFERENCES SupportTickets(ticket_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_handler
        FOREIGN KEY (handled_by_user_id) REFERENCES Users(user_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_cg_violation_type
        CHECK (violation_type IN ('NO_SHOW', 'FAKE_EVV', 'LATE_CANCEL', 'CUSTOMER_COMPLAINT')),
    CONSTRAINT chk_cg_violation_action
        CHECK (action_taken IN ('WARNING', 'TEMP_SUSPEND', 'PERMANENT_BLOCK')),
    CONSTRAINT chk_cg_violation_status
        CHECK (status IN ('ACTIVE', 'REVOKED')),
    INDEX idx_cg_violation_caregiver_status (caregiver_id, status, created_at),
    INDEX idx_cg_violation_ticket (ticket_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE Notifications (
    notification_id  INT           AUTO_INCREMENT PRIMARY KEY,
    user_id          INT           NOT NULL,
    booking_id       INT           NULL,
    noti_type        VARCHAR(40)   NOT NULL,
    title            VARCHAR(150)  NOT NULL,
    message          VARCHAR(500)  NOT NULL,
    action_url       VARCHAR(255)  NULL,
    is_read          TINYINT(1)    NOT NULL DEFAULT 0,
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_noti_user
        FOREIGN KEY (user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_noti_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- CLUSTER 5: DEVICE INVENTORY & SALES (2 tables)
-- ============================================================================

CREATE TABLE Devices (
    device_id       INT            AUTO_INCREMENT PRIMARY KEY,
    device_code     VARCHAR(50)    NOT NULL UNIQUE,
    device_name     VARCHAR(100)   NOT NULL,
    model           VARCHAR(100)   NOT NULL,
    sale_price      DECIMAL(12,2)  NOT NULL,
    status          VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    import_date     DATE           NOT NULL DEFAULT (CURRENT_DATE),
    created_by      INT            NOT NULL,
    notes           TEXT           NULL,
    created_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_devices_created_by
        FOREIGN KEY (created_by) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_devices_identity
        CHECK (CHAR_LENGTH(TRIM(device_code)) > 0
           AND CHAR_LENGTH(TRIM(device_name)) > 0 AND CHAR_LENGTH(TRIM(model)) > 0),
    CONSTRAINT chk_devices_sale_price
        CHECK (sale_price > 0),
    CONSTRAINT chk_devices_status
        CHECK (status IN ('AVAILABLE', 'RESERVED', 'SOLD', 'MAINTENANCE', 'DAMAGED', 'RETIRED')),

    INDEX idx_devices_stock (status, model, sale_price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE DeviceOrders (
    device_order_id  INT            AUTO_INCREMENT PRIMARY KEY,
    order_code       VARCHAR(30)    NOT NULL UNIQUE,
    customer_id      INT            NOT NULL,
    device_id        INT            NULL,
    staff_id         INT            NULL,
    device_name      VARCHAR(100)   NOT NULL,
    model            VARCHAR(100)   NOT NULL,
    quantity         INT            NOT NULL DEFAULT 1,
    total_amount     DECIMAL(12,2)  NOT NULL,
    receiver_name    VARCHAR(100)   NOT NULL,
    receiver_phone   VARCHAR(20)    NOT NULL,
    delivery_address VARCHAR(255)   NOT NULL,
    order_status     VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    payment_method   VARCHAR(20)    NOT NULL DEFAULT 'COD',
    payment_status   VARCHAR(25)    NOT NULL DEFAULT 'UNPAID',
    paid_at          DATETIME       NULL,
    transfer_reported_at DATETIME   NULL,
    note             TEXT           NULL,
    created_at       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    delivered_at     DATETIME       NULL,

    -- Cancelled orders release the device. Delivered orders keep it locked.
    locked_device_id INT GENERATED ALWAYS AS (
        CASE WHEN order_status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED')
             THEN device_id ELSE NULL END
    ) VIRTUAL,
    UNIQUE KEY uq_device_orders_locked_device (locked_device_id),

    CONSTRAINT fk_device_orders_customer
        FOREIGN KEY (customer_id) REFERENCES Users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_device_orders_device
        FOREIGN KEY (device_id) REFERENCES Devices(device_id),
    CONSTRAINT fk_device_orders_staff
        FOREIGN KEY (staff_id) REFERENCES Users(user_id),

    CONSTRAINT chk_device_orders_details
        CHECK (CHAR_LENGTH(TRIM(order_code)) > 0 AND CHAR_LENGTH(TRIM(device_name)) > 0
           AND CHAR_LENGTH(TRIM(model)) > 0 AND CHAR_LENGTH(TRIM(receiver_name)) > 0
           AND CHAR_LENGTH(TRIM(receiver_phone)) > 0 AND CHAR_LENGTH(TRIM(delivery_address)) > 0),
    CONSTRAINT chk_device_orders_amount
        CHECK (total_amount > 0),
    CONSTRAINT chk_device_quantity
        CHECK (quantity > 0),
    CONSTRAINT chk_device_transfer_report
        CHECK (transfer_reported_at IS NULL OR payment_method = 'BANK_TRANSFER'),
    CONSTRAINT chk_device_orders_status
        CHECK (order_status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'CANCELLED', 'REJECTED')),
    CONSTRAINT chk_device_orders_assignment
        CHECK ((order_status IN ('PENDING', 'REJECTED') AND device_id IS NULL)
            OR (order_status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED')
                AND device_id IS NOT NULL AND staff_id IS NOT NULL)
            OR order_status = 'CANCELLED'),
    CONSTRAINT chk_device_orders_method
        CHECK (payment_method IN ('COD', 'BANK_TRANSFER')),
    CONSTRAINT chk_device_orders_payment
        CHECK ((payment_status = 'UNPAID' AND paid_at IS NULL)
            OR (payment_status = 'PAID' AND paid_at IS NOT NULL
                AND order_status NOT IN ('CANCELLED', 'REJECTED'))
            OR (payment_status IN ('REFUND_REQUIRED', 'REFUNDED_EXTERNAL')
                AND paid_at IS NOT NULL AND order_status IN ('CANCELLED', 'REJECTED'))),
    CONSTRAINT chk_device_orders_delivery
        CHECK ((order_status = 'DELIVERED' AND delivered_at IS NOT NULL
                AND delivered_at >= created_at AND payment_status = 'PAID')
            OR (order_status <> 'DELIVERED' AND delivered_at IS NULL)),

    INDEX idx_device_orders_customer (customer_id, created_at),
    INDEX idx_device_orders_queue (order_status, created_at),
    INDEX idx_device_orders_device (device_id, order_status),
    INDEX idx_device_orders_staff (staff_id, order_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Keep device_id on the order as the first confirmed unit for legacy constraints.
-- Items record every reserved or confirmed device belonging to an order.
CREATE TABLE DeviceOrderItems (
    device_order_id INT NOT NULL,
    device_id INT NOT NULL,
    PRIMARY KEY (device_order_id, device_id),
    INDEX idx_device_item_device (device_id),
    FOREIGN KEY (device_order_id) REFERENCES DeviceOrders(device_order_id) ON DELETE CASCADE,
    FOREIGN KEY (device_id) REFERENCES Devices(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- PERFORMANCE INDEXES
-- ============================================================================
CREATE INDEX idx_bookings_schedule ON Bookings(caregiver_id, booking_status, start_time, end_time);
CREATE INDEX idx_bookings_creator ON Bookings(creator_user_id, booking_status);
CREATE INDEX idx_sos_escalation ON SOSAlerts(status, next_escalate_at);
CREATE INDEX idx_noti_user_unread ON Notifications(user_id, is_read, created_at);
CREATE INDEX idx_telemetry_recipient ON DeviceTelemetry(recipient_id, recorded_at);
CREATE INDEX idx_bookings_market ON Bookings(booking_mode, booking_status, start_time);
CREATE INDEX idx_caregivers_online ON Caregivers(is_online, is_available);
CREATE INDEX idx_family_invitation_elderly_status ON FamilyLinkInvitations(elderly_user_id, status, created_at);
CREATE INDEX idx_family_invitation_family ON FamilyLinkInvitations(family_user_id, created_at);

-- ============================================================================
-- DEFAULT SYSTEM RULES
-- ============================================================================
INSERT INTO SystemRules (rule_key, rule_value, description) VALUES
('MIN_BOOKING_LEAD_MIN',      '60',   'Thoi gian dat lich truoc toi thieu (phut)'),
('BUFFER_BETWEEN_SHIFTS_MIN', '30',   'Thoi gian dem di chuyen toi thieu giua 2 ca (phut)'),
('EVV_RADIUS_METERS',         '50',   'Ban kinh GPS hop le khi Check-in/Check-out (met)'),
('INSTANT_SEARCH_TIMEOUT_MIN','10',   'Thoi gian quet tim Caregiver cho don Dat ngay (phut)'),
('CAREGIVER_SEARCH_RADIUS_KM','15',   'Ban kinh tim kiem Caregiver phu hop (km)'),
('CAREGIVER_COMMISSION_PCT',  '20',   'Ty le chiet khau nen tang tren moi ca hoan thanh (%)'),
('FREE_CANCEL_BEFORE_HOURS',  '12',   'Huy truoc so gio nay duoc danh dau hoan tien ngoai he thong (neu da thanh toan)'),
('LATE_CANCEL_BEFORE_HOURS',  '2',    'Huy trong khoang nho hon so gio nay tinh phi huy muon'),
('MAX_PAY_LATER_LATE_CANCEL', '2',    'So lan huy muon Pay Later toi da truoc khi khoa tinh nang'),
('PAY_LATER_OVERDUE_HOURS',   '24',   'Thoi gian toi da de thanh toan sau Check-out truoc khi khoa vi pham'),
('MIN_HEART_RATE',            '50',   'Nguong nhip tim thap bat thuong (bpm)'),
('MAX_HEART_RATE',            '110',  'Nguong nhip tim cao bat thuong (bpm)'),
('MAX_SYSTOLIC_BP',           '140',  'Nguong huyet ap tam thu cao bat thuong (mmHg)'),
('SOS_ELDERLY_TIMEOUT_SEC',   '300',  'Thoi gian cho Elderly xac nhan I am Okay truoc khi bao Family (giay)'),
('SOS_FAMILY_TIMEOUT_SEC',    '180',  'Thoi gian cho Family kiem tra truoc khi day len Staff (giay)'),
('TREND_CONSECUTIVE_REPORTS',   '3',  'So ca bao cao bat thuong lien tiep de canh bao xu huong suc khoe'),
('CAREGIVER_SUSPEND_THRESHOLD', '2',  'So lan vi pham cua dieu duong dan toi tam dinh chi nhan don'),
('CAREGIVER_SUSPEND_DAYS',      '7',  'So ngay tam dinh chi nhan don khi cham nguong vi pham'),
('CAREGIVER_BLOCK_THRESHOLD',   '3',  'So lan vi pham cua dieu duong dan toi khoa tai khoan vinh vien');

-- ============================================================================
-- BEGIN LOYALTY UPGRADE
-- Existing databases: run only this section once. total_amount stores the net payable price.
ALTER TABLE Users ADD COLUMN loyalty_points INT NOT NULL DEFAULT 0,
    ADD CONSTRAINT chk_loyalty_balance CHECK (loyalty_points >= 0);

ALTER TABLE Bookings
    ADD COLUMN loyalty_unit INT NULL COMMENT 'NULL legacy, 0 disabled, otherwise VND per point',
    ADD COLUMN points_used INT NOT NULL DEFAULT 0,
    ADD COLUMN points_discount DECIMAL(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN expected_points INT NOT NULL DEFAULT 0,
    ADD CHECK (points_used >= 0 AND points_discount >= 0 AND expected_points >= 0),
    ADD CHECK ((points_used = 0) = (points_discount = 0)),
    ADD COLUMN loyalty_cycle INT NOT NULL DEFAULT 1,
    ADD INDEX idx_booking_payment_due (booking_status, payment_status, payment_deadline_at);

ALTER TABLE DeviceOrders
    ADD COLUMN loyalty_unit INT NULL COMMENT 'NULL legacy, 0 disabled, otherwise VND per point',
    ADD COLUMN points_used INT NOT NULL DEFAULT 0,
    ADD COLUMN points_discount DECIMAL(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN expected_points INT NOT NULL DEFAULT 0,
    ADD CHECK (points_used >= 0 AND points_discount >= 0 AND expected_points >= 0),
    ADD CHECK ((points_used = 0) = (points_discount = 0)),
    ADD COLUMN payment_deadline_at DATETIME NULL,
    ADD INDEX idx_device_payment_due (payment_status, payment_deadline_at),
    DROP CHECK chk_device_orders_amount,
    ADD CONSTRAINT chk_device_orders_amount CHECK (total_amount >= 0 AND total_amount + points_discount > 0);

CREATE TABLE LoyaltyTransactions (
    transaction_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    booking_id INT NULL,
    device_order_id INT NULL,
    transaction_type VARCHAR(10) NOT NULL,
    cycle_no INT NOT NULL DEFAULT 1,
    points_change INT NOT NULL,
    balance_after INT NOT NULL,
    amount_value DECIMAL(12,2) NOT NULL DEFAULT 0,
    description VARCHAR(180) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES Users(user_id),
    FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id),
    FOREIGN KEY (device_order_id) REFERENCES DeviceOrders(device_order_id),
    CHECK ((booking_id IS NULL) <> (device_order_id IS NULL)),
    CHECK (balance_after >= 0 AND cycle_no > 0 AND amount_value >= 0),
    CHECK ((transaction_type IN ('EARN','REFUND') AND points_change > 0)
        OR (transaction_type = 'REDEEM' AND points_change < 0)),
    UNIQUE KEY uq_loyalty_booking (booking_id, transaction_type, cycle_no),
    UNIQUE KEY uq_loyalty_device (device_order_id, transaction_type, cycle_no),
    INDEX idx_loyalty_user (user_id, transaction_id),
    INDEX idx_loyalty_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO SystemRules (rule_key, rule_value, description) VALUES
('LOYALTY_ENABLED','1','Bật chương trình tích điểm'),
('LOYALTY_EARN_UNIT','10000','Số đồng chi tiêu để nhận một điểm'),
('LOYALTY_REDEEM_STEP','10','Số điểm mỗi lần quy đổi'),
('LOYALTY_REDEEM_VALUE','2000','Số đồng giảm cho mỗi mốc'),
('LOYALTY_MAX_DISCOUNT_PCT','20','Phần trăm giảm tối đa trên một đơn');
-- END LOYALTY UPGRADE

-- BEGIN PAYMENT WINDOW UPGRADE
-- Run once after Loyalty. Keep legacy pending links valid for at most one more window.
ALTER TABLE Payments
    ADD COLUMN expires_at DATETIME NULL,
    ADD INDEX idx_payment_expiry (status, expires_at),
    DROP CHECK chk_payment_status,
    ADD CONSTRAINT chk_payment_window_status
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'EXPIRED', 'REFUND_REQUIRED'));

UPDATE Payments p JOIN Bookings b ON b.booking_id = p.booking_id
SET p.expires_at = LEAST(COALESCE(b.payment_deadline_at, NOW() + INTERVAL 15 MINUTE), NOW() + INTERVAL 15 MINUTE)
WHERE p.status = 'PENDING' AND p.expires_at IS NULL;
-- END PAYMENT WINDOW UPGRADE

-- NÂNG CẤP KHO THIẾT BỊ TRÊN DATABASE CŨ
-- Chỉ áp dụng một lần nếu bảng Devices còn cột serial_number.
-- Tạm dừng nhập kho. Chỉ chọn và chạy từ USE carenest đến UNLOCK TABLES
-- trong khối bên dưới. Dừng nếu có lỗi SQL. Không chạy phần tạo lại bảng ở trên.
-- ============================================================================
/*
USE carenest;

-- Keep a permanent copy independent of later device changes.
CREATE TABLE DeviceSerialBackup_20261215 (
    device_id INT NOT NULL PRIMARY KEY,
    device_code VARCHAR(50) NOT NULL,
    serial_number VARCHAR(100) NOT NULL,
    backed_up_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

LOCK TABLES Devices WRITE, DeviceSerialBackup_20261215 WRITE;
INSERT INTO DeviceSerialBackup_20261215 (device_id, device_code, serial_number)
SELECT device_id, device_code, serial_number FROM Devices;

-- Compare every source row to its backup before removing the original column.
SET @missing_devices = NULL;
SELECT COUNT(*) INTO @missing_devices
FROM Devices
LEFT JOIN DeviceSerialBackup_20261215
    ON DeviceSerialBackup_20261215.device_id = Devices.device_id
    AND CAST(DeviceSerialBackup_20261215.device_code AS BINARY) = CAST(Devices.device_code AS BINARY)
    AND CAST(DeviceSerialBackup_20261215.serial_number AS BINARY) = CAST(Devices.serial_number AS BINARY)
WHERE DeviceSerialBackup_20261215.device_id IS NULL;

SET @device_migration = IF(@missing_devices = 0,
    'ALTER TABLE Devices
        DROP CHECK chk_devices_identity,
        DROP COLUMN serial_number,
        ADD CONSTRAINT chk_devices_identity CHECK (
            CHAR_LENGTH(TRIM(device_code)) > 0 AND CHAR_LENGTH(TRIM(device_name)) > 0
            AND CHAR_LENGTH(TRIM(model)) > 0
        )',
    'SELECT ''Migration stopped. Check the device backup before retrying.'' AS migration_error');
PREPARE migrate_devices FROM @device_migration;
EXECUTE migrate_devices;
DEALLOCATE PREPARE migrate_devices;
UNLOCK TABLES;
*/

-- ============================================================================
-- NÂNG CẤP MUA THIẾT BỊ TRÊN DATABASE CŨ
-- Chỉ áp dụng một lần nếu chưa có quantity, transfer_reported_at và DeviceOrderItems.
-- Sao lưu database và tạm dừng đặt mua/nhập kho trước khi chạy.
-- Chỉ chọn và chạy SQL trong khối bên dưới. DDL tự động commit.
-- Không chạy phần tạo lại bảng ở đầu file vì sẽ xóa dữ liệu cũ.
-- ============================================================================
/*
USE carenest;

ALTER TABLE DeviceOrders
    ADD COLUMN quantity INT NOT NULL DEFAULT 1,
    ADD COLUMN transfer_reported_at DATETIME NULL,
    ADD CONSTRAINT chk_device_quantity CHECK (quantity > 0),
    ADD CONSTRAINT chk_device_transfer_report CHECK (
        transfer_reported_at IS NULL OR payment_method = 'BANK_TRANSFER'
    );

CREATE TABLE DeviceOrderItems (
    device_order_id INT NOT NULL,
    device_id INT NOT NULL,
    PRIMARY KEY (device_order_id, device_id),
    INDEX idx_device_item_device (device_id),
    FOREIGN KEY (device_order_id) REFERENCES DeviceOrders(device_order_id) ON DELETE CASCADE,
    FOREIGN KEY (device_id) REFERENCES Devices(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO DeviceOrderItems (device_order_id, device_id)
SELECT device_order_id, device_id FROM DeviceOrders WHERE device_id IS NOT NULL;
*/

-- ============================================================================
-- NÂNG CẤP LÝ DO CHECK-IN SỚM TRÊN DATABASE CŨ
-- ============================================================================
/*
USE carenest;

ALTER TABLE Bookings
    ADD COLUMN early_checkin_reason VARCHAR(255) NULL AFTER checkin_lng;
*/

-- ============================================================================
-- NÂNG CẤP QUẢN LÝ VI PHẠM & XỬ PHẠT BẬC THANG ĐIỀU DƯỠNG (CAREGIVER VIOLATIONS)
-- Chạy 1 lần trên DB cũ đã tồn tại.
-- ============================================================================
/*
USE carenest;

ALTER TABLE Caregivers
    ADD COLUMN violation_count INT NOT NULL DEFAULT 0 AFTER total_reviews,
    ADD COLUMN suspended_until DATETIME NULL AFTER violation_count,
    ADD CONSTRAINT chk_caregiver_violation_count CHECK (violation_count >= 0);

CREATE TABLE IF NOT EXISTS CaregiverViolations (
    violation_id       INT           AUTO_INCREMENT PRIMARY KEY,
    caregiver_id       INT           NOT NULL,
    booking_id         INT           NULL,
    ticket_id          INT           NULL,
    violation_type     VARCHAR(30)   NOT NULL,
    action_taken       VARCHAR(30)   NOT NULL,
    suspend_until      DATETIME      NULL,
    reason             VARCHAR(500)  NOT NULL,
    handled_by_user_id INT           NULL,
    status             VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cg_violation_caregiver FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_booking FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_ticket FOREIGN KEY (ticket_id) REFERENCES SupportTickets(ticket_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_cg_violation_handler FOREIGN KEY (handled_by_user_id) REFERENCES Users(user_id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_cg_violation_type CHECK (violation_type IN ('NO_SHOW', 'FAKE_EVV', 'LATE_CANCEL', 'CUSTOMER_COMPLAINT')),
    CONSTRAINT chk_cg_violation_action CHECK (action_taken IN ('WARNING', 'TEMP_SUSPEND', 'PERMANENT_BLOCK')),
    CONSTRAINT chk_cg_violation_status CHECK (status IN ('ACTIVE', 'REVOKED')),
    INDEX idx_cg_violation_caregiver_status (caregiver_id, status, created_at),
    INDEX idx_cg_violation_ticket (ticket_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO SystemRules (rule_key, rule_value, description) VALUES
('CAREGIVER_SUSPEND_THRESHOLD', '2', 'Số lần vi phạm của điều dưỡng dẫn tới tạm đình chỉ nhận đơn'),
('CAREGIVER_SUSPEND_DAYS',      '7', 'Số ngày tạm đình chỉ nhận đơn khi chạm ngưỡng vi phạm'),
('CAREGIVER_BLOCK_THRESHOLD',   '3', 'Số lần vi phạm của điều dưỡng dẫn tới khóa tài khoản vĩnh viễn');
*/
