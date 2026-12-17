package com.service.appointment_service.service;

import com.service.appointment_service.config.BankTransferConfig;
import com.service.appointment_service.entity.Appointment;
import com.service.appointment_service.entity.Enum.AppointmentStatus;
import com.service.appointment_service.entity.Payment;
import com.service.appointment_service.repository.AppointmentRepository;
import com.service.appointment_service.repository.PaymentRepository;
import com.service.appointment_service.client.client.MedicalServiceClient;
import com.service.medical_record_service.dto.request.BillLineRequest;
import com.service.medical_record_service.dto.request.CreateBillRequest;
import com.service.medical_record_service.entity.Bill;
import com.service.medical_record_service.entity.Enum.BillStatus;
import com.service.medical_record_service.repository.BillRepository;
import com.service.medical_record_service.repository.MedicalRecordRepository;
import com.service.medical_record_service.service.BillService;
import com.product_inventory_service.product_inventory_service.repository.ProductRepository;
import com.service.sys_srv.entity.User;
import com.service.sys_srv.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class BankTransferService {
    private final PaymentRepository payments;
    private final AppointmentRepository appointments;
    private final BillRepository bills;
    private final BillService billing;
    private final MedicalServiceClient medical;
    private final MedicalRecordRepository records;
    private final ProductRepository products;
    private final UserRepository users;
    private final BankTransferConfig config;

    public record View(UUID id, String orderId, String transferContent, BigDecimal amount, String status,
                       String purpose, UUID appointmentId, UUID billId, String patientName, String email,
                       Instant createdAt, Instant submittedAt, Instant paidAt, UUID confirmedBy,
                       BankTransferConfig.Details bankDetails) {}

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
    private User current(String email) {
        return users.findByEmail(email).orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập."));
    }

    private void requireOwner(User user, UUID owner) {
        if (!user.getId().equals(owner))
            throw error(HttpStatus.FORBIDDEN, "Chỉ chủ giao dịch được truy cập thanh toán này.");
    }
    private UUID staffBranch(User user) {
        if (!user.getRole().name().equalsIgnoreCase("staff") || user.getBranchId() == null)
            throw error(HttpStatus.FORBIDDEN, "Chỉ nhân viên được phân chi nhánh mới được xác nhận.");
        return user.getBranchId();
    }
    private Appointment ownedAppointment(UUID id, User user) {
        Appointment a = appointment(id);
        requireOwner(user, a.getPatientId());
        return a;
    }
    private Appointment appointment(UUID id) {
        Appointment a = appointments.findForPayment(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn."));
        if (a.getStatus() == AppointmentStatus.CANCELED)
            throw error(HttpStatus.CONFLICT, "Lịch hẹn đã bị hủy.");
        return a;
    }
    private Payment transfer(UUID id) {
        Payment p = payments.findForConfirmation(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy thanh toán."));
        if (!"BANK_TRANSFER".equals(p.getPaymentMethod()))
            throw error(HttpStatus.CONFLICT, "Đây là giao dịch cũ, không thuộc luồng chuyển khoản.");
        return p;
    }
    private Payment ownedTransfer(UUID id, User user) {
        Payment p = transfer(id);
        requireOwner(user, p.getOwnerId());
        return p;
    }
    private View view(Payment p) {
        User owner = p.getOwnerId() == null ? null : users.findById(p.getOwnerId()).orElse(null);
        return new View(p.getId(), p.getOrderId(), reference(p),
                p.getAmount(), p.getStatus(), p.getPurpose(), p.getRelatedAppointmentId(), p.getBillId(),
                owner == null ? "Khách hàng" : owner.getFullName(), owner == null ? "" : owner.getEmail(),
                p.getCreatedAt(), p.getSubmittedAt(), p.getPaidAt(), p.getConfirmedBy(), config.details());
    }
    private Payment create(String key, BigDecimal amount, UUID owner, String purpose, UUID appointmentId, UUID billId) {
        if (amount == null || amount.signum() <= 0)
            throw error(HttpStatus.CONFLICT, "Không có khoản tiền cần thanh toán.");
        Payment p = new Payment();
        p.setOrderId(key); p.setAmount(amount); p.setOwnerId(owner); p.setPurpose(purpose);
        p.setRelatedAppointmentId(appointmentId); p.setBillId(billId);
        p.setPaymentMethod("BANK_TRANSFER"); p.setStatus("PENDING");
        return p;
    }
    public View prepareAppointment(UUID id, String email) {
        User user = current(email);
        Appointment a = ownedAppointment(id, user);
        String key = "BANK-APPOINTMENT-" + id;
        var existing = payments.findByOrderId(key);
        if (existing.isPresent()) return view(existing.get());
        if (a.getStatus() != AppointmentStatus.PENDING && a.getStatus() != AppointmentStatus.PENDING_PAYMENT)
            throw error(HttpStatus.CONFLICT, "Lịch hẹn không còn chờ thanh toán.");
        Payment p = create(key, a.getPriceAtBooking(), a.getPatientId(), "APPOINTMENT", id, null);
        p.setAppointment(a);
        return view(payments.save(p));
    }
    public View prepareBill(UUID id, String email) {
        User user = current(email);
        Bill b = bills.findForSettlement(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hóa đơn."));
        requireOwner(user, b.getPatientId() == null ? b.getCreatorId() : b.getPatientId());
        // A medical bill may already belong to a prescription/service transfer.
        var linked = payments.findByBillIdAndPaymentMethod(id, "BANK_TRANSFER");
        if (linked.isPresent()) {
            requireOwner(user, linked.get().getOwnerId());
            return view(linked.get());
        }
        String key = "BANK-BILL-" + id;
        var existing = payments.findByOrderId(key);
        if (existing.isPresent()) return view(existing.get());
        if (b.getStatus() != BillStatus.PENDING)
            throw error(HttpStatus.CONFLICT, "Hóa đơn không còn chờ thanh toán.");
        if (!billing.checkStockForBill(id).getBody().isEmpty())
            throw error(HttpStatus.CONFLICT, "Không đủ tồn kho để thanh toán hóa đơn.");
        return view(payments.save(create(key, b.getTotalAmount(),
                b.getPatientId() == null ? b.getCreatorId() : b.getPatientId(), "BILL", null, id)));
    }
    public View prepareMedical(UUID id, String purpose, String email) {
        User user = current(email);
        Appointment a = ownedAppointment(id, user);
        String key = "BANK-" + purpose + "-" + id;
        var existing = payments.findByOrderId(key);
        if (existing.isPresent()) return view(existing.get());
        if ("SERVICE".equals(purpose) && a.getStatus() == AppointmentStatus.PAID_SERVICE)
            throw error(HttpStatus.CONFLICT, "Dịch vụ của lịch hẹn đã được thanh toán.");
        var record = records.findByAppointmentId(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Chưa có bệnh án."));
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        if ("SERVICE".equals(purpose)) {
            for (var link : record.getPerformedServices()) {
                for (var material : medical.getMaterialsForService(link.getId().getServiceId()))
                    quantities.merge(material.productId(), material.quantityConsumed(), Integer::sum);
            }
        } else {
            for (var item : record.getPrescriptionItems())
                quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        List<BillLineRequest> items = new ArrayList<>();
        for (var item : quantities.entrySet()) {
            BigDecimal price = "SERVICE".equals(purpose) ? BigDecimal.ZERO
                    : products.findById(item.getKey()).orElseThrow().getPrice();
            items.add(new BillLineRequest(item.getKey(), item.getValue(), price));
        }
        String type = "SERVICE".equals(purpose) ? "SERVICE_PAYMENT" : "DRUG_PAYMENT";
        BigDecimal total = medical.getBillTotal(record.getId(), type).get("totalAmount");
        if (total == null || total.signum() <= 0) throw error(HttpStatus.CONFLICT, "Không có khoản tiền cần thanh toán.");
        var response = billing.createBill(new CreateBillRequest(a.getPatientId(), user.getId(), a.getBranchId(),
                type, total, items, "Chuyển khoản " + purpose, null, null, null));
        UUID billId = UUID.fromString(response.getBody().get("billId").toString());
        if (!billing.checkStockForBill(billId).getBody().isEmpty())
            throw error(HttpStatus.CONFLICT, "Không đủ tồn kho để thanh toán.");
        return view(payments.save(create(key, total, a.getPatientId(), purpose, id, billId)));
    }
    public View get(UUID id, String email) { return view(ownedTransfer(id, current(email))); }

    public View submit(UUID id, String email) {
        Payment p = ownedTransfer(id, current(email));
        if ("PAID".equals(p.getStatus()) || "AWAITING_CONFIRMATION".equals(p.getStatus())) return view(p);
        if (!"PENDING".equals(p.getStatus())) throw error(HttpStatus.CONFLICT, "Trạng thái thanh toán không hợp lệ.");
        if (p.getRelatedAppointmentId() != null) ownedAppointment(p.getRelatedAppointmentId(), current(email));
        if (p.getBillId() != null) {
            Bill b = bills.findForSettlement(p.getBillId()).orElseThrow();
            if (b.getStatus() != BillStatus.PENDING) throw error(HttpStatus.CONFLICT, "Hóa đơn không còn chờ thanh toán.");
            b.setStatus(BillStatus.AWAITING_CONFIRMATION);
        }
        p.setStatus("AWAITING_CONFIRMATION"); p.setSubmittedAt(Instant.now());
        return view(p);
    }
    public Receipt confirm(UUID id, String email) {
        User user = current(email);
        UUID branch = staffBranch(user);
        Payment p = transfer(id);
        UUID transactionBranch = p.getBillId() != null
                ? bills.findById(p.getBillId()).map(Bill::getBranchId).orElse(null)
                : p.getAppointment() == null ? null : p.getAppointment().getBranchId();
        if (p.getOwnerId() == null || user.getId().equals(p.getOwnerId()) || !branch.equals(transactionBranch))
            throw error(HttpStatus.FORBIDDEN, "Giao dịch nằm ngoài phạm vi xác nhận của nhân viên.");
        if ("PAID".equals(p.getStatus())) return receipt(p);
        if (!"AWAITING_CONFIRMATION".equals(p.getStatus()))
            throw error(HttpStatus.CONFLICT, "Khách hàng chưa báo đã thanh toán.");
        Appointment a = p.getRelatedAppointmentId() == null ? null : appointment(p.getRelatedAppointmentId());
        if (p.getBillId() == null && a != null) {
            var bill = billing.createBill(new CreateBillRequest(a.getPatientId(), user.getId(), a.getBranchId(),
                    "APPOINTMENT_PAYMENT", p.getAmount(), List.of(), "Chuyển khoản " + p.getOrderId(), null, null, null));
            p.setBillId(UUID.fromString(bill.getBody().get("billId").toString()));
        }
        if (p.getBillId() == null) throw error(HttpStatus.CONFLICT, "Thanh toán chưa có hóa đơn.");
        billing.markBillPaid(p.getBillId());
        if (a != null && "APPOINTMENT".equals(p.getPurpose())) a.setStatus(AppointmentStatus.CONFIRMED);
        if (a != null && "SERVICE".equals(p.getPurpose()) && a.getStatus() != AppointmentStatus.COMPLETED)
            a.setStatus(AppointmentStatus.PAID_SERVICE);
        p.setStatus("PAID"); p.setPaidAt(Instant.now()); p.setConfirmedBy(user.getId());
        return receipt(p);
    }
    public Receipt confirmBill(UUID id, String email) {
        User staff = current(email);
        UUID branch = staffBranch(staff);
        Bill bill = bills.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hóa đơn."));
        if (!branch.equals(bill.getBranchId()) || staff.getId().equals(bill.getPatientId() == null ? bill.getCreatorId() : bill.getPatientId()))
            throw error(HttpStatus.FORBIDDEN, "Bạn không có quyền xác nhận hóa đơn này.");
        Payment p = payments.findByBillIdAndPaymentMethod(id, "BANK_TRANSFER")
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "Chưa có yêu cầu xác nhận chuyển khoản cho hóa đơn."));
        return confirm(p.getId(), email);
    }
    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100), Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }
    public Page<View> mine(String email, String status, int page, int size) {
        User user = current(email);
        return payments.findAll((root, query, cb) -> cb.and(
                cb.equal(root.get("paymentMethod"), "BANK_TRANSFER"),
                cb.equal(root.get("ownerId"), user.getId()),
                status == null || status.isBlank() ? cb.conjunction() : cb.equal(root.get("status"), status)
        ), pageRequest(page, size)).map(this::view);
    }
    public record Receipt(UUID id, String transferContent, BigDecimal amount, String purpose,
                          String status, Instant createdAt, Instant submittedAt) {}
    private Receipt receipt(Payment p) {
        return new Receipt(p.getId(), reference(p), p.getAmount(), p.getPurpose(),
                p.getStatus(), p.getCreatedAt(), p.getSubmittedAt());
    }
    private String reference(Payment p) {
        return "CK" + p.getId().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
    public Page<Receipt> queue(String email, int page, int size) {
        User staff = current(email);
        return payments.awaitingReceipt(staffBranch(staff), staff.getId(), pageRequest(page, size)).map(this::receipt);
    }
}
