package medical_appointments_api.repository;

import medical_appointments_api.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findAllByClinicId(Long clinicId);

    Optional<Appointment> findByIdAndClinicId(Long id, Long clinicId);

    // Scopes a DOCTOR-role user's view to only their own appointments.
    List<Appointment> findAllByClinicIdAndDoctorId(Long clinicId, Long doctorId);

    Optional<Appointment> findByIdAndClinicIdAndDoctorId(Long id, Long clinicId, Long doctorId);

    /**
     * True if this doctor already has a non-cancelled appointment starting within
     * (windowStart, windowEnd) — an open interval, so a candidate exactly duration-minutes away
     * from an existing one is a back-to-back booking, not an overlap. excludeId lets an update
     * check against every other appointment without tripping over itself.
     */
    @Query("SELECT COUNT(a) > 0 FROM Appointment a WHERE a.doctor.id = :doctorId AND a.clinic.id = :clinicId "
            + "AND a.status <> medical_appointments_api.entity.AppointmentStatus.CANCELLED "
            + "AND (:excludeId IS NULL OR a.id <> :excludeId) "
            + "AND a.dateTime > :windowStart AND a.dateTime < :windowEnd")
    boolean existsOverlapping(
            @Param("doctorId") Long doctorId,
            @Param("clinicId") Long clinicId,
            @Param("excludeId") Long excludeId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd);
}
