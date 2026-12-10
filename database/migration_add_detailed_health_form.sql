-- Run once on an existing CareNest database to store the detailed UC-05 exam form.
USE carenest;

ALTER TABLE CareRecipients
    ADD COLUMN medical_examination_json LONGTEXT NULL
    AFTER health_notes;
