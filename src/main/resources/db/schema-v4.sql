ALTER TABLE reward_punishments DROP CONSTRAINT reward_type_check;
ALTER TABLE reward_punishments ADD CONSTRAINT reward_type_check CHECK (record_type IN ('Disciplinary action','Scholarship','Competition award'));
UPDATE sims_schema SET version=4;
