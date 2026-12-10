-- Run once on an existing CareNest database to enable UC-03 family linking.
USE carenest;

CREATE TABLE IF NOT EXISTS FamilyLinkInvitations (
    invitation_id   INT          AUTO_INCREMENT PRIMARY KEY,
    family_user_id  INT          NOT NULL,
    elderly_user_id INT          NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at    DATETIME     NULL,
    CONSTRAINT fk_family_invitation_family
        FOREIGN KEY (family_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_family_invitation_elderly
        FOREIGN KEY (elderly_user_id) REFERENCES Users(user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_family_invitation_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED')),
    INDEX idx_family_invitation_elderly_status (elderly_user_id, status, created_at),
    INDEX idx_family_invitation_family (family_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
