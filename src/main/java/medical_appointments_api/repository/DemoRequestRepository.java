package medical_appointments_api.repository;

import medical_appointments_api.entity.DemoRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DemoRequestRepository extends JpaRepository<DemoRequest, Long> {

    List<DemoRequest> findAllByOrderByCreatedAtDesc();
}
