package medical_appointments_api.repository;

import medical_appointments_api.entity.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {

    List<WaitlistEntry> findAllByClinicIdOrderByCreatedAtDesc(Long clinicId);
}
