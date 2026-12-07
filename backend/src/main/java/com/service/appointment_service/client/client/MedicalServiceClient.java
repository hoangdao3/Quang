package com.service.appointment_service.client.client;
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
import com.service.appointment_service.client.dto.*;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class MedicalServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.medical_record_service.service.ClinicService clinic;
  @Autowired @Lazy private com.service.medical_record_service.service.ProtocolService protocols;
  @Autowired @Lazy private com.service.medical_record_service.service.MedicalRecordService records;
  @Autowired @Lazy private com.service.medical_record_service.service.BillService bills;

  public ServiceDto getServiceById(UUID id) { return map(clinic.getServiceById(id), ServiceDto.class); }
  public List<ServiceMaterialDto> getMaterialsForService(UUID id) { return list(clinic.getMaterialsForService(id), ServiceMaterialDto.class); }
  public ProtocolDto getProtocolById(UUID id) { return map(protocols.getProtocolById(id), ProtocolDto.class); }
  public Map<String, BigDecimal> getBillTotal(UUID id, String type) { return Map.of("totalAmount", records.calculateBillTotal(id, com.service.medical_record_service.entity.Enum.BillType.valueOf(type))); }
  public void triggerDeductStock(UUID id) { records.triggerDeductStock(id); }
  public MedicalRecordDto getRecordByAppointmentId(UUID id) { return new MedicalRecordDto(records.getRecordByAppointmentId(id).getId()); }
  public UUID getPrimaryServiceForAppointment(UUID appointmentId) {
    var performed = records.getRecordByAppointmentId(appointmentId).getPerformedServices();
    return performed == null || performed.isEmpty() ? null : performed.getFirst().getId().getServiceId();
  }
  public List<StockShortageDto> checkStock(UUID id) { return list(records.checkStock(id), StockShortageDto.class); }
  public Map<String, Object> createBill(BillRequestDto request) { return body(bills.createBill(map(request, com.service.medical_record_service.dto.request.CreateBillRequest.class))); }
  public Map<String, Object> createBillProducts(BillRequestDto request) { return body(bills.createBillProducts(map(request, com.service.medical_record_service.dto.request.CreateBillRequest.class))); }
  public void markBillPaid(UUID id) { body(bills.markBillPaid(id)); }
  public Map<String, Object> getBillById(UUID id) { return body(bills.getBill(id)); }
  public List<StockShortageDto> checkStockForBill(UUID id) { return list(body(bills.checkStockForBill(id)), StockShortageDto.class); }

}
