package com.service.medical_record_service.controller;
import com.service.medical_record_service.service.BillService;
import com.service.medical_record_service.dto.request.*;
import com.service.medical_record_service.dto.response.StockShortage;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import java.util.*;
@RestController
@RequestMapping("/bills")
@RequiredArgsConstructor
public class BillController {
  private final BillService bills;
  @PostMapping public ResponseEntity<Map<String,Object>> createBill(@RequestBody CreateBillRequest r) { return bills.createBill(r); }
  @PostMapping("/prod") public ResponseEntity<Map<String,Object>> createBillProducts(@RequestBody CreateBillRequest r) { return bills.createBillProducts(r); }
  @PostMapping("/staff-purchase") public ResponseEntity<Map<String,Object>> staffPurchase(@RequestHeader(value="X-Staff-Id", required=false) UUID staff, @RequestHeader(value="X-Staff-Branch-Id", required=false) UUID branch, @RequestBody CreateBillRequest r) { return bills.staffPurchase(staff, branch, r); }
  @PostMapping("/online-purchase") public ResponseEntity<Map<String,Object>> onlinePurchase(@RequestBody CreateBillRequest r) { return bills.onlinePurchase(r); }
  @GetMapping("/{id}") public ResponseEntity<Map<String,Object>> getBill(@PathVariable UUID id) { return bills.getBill(id); }
  @PostMapping("/search") public ResponseEntity<Map<String,Object>> searchBills(@RequestBody BillSearchRequest r) { return bills.searchBills(r); }
  @GetMapping("/{id}/check-stock") public ResponseEntity<List<StockShortage>> checkStockForBill(@PathVariable UUID id) { return bills.checkStockForBill(id); }
  @PostMapping("/{id}/mark-paid") public ResponseEntity<Map<String,Object>> markBillPaid(@PathVariable UUID id) { return bills.markBillPaid(id); }
}
