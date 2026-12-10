-- ============================================================================
-- CareNest - Smart Elderly Home Care Center
-- MySQL 8.0 / 8.4 LTS Schema (UTF-8 / InnoDB)
-- Total Tables: 22
-- ============================================================================

CREATE DATABASE IF NOT EXISTS carenest
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE carenest;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS Notifications;
DROP TABLE IF EXISTS SupportTickets;
DROP TABLE IF EXISTS SOSAlerts;
DROP TABLE IF EXISTS DeviceTelemetry;
DROP TABLE IF EXISTS Reviews;
DROP TABLE IF EXISTS PostShiftReports;
DROP TABLE IF EXISTS BookingChecklistResults;
DROP TABLE IF EXISTS Payments;
DROP TABLE IF EXISTS BookingExcludedCaregivers;
DROP TABLE IF EXISTS BookingCriteria;
DROP TABLE IF EXISTS Bookings;
DROP TABLE IF EXISTS CaregiverShiftRegistrations;
DROP TABLE IF EXISTS CaregiverAvailabilities;
DROP TABLE IF EXISTS CaregiverCriteria;
DROP TABLE IF EXISTS CaregiverServices;
DROP TABLE IF EXISTS Criteria;
DROP TABLE IF EXISTS ServiceSOPSteps;
DROP TABLE IF EXISTS Services;
DROP TABLE IF EXISTS Caregivers;
DROP TABLE IF EXISTS FamilyLinkInvitations;
DROP TABLE IF EXISTS HealthDailyNotes;
DROP TABLE IF EXISTS HealthDailyLogs;
DROP TABLE IF EXISTS CareRecipients;
DROP TABLE IF EXISTS SystemRules;
DROP TABLE IF EXISTS Users;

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
    credit_balance     DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    late_cancel_count  INT            NOT NULL DEFAULT 0,
    pay_later_locked   TINYINT(1)     NOT NULL DEFAULT 0,
    is_blocked         TINYINT(1)     NOT NULL DEFAULT 0,
    otp_code           VARCHAR(10)    NULL,
    otp_expires_at     DATETIME       NULL,
    created_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_role
        CHECK (role IN ('ELDERLY', 'FAMILY', 'CAREGIVER', 'STAFF', 'MANAGER')),
    CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED')),
    CONSTRAINT chk_users_credit_nonneg
        CHECK (credit_balance >= 0),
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
    address                    VARCHAR(255)   NOT NULL,
    lat                        DECIMAL(10,7)  NOT NULL,
    lng                        DECIMAL(10,7)  NOT NULL,
    home_phone                 VARCHAR(20)    NULL,
    nearest_hospital_name      VARCHAR(150)   NULL,
    nearest_hospital_phone     VARCHAR(20)    NULL,
    smartwatch_device_code     VARCHAR(50)    NULL UNIQUE,
    safety_monitoring_enabled  TINYINT(1)     NOT NULL DEFAULT 0,
    active_mode                TINYINT(1)     NOT NULL DEFAULT 0,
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
        CHECK (gender IN ('MALE', 'FEMALE', 'OTHER') OR gender IS NULL)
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
    base_address         VARCHAR(255)   NOT NULL,
    base_lat             DECIMAL(10,7)  NOT NULL,
    base_lng             DECIMAL(10,7)  NOT NULL,
    is_available         TINYINT(1)     NOT NULL DEFAULT 1,
    rating_avg           DECIMAL(3,2)   NOT NULL DEFAULT 5.00,
    total_reviews        INT            NOT NULL DEFAULT 0,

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
        CHECK (total_reviews >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE Services (
    service_id           INT            AUTO_INCREMENT PRIMARY KEY,
    service_name         VARCHAR(150)   NOT NULL,
    service_type         VARCHAR(30)    NOT NULL,
    description          VARCHAR(500)   NULL,
    base_price           DECIMAL(12,2)  NOT NULL,
    duration_hours       INT            NOT NULL,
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

CREATE TABLE Criteria (
    criteria_id    INT           AUTO_INCREMENT PRIMARY KEY,
    criteria_name  VARCHAR(100)  NOT NULL UNIQUE,
    description    VARCHAR(255)  NULL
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

CREATE TABLE CaregiverCriteria (
    caregiver_id  INT  NOT NULL,
    criteria_id   INT  NOT NULL,

    PRIMARY KEY (caregiver_id, criteria_id),
    CONSTRAINT fk_cc_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_cc_criteria
        FOREIGN KEY (criteria_id) REFERENCES Criteria(criteria_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverAvailabilities (
    availability_id  INT   AUTO_INCREMENT PRIMARY KEY,
    caregiver_id     INT   NOT NULL,
    day_of_week      INT   NOT NULL,
    start_time       TIME  NOT NULL,
    end_time         TIME  NOT NULL,

    CONSTRAINT fk_avail_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_avail_dow
        CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT chk_avail_time
        CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE CaregiverShiftRegistrations (
    registration_id  INT           AUTO_INCREMENT PRIMARY KEY,
    caregiver_id     INT           NOT NULL,
    work_date        DATE          NOT NULL,
    shift_slot       VARCHAR(20)   NOT NULL,
    start_time       TIME          NOT NULL,
    end_time         TIME          NOT NULL,
    status           VARCHAR(20)   NOT NULL DEFAULT 'REGISTERED',
    note             VARCHAR(255)  NULL,
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_csr_caregiver
        FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_csr_slot
        CHECK (shift_slot IN ('MORNING', 'AFTERNOON', 'EVENING', 'NIGHT', 'CUSTOM')),
    CONSTRAINT chk_csr_status
        CHECK (status IN ('REGISTERED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- CLUSTER 3: BOOKINGS, MATCHING EXCLUSIONS & PAYMENTS (4 tables)
-- ============================================================================

CREATE TABLE Bookings (
    booking_id            INT            AUTO_INCREMENT PRIMARY KEY,
    booking_code          VARCHAR(30)    NOT NULL UNIQUE,
    is_package            TINYINT(1)     NOT NULL DEFAULT 0,
    package_code          VARCHAR(36)    NULL,
    creator_user_id       INT            NOT NULL,
    payer_user_id         INT            NOT NULL,
    recipient_id          INT            NOT NULL,
    service_id            INT            NOT NULL,
    caregiver_id          INT            NULL,
    start_time            DATETIME       NOT NULL,
    end_time              DATETIME       NOT NULL,
    pickup_address        VARCHAR(255)   NOT NULL,
    pickup_lat            DECIMAL(10,7)  NOT NULL,
    pickup_lng            DECIMAL(10,7)  NOT NULL,
    dropoff_address       VARCHAR(255)   NULL,
    dropoff_lat           DECIMAL(10,7)  NULL,
    dropoff_lng           DECIMAL(10,7)  NULL,
    total_amount          DECIMAL(12,2)  NOT NULL,
    credit_used           DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    gateway_paid          DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
    refund_amount         DECIMAL(12,2)  NOT NULL DEFAULT 0.00,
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
    override_deadline_at  DATETIME       NULL,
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
    CONSTRAINT chk_booking_time
        CHECK (end_time > start_time),
    CONSTRAINT chk_booking_amounts
        CHECK (total_amount >= 0 AND credit_used >= 0 AND gateway_paid >= 0
               AND refund_amount >= 0 AND caregiver_payout >= 0),
    CONSTRAINT chk_booking_payment_method
        CHECK (payment_method IN ('PAY_NOW', 'FAMILY_PAY', 'PAY_LATER')),
    CONSTRAINT chk_booking_payment_status
        CHECK (payment_status IN ('UNPAID', 'PAID', 'CREDITED_REFUND')),
    CONSTRAINT chk_booking_status
        CHECK (booking_status IN (
            'PENDING_PAYMENT', 'CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM',
            'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS', 'WAIT_REPORT',
            'PENDING_FINAL_PAYMENT', 'COMPLETED', 'CANCELLED'
        )),
    CONSTRAINT chk_booking_checkin_method
        CHECK (checkin_method IN ('OTP_GPS', 'REMOTE_APPROVE', 'GPS_AUTO_OVERRIDE')
               OR checkin_method IS NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE BookingCriteria (
    booking_id   INT  NOT NULL,
    criteria_id  INT  NOT NULL,

    PRIMARY KEY (booking_id, criteria_id),
    CONSTRAINT fk_bc_booking
        FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bc_criteria
        FOREIGN KEY (criteria_id) REFERENCES Criteria(criteria_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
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
-- PERFORMANCE INDEXES
-- ============================================================================
CREATE INDEX idx_bookings_schedule ON Bookings(caregiver_id, booking_status, start_time, end_time);
CREATE INDEX idx_bookings_creator ON Bookings(creator_user_id, booking_status);
CREATE INDEX idx_sos_escalation ON SOSAlerts(status, next_escalate_at);
CREATE INDEX idx_noti_user_unread ON Notifications(user_id, is_read, created_at);
CREATE INDEX idx_telemetry_recipient ON DeviceTelemetry(recipient_id, recorded_at);
CREATE INDEX idx_csr_date_caregiver ON CaregiverShiftRegistrations(work_date, caregiver_id, status);
CREATE INDEX idx_family_invitation_elderly_status ON FamilyLinkInvitations(elderly_user_id, status, created_at);
CREATE INDEX idx_family_invitation_family ON FamilyLinkInvitations(family_user_id, created_at);

-- ============================================================================
-- DEFAULT SYSTEM RULES (UC-24 & UC-25)
-- ============================================================================
INSERT INTO SystemRules (rule_key, rule_value, description) VALUES
('MIN_BOOKING_LEAD_MIN',      '60',   'Thoi gian dat lich truoc toi thieu (phut)'),
('BUFFER_BETWEEN_SHIFTS_MIN', '30',   'Thoi gian dem di chuyen toi thieu giua 2 ca (phut)'),
('EVV_RADIUS_METERS',         '200',  'Ban kinh GPS hop le khi Check-in/Check-out (met)'),
('CHECKIN_OVERRIDE_MIN',      '5',    'Thoi gian cho truoc khi tu dong mo khoa Check-in GPS cho ca dat ho (phut)'),
('CAREGIVER_COMMISSION_PCT',  '20',   'Ty le chiet khau nen tang tren moi ca hoan thanh (%)'),
('COMBO_DISCOUNT_PCT',        '10',   'Ty le giam gia cho goi Combo nhieu buoi (%)'),
('FREE_CANCEL_BEFORE_HOURS',  '12',   'Huy truoc so gio nay duoc hoan 100% vao credit_balance'),
('LATE_CANCEL_BEFORE_HOURS',  '2',    'Huy trong khoang nho hon so gio nay tinh phi huy muon'),
('MAX_PAY_LATER_LATE_CANCEL', '2',    'So lan huy muon Pay Later toi da truoc khi khoa tinh nang'),
('PAY_LATER_OVERDUE_HOURS',   '24',   'Thoi gian toi da de thanh toan sau Check-out truoc khi khoa vi pham'),
('MIN_HEART_RATE',            '50',   'Nguong nhip tim thap bat thuong (bpm)'),
('MAX_HEART_RATE',            '110',  'Nguong nhip tim cao bat thuong (bpm)'),
('MAX_SYSTOLIC_BP',           '140',  'Nguong huyet ap tam thu cao bat thuong (mmHg)'),
('SOS_ELDERLY_TIMEOUT_SEC',   '300',  'Thoi gian cho Elderly xac nhan I am Okay truoc khi bao Family (giay)'),
('SOS_FAMILY_TIMEOUT_SEC',    '180',  'Thoi gian cho Family kiem tra truoc khi day len Staff (giay)'),
('TREND_CONSECUTIVE_REPORTS',       '3',    'So ca bao cao bat thuong lien tiep de canh bao xu huong suc khoe'),
('MAX_SHIFTS_PER_CAREGIVER_PER_DAY', '2',  'So ca lam viec toi da moi Caregiver trong 1 ngay'),
('MAX_TOTAL_SHIFTS_PER_DAY',         '20', 'Tong so ca lam viec toi da toan he thong trong 1 ngay'),
('ALLOW_ADVANCE_SHIFT_REGISTRATION', '1',  'Cho phep Caregiver dang ky ca truoc (1: Co, 0: Chi trong ngay)'),
('MAX_ADVANCE_REGISTRATION_DAYS',    '7',  'So ngay toi da Caregiver duoc dang ky ca truoc (mac dinh 7 ngay)');
