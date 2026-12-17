package com.service.medical_record_service.repository;

import com.service.medical_record_service.entity.BillLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;
import com.service.medical_record_service.entity.Enum.BillType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

public interface BillLineRepository extends JpaRepository<BillLine, UUID> {
    List<BillLine> findByBillId(UUID billId);

    @Query("""
        select coalesce(p.productName, cast(l.productId as string)) as productName,
               sum(l.quantity) as quantity,
               sum(coalesce(l.lineAmount, l.unitPrice * l.quantity, 0)) as revenue
        from BillLine l join l.bill b left join Product p on p.id = l.productId
        where l.productId is not null
          and b.status = com.service.medical_record_service.entity.Enum.BillStatus.PAID
          and b.billType <> com.service.medical_record_service.entity.Enum.BillType.SERVICE_PAYMENT
          and (cast(:type as string) is null or b.billType = :type)
          and (cast(:branch as uuid) is null or b.branchId = :branch)
          and (cast(:start as instant) is null or coalesce(b.paidAt, b.createdAt) >= :start)
          and (cast(:end as instant) is null or coalesce(b.paidAt, b.createdAt) <= :end)
        group by l.productId, p.productName
        order by sum(coalesce(l.lineAmount, l.unitPrice * l.quantity, 0)) desc, l.productId
        """)
    List<ProductSales> topProducts(BillType type, UUID branch, Instant start, Instant end, Pageable limit);

    interface ProductSales {
        String getProductName();
        long getQuantity();
        BigDecimal getRevenue();
    }
}
