package com.product_inventory_service.product_inventory_service.service;

import com.product_inventory_service.product_inventory_service.dto.request.DeductStockRequest;
import com.product_inventory_service.product_inventory_service.entity.Inventory;
import com.product_inventory_service.product_inventory_service.dto.response.InventoryResponseDto;
import com.product_inventory_service.product_inventory_service.entity.InventoryId;
import com.product_inventory_service.product_inventory_service.exception.AppException;
import com.product_inventory_service.product_inventory_service.exception.ERROR_CODE;
import com.product_inventory_service.product_inventory_service.repository.InventoryRepository;
import com.product_inventory_service.product_inventory_service.repository.ProductRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository; // Inject ProductRepository
    @Value("${inventory.warning.threshold:20}")
    private int stockThreshold;

    public Page<InventoryResponseDto> catalog(UUID branchId, String name, boolean byQuantity, int page, int size) {
        return inventoryRepository.catalog(branchId, name == null ? "" : name.trim(), byQuantity,
                PageRequest.of(page, size));
    }

    public List<Inventory> getInventoryByBranch(UUID branchId) {
        return inventoryRepository.findById_BranchId(branchId);
    }

    @Transactional
    public void removeEmptyStock(UUID branchId, UUID productId) {
        InventoryId id = new InventoryId();
        id.setBranchId(branchId);
        id.setProductId(productId);
        inventoryRepository.findForUpdate(id).ifPresent(inventory -> {
            if (inventory.getQuantity() != 0) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "Chỉ có thể xóa sản phẩm khi tồn kho bằng 0.");
            }
            inventoryRepository.delete(inventory);
        });
    }

    @Transactional
    public Inventory updateStock(UUID branchId, UUID productId, Integer quantityChange) {
        // Kiểm tra Product và Branch có tồn tại không
        productRepository.findById(productId).orElseThrow(() -> new AppException(ERROR_CODE.PRODUCT_NOT_FOUND));

        InventoryId inventoryId = new InventoryId();
        inventoryId.setBranchId(branchId);
        inventoryId.setProductId(productId);

        // Tìm bản ghi tồn kho, nếu chưa có thì tạo mới
        Inventory inventory = inventoryRepository.findForUpdate(inventoryId)
                .orElse(new Inventory());

        if (inventory.getId() == null) {
            inventory.setId(inventoryId);
            inventory.setQuantity(0);
        }

        // Cập nhật số lượng
        int newQuantity = inventory.getQuantity() + quantityChange;
        if (newQuantity < 0) {
            throw new AppException(ERROR_CODE.INSUFFICIENT_STOCK);
        }
        inventory.setQuantity(newQuantity);

        return inventoryRepository.save(inventory);
    }

    @Transactional // Đảm bảo các thao tác DB trong hàm này là một khối duy nhất
    public Inventory deductStock(DeductStockRequest request) {
        if (request.getQuantityToDeduct() == null || request.getQuantityToDeduct() <= 0) {
            throw new IllegalArgumentException("Số lượng xuất kho phải lớn hơn 0.");
        }
        // 1. Xác định ID của bản ghi tồn kho

        System.out.println("--- DEBUG: BÊN NHẬN (product-inventory-service) ---");
        System.out.println("Đã nhận yêu cầu trừ kho cho Product ID: " + request.getProductId());
        System.out.println("Đã nhận yêu cầu trừ kho cho Branch ID: " + request.getBranchId());

        InventoryId inventoryId = new InventoryId();
        inventoryId.setBranchId(request.getBranchId());
        inventoryId.setProductId(request.getProductId());

        // 2. Lấy thông tin tồn kho, nếu không có thì báo lỗi
        Inventory inventory = inventoryRepository.findForUpdate(inventoryId)
                .orElseThrow(() -> new AppException(ERROR_CODE.INVENTORY_NOT_FOUND));

        // 3. Kiểm tra số lượng
        if (inventory.getQuantity() < request.getQuantityToDeduct()) {
            throw new AppException(ERROR_CODE.INSUFFICIENT_STOCK);
        }

        // 4. Trừ kho và lưu lại
        inventory.setQuantity(inventory.getQuantity() - request.getQuantityToDeduct());
        return inventoryRepository.save(inventory);
    }

    //test
    public boolean checkInventoryExists(UUID branchId, UUID productId) {
        InventoryId inventoryId = new InventoryId();
        inventoryId.setBranchId(branchId);
        inventoryId.setProductId(productId);

        // Trả về true nếu tìm thấy, false nếu không
        return inventoryRepository.findById(inventoryId).isPresent();
    }

    public Inventory getInventoryByBranchAndProduct(UUID branchId, UUID productId) {
        InventoryId inventoryId = new InventoryId();
        inventoryId.setBranchId(branchId);
        inventoryId.setProductId(productId);
        return inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new AppException(ERROR_CODE.INVENTORY_NOT_FOUND));
    }
    public Page<Inventory> searchInventoryByBranch(UUID branchId,
                                                   Integer minQuantity,
                                                   Integer maxQuantity,
                                                   Boolean lowStockOnly,
                                                   UUID productId,
                                                   int page,
                                                   int size,
                                                   Sort sort) {
        Pageable pageable = PageRequest.of(page, size, sort);

        if (productId != null) {
            return inventoryRepository.findById_BranchIdAndId_ProductId(branchId, productId, pageable);
        }
        if (lowStockOnly != null && lowStockOnly) {
            return inventoryRepository.findById_BranchIdAndQuantityLessThan(branchId, stockThreshold, pageable);
        }
        if (minQuantity != null && maxQuantity != null) {
            return inventoryRepository.findById_BranchIdAndQuantityBetween(branchId, minQuantity, maxQuantity, pageable);
        }
        return inventoryRepository.findById_BranchId(branchId, pageable);
    }

    public Page<Inventory> searchInventoryByBranchWithProductIds(UUID branchId,
                                                                 Integer minQuantity,
                                                                 Integer maxQuantity,
                                                                 Boolean lowStockOnly,
                                                                 List<UUID> productIds,
                                                                 int page,
                                                                 int size,
                                                                 Sort sort) {
        Pageable pageable = PageRequest.of(page, size, sort);

        if (productIds != null && !productIds.isEmpty()) {
            return inventoryRepository.findById_BranchIdAndId_ProductIdIn(branchId, productIds, pageable);
        }
        if (lowStockOnly != null && lowStockOnly) {
            return inventoryRepository.findById_BranchIdAndQuantityLessThan(branchId, stockThreshold, pageable);
        }
        if (minQuantity != null && maxQuantity != null) {
            return inventoryRepository.findById_BranchIdAndQuantityBetween(branchId, minQuantity, maxQuantity, pageable);
        }
        return inventoryRepository.findById_BranchId(branchId, pageable);
    }

    public Page<Inventory> searchLowStock(UUID branchId,
                                          int page,
                                          int size,
                                          Sort sort) {
        Pageable pageable = PageRequest.of(page, size, sort);
        if (branchId != null) {
            return inventoryRepository.findById_BranchIdAndQuantityLessThan(branchId, stockThreshold, pageable);
        }
        return inventoryRepository.findByQuantityLessThan(stockThreshold, pageable);
    }

}
