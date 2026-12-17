package com.service.medical_record_service.repository;

import com.service.medical_record_service.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, UUID> {
    @org.springframework.data.jpa.repository.Query("""
        select a.status as status, count(r) as count
        from MedicalRecord r, Appointment a
        where r.appointmentId = a.id and a.branchId = :branchId
        group by a.status
        """)
    List<RecordCount> countByStatusAtBranch(UUID branchId);

    interface RecordCount {
        com.service.appointment_service.entity.Enum.AppointmentStatus getStatus();
        long getCount();
    }

    Optional<MedicalRecord> findByAppointmentId(UUID appointmentId);

    Page<MedicalRecord> findByAppointmentIdIn(List<UUID> appointmentIds, Pageable pageable);
}
