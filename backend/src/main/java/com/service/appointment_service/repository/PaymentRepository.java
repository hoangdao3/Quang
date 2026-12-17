package com.service.appointment_service.repository;

import com.service.appointment_service.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Payment> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Payment p where p.id = :id")
    Optional<Payment> findForConfirmation(@org.springframework.data.repository.query.Param("id") UUID id);
    @org.springframework.data.jpa.repository.Query("""
            select p from Payment p
            where p.paymentMethod = 'BANK_TRANSFER' and p.status = 'AWAITING_CONFIRMATION'
              and p.ownerId <> :staff
              and (exists (select b.id from Bill b where b.id = p.billId and b.branchId = :branch)
                or (p.billId is null and exists (select a.id from Appointment a
                      where a.id = p.relatedAppointmentId and a.branchId = :branch)))
            """)
    org.springframework.data.domain.Page<Payment> awaitingReceipt(UUID branch, UUID staff, org.springframework.data.domain.Pageable pageable);
    Optional<Payment> findByBillIdAndPaymentMethod(UUID billId, String paymentMethod);
    Optional<Payment> findByOrderId(String orderId);
//    Optional<Payment> findByAppointmentId(UUID appointmentId);
//    Optional<Payment> findByTransactionId(String transactionId);
}
