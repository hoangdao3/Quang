package com.reporting_service.reporting_service.service;

import com.reporting_service.reporting_service.client.AppointmentResponseDto;
import com.reporting_service.reporting_service.client.AppointmentServiceClient;
import com.service.appointment_service.repository.AppointmentRepository;
import com.service.medical_record_service.repository.BillRepository;
import com.service.sys_srv.entity.Enum.UserRole;
import com.service.sys_srv.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportingService {
    private final AppointmentServiceClient appointmentServiceClient;
    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final BillRepository bills;

    public Dashboard dashboard() {
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate today = LocalDate.now(zone);
        LocalDate week = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate month = today.withDayOfMonth(1);
        LocalDate year = today.withDayOfYear(1);
        LocalDate chartStart = today.minusDays(6);
        LocalDate earliest = year.isBefore(chartStart) ? year : chartStart;
        var daily = bills.receiptsBetween(earliest.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant())
                .stream().collect(Collectors.groupingBy(row -> row.getPaidAt().atZone(zone).toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, BillRepository.Receipt::getTotalAmount, BigDecimal::add)));
        List<DailyRevenue> trend = chartStart.datesUntil(today.plusDays(1))
                .map(day -> new DailyRevenue(day, daily.getOrDefault(day, BigDecimal.ZERO))).toList();
        return new Dashboard(users.countByRoleIn(List.of(UserRole.doctor, UserRole.DOCTOR)),
                users.countByRoleIn(List.of(UserRole.staff, UserRole.STAFF)),
                users.countByRoleIn(List.of(UserRole.patient, UserRole.PATIENT)), appointments.count(),
                daily.getOrDefault(today, BigDecimal.ZERO), since(daily, week), since(daily, month), since(daily, year), trend);
    }

    private BigDecimal since(Map<LocalDate, BigDecimal> daily, LocalDate start) {
        return daily.entrySet().stream().filter(entry -> !entry.getKey().isBefore(start))
                .map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record DailyRevenue(LocalDate day, BigDecimal revenue) {}

    public record Dashboard(long doctors, long staff, long patients, long appointments, BigDecimal today,
                            BigDecimal week, BigDecimal month, BigDecimal year, List<DailyRevenue> trend) {}

    public Map<String, Object> generateSummaryReport() {
        // Gọi sang appointment-service để lấy dữ liệu
        List<AppointmentResponseDto> appointments = appointmentServiceClient.getAllAppointments();

        // Thực hiện tính toán
        long totalAppointments = appointments.size();
        BigDecimal totalRevenue = appointments.stream()
                .map(AppointmentResponseDto::priceAtBooking)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Trả về kết quả dưới dạng Map
        return Map.of(
                "totalAppointments", totalAppointments,
                "totalRevenue", totalRevenue
        );
    }
}
