package com.service.medical_record_service.dto.response;

import com.service.medical_record_service.entity.Enum.BillStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderSummary(UUID id, Instant createdAt, String recipientName,
                           BigDecimal totalAmount, BillStatus status) {}
