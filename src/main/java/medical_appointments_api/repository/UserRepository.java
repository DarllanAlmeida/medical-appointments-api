package medical_appointments_api.repository;

import medical_appointments_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailAndClinicId(String email, Long clinicId);
}
