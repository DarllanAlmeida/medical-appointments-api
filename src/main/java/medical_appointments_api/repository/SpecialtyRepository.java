package medical_appointments_api.repository;

import medical_appointments_api.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {

    List<Specialty> findAllByClinicId(Long clinicId);

    Optional<Specialty> findByIdAndClinicId(Long id, Long clinicId);

    // Used by normal listings: a soft-deleted (inactive) specialty stays reachable by id (see
    // findByIdAndClinicId above, still used for GET /{id}) but never shows up in a list.
    List<Specialty> findAllByClinicIdAndActiveTrue(Long clinicId);
}
