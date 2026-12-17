CREATE TABLE waitlist_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    patient_id BIGINT DEFAULT NULL,
    doctor_id BIGINT DEFAULT NULL,
    reason VARCHAR(255) DEFAULT NULL,
    preferred_date DATE DEFAULT NULL,
    created_at DATETIME(6) DEFAULT NULL,
    clinic_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_waitlist_entry_patient FOREIGN KEY (patient_id) REFERENCES patient (id),
    CONSTRAINT fk_waitlist_entry_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id),
    CONSTRAINT fk_waitlist_entry_clinic FOREIGN KEY (clinic_id) REFERENCES clinic (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
