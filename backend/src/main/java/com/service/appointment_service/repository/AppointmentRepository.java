package com.service.appointment_service.repository;

import com.service.appointment_service.entity.Appointment;
import com.service.appointment_service.entity.Enum.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID>, JpaSpecificationExecutor<Appointment> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Appointment a where a.id = :id")
    java.util.Optional<Appointment> findForPayment(@org.springframework.data.repository.query.Param("id") UUID id);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Appointment> findByIdAndBranchId(UUID id, UUID branchId);

    @org.springframework.data.jpa.repository.Query("select m.appointmentId from MedicalRecord m where m.appointmentId in :ids")
    java.util.Set<UUID> recordedIds(@org.springframework.data.repository.query.Param("ids") List<UUID> ids);

    List<Appointment> findByPatientId(UUID patientId);
    org.springframework.data.domain.Page<Appointment> findByPatientId(UUID patientId, org.springframework.data.domain.Pageable pageable);
    List<Appointment> findByDoctorId(UUID doctorId);
    List<Appointment> findByBranchId(UUID branchId);
    List<Appointment> findByDoctorIdAndAppointmentTimeBetween(UUID doctorId, OffsetDateTime startTime, OffsetDateTime endTime);
    List<Appointment> findByPatientIdAndAppointmentTimeBetween(UUID patientId, OffsetDateTime startTime, OffsetDateTime endTime);
    List<Appointment> findByStatusAndAppointmentTimeBetween(
            AppointmentStatus status,
            OffsetDateTime start,
            OffsetDateTime end
    );

    boolean existsByDoctorIdAndAppointmentTime(UUID doctorId, OffsetDateTime appointmentTime);
    boolean existsByDoctorIdAndAppointmentTimeAndStatusNot(UUID doctorId, OffsetDateTime appointmentTime, AppointmentStatus excludedStatus);
}
