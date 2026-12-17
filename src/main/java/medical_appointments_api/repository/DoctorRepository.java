package medical_appointments_api.repository;

import medical_appointments_api.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findAllByClinicId(Long clinicId);

    Optional<Doctor> findByIdAndClinicId(Long id, Long clinicId);

    List<Doctor> findBySpecialtyIdAndClinicId(Long specialtyId, Long clinicId);

    // Used by normal listings: a soft-deleted (inactive) doctor stays reachable by id (see
    // findByIdAndClinicId above, still used for GET /{id}) but never shows up in a list.
    List<Doctor> findAllByClinicIdAndActiveTrue(Long clinicId);

    List<Doctor> findBySpecialtyIdAndClinicIdAndActiveTrue(Long specialtyId, Long clinicId);
}
