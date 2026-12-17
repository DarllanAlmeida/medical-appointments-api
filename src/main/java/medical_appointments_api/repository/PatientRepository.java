package medical_appointments_api.repository;

import medical_appointments_api.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    List<Patient> findAllByClinicId(Long clinicId);

    Optional<Patient> findByIdAndClinicId(Long id, Long clinicId);

    // Used by normal listings: a soft-deleted (inactive) patient stays reachable by id (see
    // findByIdAndClinicId above, still used for GET /{id}) but never shows up in a list.
    List<Patient> findAllByClinicIdAndActiveTrue(Long clinicId);

    // A patient has no direct doctor field: "belongs to" a doctor means they have at least one
    // appointment with that doctor. Used to scope a DOCTOR-role user's view to their own patients.
    @Query("SELECT DISTINCT p FROM Patient p JOIN Appointment a ON a.patient = p "
            + "WHERE p.clinic.id = :clinicId AND a.doctor.id = :doctorId AND p.active = true")
    List<Patient> findAllByClinicIdAndDoctorId(@Param("clinicId") Long clinicId, @Param("doctorId") Long doctorId);

    // Deliberately no "AND p.active = true" here (unlike the list method above): fetching a
    // single record by id must keep working for an inactive/soft-deleted patient, so a doctor can
    // still open a historical appointment's patient record - it's only excluded from listings.
    @Query("SELECT DISTINCT p FROM Patient p JOIN Appointment a ON a.patient = p "
            + "WHERE p.id = :id AND p.clinic.id = :clinicId AND a.doctor.id = :doctorId")
    Optional<Patient> findByIdAndClinicIdAndDoctorId(
            @Param("id") Long id, @Param("clinicId") Long clinicId, @Param("doctorId") Long doctorId);
}
