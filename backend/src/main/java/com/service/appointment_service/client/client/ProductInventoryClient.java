package com.service.appointment_service.client.client;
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
import com.service.appointment_service.client.dto.DeductStockRequest;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class ProductInventoryClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.product_inventory_service.product_inventory_service.service.InventoryService inventory;

  public void deductStock(DeductStockRequest request) { inventory.deductStock(map(request, com.product_inventory_service.product_inventory_service.dto.request.DeductStockRequest.class)); }

}
