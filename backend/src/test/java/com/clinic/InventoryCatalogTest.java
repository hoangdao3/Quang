package com.clinic;

import com.product_inventory_service.product_inventory_service.entity.Product;
import com.product_inventory_service.product_inventory_service.repository.ProductRepository;
import com.product_inventory_service.product_inventory_service.service.InventoryService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class InventoryCatalogTest {
    @Autowired ProductRepository products;
    @Autowired InventoryService inventory;
    @Autowired com.service.sys_srv.repository.BranchRepository branches;

    @Test void firstReceiptIsBranchSpecific() {
        var testBranch = new com.service.sys_srv.entity.Branch();
        testBranch.setBranchName("Inventory test " + UUID.randomUUID());
        UUID branch = branches.saveAndFlush(testBranch).getId();
        Product product = new Product();
        product.setProductName("Catalog-" + UUID.randomUUID());
        product.setPrice(BigDecimal.ONE);
        products.saveAndFlush(product);
        String name = product.getProductName().toLowerCase();
        var initial = inventory.catalog(branch, name, false, 0, 1);
        assertThat(initial.getTotalElements()).isOne();
        assertThat(initial.getContent().getFirst().branchId()).isEqualTo(branch);
        assertThat(initial.getContent().getFirst().quantity()).isZero();
        assertThat(inventory.checkInventoryExists(branch, product.getId())).isFalse();
        inventory.updateStock(branch, product.getId(), 5);
        inventory.updateStock(branch, product.getId(), -2);
        assertThat(inventory.catalog(branch, name, true, 0, 1).getContent().getFirst().quantity()).isEqualTo(3);
        assertThat(inventory.catalog(UUID.randomUUID(), name, false, 0, 1).getContent().getFirst().quantity()).isZero();
    }
}
