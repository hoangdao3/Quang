package com.service.medical_record_service.repository;

import com.service.medical_record_service.entity.Bill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.UUID;

public interface BillRepository extends JpaRepository<Bill, UUID>, JpaSpecificationExecutor<Bill> {
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select b from Bill b where b.id = :id")
  java.util.Optional<Bill> findForSettlement(@org.springframework.data.repository.query.Param("id") UUID id);

  List<Bill> findByPatientId(UUID patientId);

  List<Bill> findByBranchId(UUID branchId);

}
