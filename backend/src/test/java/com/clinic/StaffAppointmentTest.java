package com.clinic;

import com.service.appointment_service.client.client.UserServiceClient;
import com.service.appointment_service.entity.Appointment;
import com.service.appointment_service.entity.Enum.AppointmentStatus;
import com.service.appointment_service.repository.AppointmentRepository;
import com.service.appointment_service.service.AppointmentService;
import com.service.appointment_service.service.EmailService;
import java.time.OffsetDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffAppointmentTest {
    final AppointmentRepository repo = mock(AppointmentRepository.class);
    final EmailService mail = mock(EmailService.class);
    final com.service.appointment_service.repository.PaymentRepository payments = mock(com.service.appointment_service.repository.PaymentRepository.class);
    final AppointmentService service = new AppointmentService(repo, null, mock(UserServiceClient.class),
            null, mail, payments, null, null);
    final UUID branch = UUID.randomUUID(), id = UUID.randomUUID();
    final Appointment appointment = new Appointment();

    StaffAppointmentTest() {
        appointment.setId(id);
        appointment.setBranchId(branch);
        appointment.setPatientId(UUID.randomUUID());
        appointment.setAppointmentTime(OffsetDateTime.now().plusDays(2));
        when(repo.findByIdAndBranchId(id, branch)).thenReturn(Optional.of(appointment));
        when(repo.findById(id)).thenReturn(Optional.of(appointment));
        when(repo.findForPayment(id)).thenReturn(Optional.of(appointment));
        when(repo.save(appointment)).thenReturn(appointment);
    }

    @Test void confirmThenCancel() {
        service.changeStaffStatus(branch, id, "CONFIRMED");
        assertEquals(AppointmentStatus.CONFIRMED, appointment.getStatus());
        service.changeStaffStatus(branch, id, "CANCELED");
        assertEquals(AppointmentStatus.CANCELED, appointment.getStatus());
        verify(mail).sendAppointmentCancellation(any());
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "CONFIRMED"));
    }

    @Test void cancelPending() {
        service.changeStaffStatus(branch, id, "CANCELED");
        assertEquals(AppointmentStatus.CANCELED, appointment.getStatus());
    }

    @Test void cannotCancelWhileTransferAwaitsReceipt() {
        var payment = new com.service.appointment_service.entity.Payment();
        payment.setStatus("AWAITING_CONFIRMATION");
        when(payments.findByOrderId("BANK-APPOINTMENT-" + id)).thenReturn(Optional.of(payment));
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "CANCELED"));
        assertEquals(AppointmentStatus.PENDING, appointment.getStatus());
        verifyNoInteractions(mail);
    }

    @Test void rejectWrongBranchOrInvalidStatusOrExistingRecord() {
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(UUID.randomUUID(), id, "CANCELED"));
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "COMPLETED"));
        appointment.setStatus(AppointmentStatus.PENDING_BILLING);
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "CANCELED"));
        appointment.setStatus(AppointmentStatus.PENDING);
        when(repo.recordedIds(List.of(id))).thenReturn(Set.of(id));
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "CONFIRMED"));
        assertThrows(ResponseStatusException.class, () -> service.changeStaffStatus(branch, id, "CANCELED"));
        verify(repo, never()).save(any());
        verifyNoInteractions(mail);
    }
}
