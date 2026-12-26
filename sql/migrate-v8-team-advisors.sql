-- Expand the existing field without changing any stored advisor names.
SET @expand_team_advisor = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema=DATABASE() AND table_name='team_details' AND column_name='advisor'
             AND character_maximum_length<800),
    'ALTER TABLE team_details MODIFY COLUMN advisor VARCHAR(800) NOT NULL DEFAULT ''''',
    'DO 0'
);
PREPARE team_advisor_migration FROM @expand_team_advisor;
EXECUTE team_advisor_migration;
DEALLOCATE PREPARE team_advisor_migration;
