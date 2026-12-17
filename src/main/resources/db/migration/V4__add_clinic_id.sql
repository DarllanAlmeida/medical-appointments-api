-- Retrofits multi-tenancy onto the existing single-tenant schema. Every pre-existing row
-- (specialty, patient, doctor, appointment, users) is assigned to one seeded "Default Clinic"
-- so no data is orphaned or lost; new clinics are created by the application from here on.

INSERT INTO clinic (name, active, created_at) VALUES ('Default Clinic', 1, NOW());

ALTER TABLE specialty ADD COLUMN clinic_id BIGINT NULL;
UPDATE specialty SET clinic_id = (SELECT id FROM clinic WHERE name = 'Default Clinic' LIMIT 1);
ALTER TABLE specialty MODIFY COLUMN clinic_id BIGINT NOT NULL;
ALTER TABLE specialty ADD CONSTRAINT fk_specialty_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id);

ALTER TABLE patient ADD COLUMN clinic_id BIGINT NULL;
UPDATE patient SET clinic_id = (SELECT id FROM clinic WHERE name = 'Default Clinic' LIMIT 1);
ALTER TABLE patient MODIFY COLUMN clinic_id BIGINT NOT NULL;
ALTER TABLE patient ADD CONSTRAINT fk_patient_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id);

ALTER TABLE doctor ADD COLUMN clinic_id BIGINT NULL;
UPDATE doctor SET clinic_id = (SELECT id FROM clinic WHERE name = 'Default Clinic' LIMIT 1);
ALTER TABLE doctor MODIFY COLUMN clinic_id BIGINT NOT NULL;
ALTER TABLE doctor ADD CONSTRAINT fk_doctor_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id);

ALTER TABLE appointment ADD COLUMN clinic_id BIGINT NULL;
UPDATE appointment SET clinic_id = (SELECT id FROM clinic WHERE name = 'Default Clinic' LIMIT 1);
ALTER TABLE appointment MODIFY COLUMN clinic_id BIGINT NOT NULL;
ALTER TABLE appointment ADD CONSTRAINT fk_appointment_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id);

ALTER TABLE users ADD COLUMN clinic_id BIGINT NULL;
UPDATE users SET clinic_id = (SELECT id FROM clinic WHERE name = 'Default Clinic' LIMIT 1);
ALTER TABLE users MODIFY COLUMN clinic_id BIGINT NOT NULL;
ALTER TABLE users ADD CONSTRAINT fk_users_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id);

-- Email is no longer globally unique: the same email may now exist once per clinic.
ALTER TABLE users DROP INDEX uk_users_email;
ALTER TABLE users ADD CONSTRAINT uk_users_email_clinic UNIQUE (email, clinic_id);
