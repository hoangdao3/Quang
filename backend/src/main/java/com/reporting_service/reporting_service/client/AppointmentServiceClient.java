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

/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class AppointmentServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.appointment_service.service.AppointmentService appointments;

  public List<AppointmentResponseDto> getAllAppointments() { return list(appointments.getAllAppointments(), AppointmentResponseDto.class); }

}
