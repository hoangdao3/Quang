package com.reporting_service.reporting_service.client;
import com.clinic.internal.LocalModuleAdapter;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import com.service.medical_record_service.repository.spec.BillSpecifications;
import com.service.medical_record_service.entity.Enum.BillType;
import com.service.medical_record_service.entity.Enum.BillStatus;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class MedicalRecordServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.medical_record_service.repository.BillRepository bills;

  public List<BillSearchItemDto> searchBills(String type, String status, Instant start, Instant end, UUID branchId) {
    var spec = BillSpecifications.build(type == null ? null : BillType.valueOf(type), status == null ? null : BillStatus.valueOf(status), branchId, null, null, null);
    spec = spec.and((root, query, cb) -> {
      var date = cb.<Instant>coalesce(root.get("paidAt"), root.get("createdAt"));
      var from = start == null ? cb.conjunction() : cb.greaterThanOrEqualTo(date, start);
      var to = end == null ? cb.conjunction() : cb.lessThanOrEqualTo(date, end);
      return cb.and(from, to);
    });
    var result = bills.findAll(spec);
    return result.stream().map(b -> new BillSearchItemDto(b.getId(), b.getBillType().name(), b.getStatus().name(),
        b.getBranchId(), b.getPatientId(), null, b.getTotalAmount(), b.getPaidAt(), b.getCreatedAt())).toList();
  }

}
