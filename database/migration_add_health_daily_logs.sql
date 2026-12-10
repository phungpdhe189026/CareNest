-- Run once on an existing CareNest database to enable the shared daily wellness diary.
USE carenest;

CREATE TABLE IF NOT EXISTS HealthDailyLogs (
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

CREATE TABLE IF NOT EXISTS HealthDailyNotes (
    note_id             INT           AUTO_INCREMENT PRIMARY KEY,
    recipient_id        INT           NOT NULL,
    family_user_id      INT           NOT NULL,
    note_date           DATE          NOT NULL,
    note_text           VARCHAR(2000) NOT NULL,
    visible_to_elderly  TINYINT(1)    NOT NULL DEFAULT 0,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_health_daily_note_recipient
        FOREIGN KEY (recipient_id) REFERENCES CareRecipients(recipient_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_health_daily_note_family
        FOREIGN KEY (family_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT uq_health_daily_note_recipient_family_date UNIQUE (recipient_id, family_user_id, note_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
