package com.service.medical_record_service.controller;
import com.service.medical_record_service.service.BillService;
import com.clinic.api.PageResponse;
import com.service.medical_record_service.dto.response.OrderSummary;
import com.service.medical_record_service.dto.request.*;
import com.service.medical_record_service.dto.response.StockShortage;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import java.util.*;
import java.security.Principal;
import com.service.sys_srv.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/bills")
@RequiredArgsConstructor
public class BillController {
  private final BillService bills;
  private final com.service.appointment_service.service.BankTransferService transfers;
  private final com.service.sys_srv.repository.UserRepository users;
  private User current(Principal principal) {
    return users.findByEmail(principal.getName()).orElseThrow();
  }

  private CreateBillRequest staffRequest(CreateBillRequest r, User staff) {
    if (staff.getBranchId() == null || (r.branchId() != null && !staff.getBranchId().equals(r.branchId())))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    return new CreateBillRequest(r.patientId(), staff.getId(), staff.getBranchId(), r.billType(), r.totalAmount(),
            r.items(), r.note(), r.recipientName(), r.recipientPhone(), r.recipientAddress());
  }
  @PostMapping public ResponseEntity<Map<String,Object>> createBill(@RequestBody CreateBillRequest r, Principal principal) {
    return bills.createBill(staffRequest(r, current(principal)));
  }
  @PostMapping("/prod") public ResponseEntity<Map<String,Object>> createBillProducts(@RequestBody CreateBillRequest r, Principal principal) {
    return bills.createBillProducts(staffRequest(r, current(principal)));
  }
  @PostMapping("/staff-purchase") public ResponseEntity<Map<String,Object>> staffPurchase(@RequestBody CreateBillRequest r, Principal principal) {
    User staff = current(principal);
    return bills.staffPurchase(staff.getId(), staff.getBranchId(), staffRequest(r, staff));
  }
  @PostMapping("/online-purchase") public ResponseEntity<Map<String,Object>> onlinePurchase(@RequestBody CreateBillRequest r, Principal principal) {
    var user = current(principal);
    return bills.onlinePurchase(new CreateBillRequest(user.getId(), user.getId(), r.branchId(), r.billType(), r.totalAmount(), r.items(), r.note(), r.recipientName(), r.recipientPhone(), r.recipientAddress()));
  }
  @GetMapping("/{id}") public ResponseEntity<Map<String,Object>> getBill(@PathVariable UUID id, Principal principal) {
    bills.requireOwner(id, current(principal).getId());
    return bills.getBill(id);
  }
  @GetMapping("/mine/orders")
  public PageResponse<OrderSummary> myOrders(Principal principal,
          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
    var user = current(principal);
    return bills.ordersForPatient(user.getId(), page, size);
  }
  @PostMapping("/search") public ResponseEntity<Map<String,Object>> searchBills(@RequestBody BillSearchRequest r, Principal principal) {
    return bills.searchBills(r, current(principal).getId());
  }
  @GetMapping("/{id}/check-stock") public ResponseEntity<List<StockShortage>> checkStockForBill(@PathVariable UUID id, Principal principal) {
    bills.requireOwner(id, current(principal).getId());
    return bills.checkStockForBill(id);
  }
  @PostMapping("/{id}/mark-paid") public ResponseEntity<?> markBillPaid(@PathVariable UUID id, Principal principal) { return ResponseEntity.ok(transfers.confirmBill(id, principal.getName())); }
}
