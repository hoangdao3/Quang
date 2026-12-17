package com.reporting_service.reporting_service.service;

import com.reporting_service.reporting_service.client.BillSearchItemDto;
import com.reporting_service.reporting_service.client.MedicalRecordServiceClient;
import com.reporting_service.reporting_service.dto.request.RevenueReportRequest;
import com.reporting_service.reporting_service.dto.response.RevenueReportDto;
import com.reporting_service.reporting_service.dto.response.TopProductDto;
import com.service.medical_record_service.entity.Enum.BillType;
import com.service.medical_record_service.repository.BillLineRepository;
import org.springframework.data.domain.PageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RevenueReportService {

    private final MedicalRecordServiceClient medicalRecordServiceClient;
    private final BillLineRepository billLines;

    public RevenueReportDto generateRevenueReport(RevenueReportRequest request) {
        try {
            log.info("Generating revenue report for period: {} to {}", request.startDate(), request.endDate());

            List<BillSearchItemDto> allBills = medicalRecordServiceClient.searchBills(
                    request.billType(), null, request.startDate(), request.endDate(), request.branchId());
            List<BillSearchItemDto> bills = allBills.stream().filter(bill -> "PAID".equals(bill.status())).toList();

            // Tính toán các chỉ số chính
            BigDecimal totalRevenue = bills.stream()
                    .map(BillSearchItemDto::totalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Integer totalBills = allBills.size();
            Integer paidBills = bills.size();
            int pendingBills = (int) allBills.stream()
                    .filter(bill -> "PENDING".equals(bill.status()) || "AWAITING_CONFIRMATION".equals(bill.status()))
                    .count();
            Double paymentRate = totalBills > 0 ? (paidBills * 100.0 / totalBills) : 0.0;

            // Phân tích theo loại bill
            Map<String, BigDecimal> revenueByBillType = bills.stream()
                    .collect(Collectors.groupingBy(
                            BillSearchItemDto::billType,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BillSearchItemDto::totalAmount,
                                    BigDecimal::add)
                    ));

            // Phân tích theo nhánh
            Map<String, BigDecimal> revenueByBranch = bills.stream()
                    .collect(Collectors.groupingBy(
                            bill -> bill.branchId().toString(),
                            Collectors.reducing(BigDecimal.ZERO,
                                    BillSearchItemDto::totalAmount,
                                    BigDecimal::add)
                    ));

            String period = formatPeriod(request.startDate(), request.endDate());

            return new RevenueReportDto(
                    period,
                    totalRevenue,
                    totalBills,
                    paidBills,
                    pendingBills,
                    Math.round(paymentRate * 100.0) / 100.0,
                    revenueByBillType,
                    revenueByBranch,
                    topProducts(request, totalRevenue)
            );

        } catch (Exception e) {
            log.error("Error generating revenue report", e);
            throw new RuntimeException("Failed to generate revenue report: " + e.getMessage());
        }
    }

    private List<TopProductDto> topProducts(RevenueReportRequest request, BigDecimal totalRevenue) {
        BillType type = request.billType() == null ? null : BillType.valueOf(request.billType());
        return billLines.topProducts(type, request.branchId(), request.startDate(), request.endDate(), PageRequest.of(0, 10))
                .stream().map(row -> new TopProductDto(row.getProductName(), row.getQuantity(), row.getRevenue(),
                        totalRevenue.signum() == 0 ? 0.0 : row.getRevenue().movePointRight(2)
                                .divide(totalRevenue, 2, RoundingMode.HALF_UP).doubleValue()))
                .toList();
    }

    private String formatPeriod(Instant startDate, Instant endDate) {
        if (startDate == null || endDate == null) {
            return "All time";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
        return formatter.format(startDate) + " to " + formatter.format(endDate);
    }
}
