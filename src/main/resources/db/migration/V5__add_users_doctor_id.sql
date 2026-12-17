-- Links a DOCTOR-role user to their own Doctor record, so the application can scope a doctor's
-- view of patients/appointments to only the ones assigned to them. Nullable because ADMIN and
-- RECEPTIONIST users (and any DOCTOR user not yet linked) have no associated Doctor row.

ALTER TABLE users ADD COLUMN doctor_id BIGINT NULL;
ALTER TABLE users ADD CONSTRAINT fk_users_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id);
