package com.service.medical_record_service.client.client;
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
import com.service.medical_record_service.client.dto.*;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class ProductInventoryClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.product_inventory_service.product_inventory_service.service.ProductService products;
  @Autowired @Lazy private com.product_inventory_service.product_inventory_service.service.InventoryService inventory;

  public ProductDto getProductById(UUID id) { return map(products.getProductById(id), ProductDto.class); }

  public Optional<ProductDto> findAvailableProduct(UUID id) {
    return products.findAvailableProduct(id).map(product -> map(product, ProductDto.class));
  }
  public void deductStock(DeductStockRequest request) { inventory.deductStock(map(request, com.product_inventory_service.product_inventory_service.dto.request.DeductStockRequest.class)); }
  @Transactional(readOnly = true, noRollbackFor = com.product_inventory_service.product_inventory_service.exception.AppException.class)
  public ApiResponse<InventoryResponseDto> getInventoryByBranchAndProduct(UUID branchId, UUID productId) {
    var stock = inventory.getInventoryByBranchAndProduct(branchId, productId);
    var product = products.getProductById(productId);
    var dto = map(Map.of("branchId", branchId, "productId", productId, "productName", product.getProductName(), "quantity", stock.getQuantity()), InventoryResponseDto.class);
    return new ApiResponse<>(0, "OK", dto);
  }

}
