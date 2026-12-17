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

  @org.springframework.data.jpa.repository.Query("""
      select b.paidAt as paidAt, b.totalAmount as totalAmount from Bill b
      where b.status = com.service.medical_record_service.entity.Enum.BillStatus.PAID
      and b.paidAt >= :start and b.paidAt < :end
      """)
  List<Receipt> receiptsBetween(java.time.Instant start, java.time.Instant end);

  interface Receipt {
    java.time.Instant getPaidAt();
    java.math.BigDecimal getTotalAmount();
  }

}
