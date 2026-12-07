package com.clinic;

import com.service.medical_record_service.service.BillService;
import com.service.medical_record_service.repository.BillRepository;
import com.service.medical_record_service.repository.BillLineRepository;
import com.service.medical_record_service.entity.Bill;
import com.service.medical_record_service.entity.BillLine;
import com.service.medical_record_service.entity.Enum.BillStatus;
import com.service.medical_record_service.entity.Enum.BillType;
import com.product_inventory_service.product_inventory_service.repository.InventoryRepository;
import com.product_inventory_service.product_inventory_service.repository.ProductRepository;
import com.product_inventory_service.product_inventory_service.entity.Inventory;
import com.product_inventory_service.product_inventory_service.entity.InventoryId;
import com.product_inventory_service.product_inventory_service.entity.Product;
import com.service.sys_srv.repository.BranchRepository;
import com.service.sys_srv.entity.Branch;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BillingTransactionTest {
    @Autowired BillService billing;
    @Autowired BillRepository bills;
    @Autowired BillLineRepository lines;
    @Autowired InventoryRepository inventory;
    @Autowired ProductRepository products;
    @Autowired BranchRepository branches;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;

    @Test
    void settlementIsIdempotentAndRollsBackAllDeductionsOnFailure() {
        // Each fixture uses new IDs; existing/restored project records are untouched.
        Branch branch = new Branch();
        branch.setBranchName("Transaction test " + UUID.randomUUID());
        branch = branches.save(branch);
        Product first = product("Transaction product 1");
        Product second = product("Transaction product 2");
        InventoryId firstId = stock(branch.getId(), first.getId(), 10);
        InventoryId secondId = stock(branch.getId(), second.getId(), 1);
        Bill paid = bill(branch.getId(), first.getId(), 2);
        Bill failing = bill(branch.getId(), first.getId(), 3);
        line(failing, second.getId(), 2);
        try {
            billing.markBillPaid(paid.getId());
            billing.markBillPaid(paid.getId());
            assertThat(inventory.findById(firstId).orElseThrow().getQuantity()).isEqualTo(8);
            assertThatThrownBy(() -> billing.markBillPaid(failing.getId())).isInstanceOf(RuntimeException.class);
            assertThat(inventory.findById(firstId).orElseThrow().getQuantity()).isEqualTo(8);
            assertThat(inventory.findById(secondId).orElseThrow().getQuantity()).isEqualTo(1);
            assertThat(bills.findById(failing.getId()).orElseThrow().getStatus()).isEqualTo(BillStatus.PENDING);
        } finally {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                lines.deleteAll(lines.findByBillId(paid.getId()));
                lines.deleteAll(lines.findByBillId(failing.getId()));
                bills.deleteAllById(java.util.List.of(paid.getId(), failing.getId()));
                inventory.deleteAllById(java.util.List.of(firstId, secondId));
                products.deleteAllById(java.util.List.of(first.getId(), second.getId()));
            });
            branches.deleteById(branch.getId());
        }
    }
    private Product product(String name) {
        Product product = new Product(); product.setProductName(name); product.setPrice(BigDecimal.TEN);
        return products.save(product);
    }
    private InventoryId stock(UUID branch, UUID product, int quantity) {
        InventoryId id = new InventoryId(); id.setBranchId(branch); id.setProductId(product);
        Inventory item = new Inventory(); item.setId(id); item.setQuantity(quantity); inventory.save(item);
        return id;
    }
    private Bill bill(UUID branch, UUID product, int quantity) {
        Bill bill = new Bill(); bill.setBranchId(branch); bill.setBillType(BillType.DRUG_PAYMENT); bill.setTotalAmount(BigDecimal.TEN);
        bill = bills.save(bill); line(bill, product, quantity); return bill;
    }
    private void line(Bill bill, UUID product, int quantity) {
        BillLine line = new BillLine(); line.setBill(bill); line.setProductId(product); line.setQuantity(quantity);
        line.setUnitPrice(BigDecimal.TEN); line.setLineAmount(BigDecimal.TEN.multiply(BigDecimal.valueOf(quantity))); lines.save(line);
    }
}
