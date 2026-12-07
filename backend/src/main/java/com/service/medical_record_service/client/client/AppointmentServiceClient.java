package com.service.medical_record_service.client.client;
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
import com.service.medical_record_service.client.dto.*;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class AppointmentServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.appointment_service.service.AppointmentService appointments;

  public AppointmentResponseDto getAppointmentById(UUID id) { return map(appointments.getAppointmentById(id), AppointmentResponseDto.class); }
  public PagedAppointmentResponse getAppointmentsForPatient(UUID id, int page, int size) {
    var result = appointments.getAppointmentsForPatient(id, page, size);
    return new PagedAppointmentResponse(list(result.getContent(), AppointmentResponseDto.class), result.getTotalPages(), result.getTotalElements(), result.getSize(), result.getNumber());
  }
  public ResponseEntity<Void> setServiceForAppointment(UUID id, Map<String, UUID> payload) {
    var appointment = appointments.findById(id);
    appointment.setServiceId(payload.get("serviceId"));
    appointments.save(appointment);
    return ResponseEntity.ok().build();
  }
  public void updateAppointmentStatusInternal(UUID id, InternalStatusUpdateRequest request) { appointments.updateAppointmentStatusFromInternal(id, request.status()); }

}
