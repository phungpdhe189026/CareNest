-- Add certificate uploads to an existing CareNest database without recreating tables.
-- Safe to rerun; existing Caregiver rows and certificate URLs are preserved.
USE carenest;

SET @carenest_license_file_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'Caregivers'
      AND COLUMN_NAME = 'license_file_url'
);

SET @carenest_license_file_sql = IF(
    @carenest_license_file_exists = 0,
    'ALTER TABLE Caregivers ADD COLUMN license_file_url VARCHAR(255) NULL AFTER license_number',
    'SELECT 1'
);

PREPARE carenest_license_file_migration FROM @carenest_license_file_sql;
EXECUTE carenest_license_file_migration;
DEALLOCATE PREPARE carenest_license_file_migration;
