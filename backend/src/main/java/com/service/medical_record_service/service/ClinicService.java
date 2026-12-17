package com.service.medical_record_service.service;

import com.service.medical_record_service.client.client.ProductInventoryClient;
import com.service.medical_record_service.dto.request.ServiceMaterialRequest;
import com.service.medical_record_service.dto.response.ServiceMaterialResponseDto;
import com.service.medical_record_service.dto.response.ServiceSimpleDto;
import com.service.medical_record_service.entity.Service;
import com.service.medical_record_service.entity.ServiceMaterial;
import com.service.medical_record_service.entity.ServiceMaterialId;
import com.service.medical_record_service.exception.AppException;
import com.service.medical_record_service.exception.ERROR_CODE;
import com.service.medical_record_service.repository.ServiceMaterialRepository;
import com.service.medical_record_service.repository.ServiceRepository;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ClinicService {
    private final ServiceRepository serviceRepository;
    private final ServiceMaterialRepository serviceMaterialRepository;
    private final ProductInventoryClient productInventoryClient;

    public List<Service> getAllServices(int page, int size, String search, String sortBy, String sortDir) {
        return searchServicesPage(page, size, search, sortBy, sortDir).getContent();
    }

    public org.springframework.data.domain.Page<Service> searchServicesPage(int page, int size, String search, String sortBy, String sortDir) {
        String field = java.util.Set.of("id", "serviceName", "price", "createdAt", "updatedAt", "active").contains(sortBy == null ? "" : sortBy) ? sortBy : "serviceName";
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(field).descending() : Sort.by(field).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100), sort.and(Sort.by("id")));
        Specification<Service> spec = (root, query, cb) -> {
            if (search == null || search.isBlank()) return cb.conjunction();
            String pattern = "%" + search.strip().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            return cb.or(cb.like(cb.lower(root.get("serviceName")), pattern, '\\'),
                    cb.like(cb.lower(root.get("description")), pattern, '\\'),
                    cb.like(((org.hibernate.query.criteria.JpaExpression<?>) root.get("price")).cast(String.class), pattern, '\\'));
        };
        return serviceRepository.findAll(spec, pageable);
    }

    public Service createService(Service service) {
        return serviceRepository.save(service);
    }

    public Service getServiceById(UUID id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new AppException(ERROR_CODE.SERVICE_NOT_FOUND));
    }

    public Service updateService(UUID id, Service serviceDetails) {
        Service existingService = getServiceById(id);

        existingService.setServiceName(serviceDetails.getServiceName());
        existingService.setDescription(serviceDetails.getDescription());
        existingService.setPrice(serviceDetails.getPrice());
        existingService.setActive(serviceDetails.isActive());

        return serviceRepository.save(existingService);
    }

    public void deleteService(UUID id) {
        Service existingService = getServiceById(id);
        existingService.setActive(false);

        serviceRepository.save(existingService);
    }

    public ServiceMaterial addMaterialToService(ServiceMaterialRequest request) {
        ServiceMaterialId id = new ServiceMaterialId();
        id.setServiceId(request.getServiceId());
        id.setProductId(request.getProductId());

        ServiceMaterial material = new ServiceMaterial();
        material.setId(id);
        material.setQuantityConsumed(request.getQuantityConsumed());

        return serviceMaterialRepository.save(material);
    }

    public ServiceMaterial updateMaterialInService(ServiceMaterialRequest request) {
        ServiceMaterialId id = new ServiceMaterialId();
        id.setServiceId(request.getServiceId());
        id.setProductId(request.getProductId());

        ServiceMaterial material = serviceMaterialRepository.findById(id)
            .orElse(new ServiceMaterial());
        material.setId(id);
        material.setQuantityConsumed(request.getQuantityConsumed());

        return serviceMaterialRepository.save(material);
    }

    public List<ServiceMaterialResponseDto> getMaterialsForService(UUID serviceId) {
        List<ServiceMaterial> materials = serviceMaterialRepository.findById_ServiceId(serviceId);
        return materials.stream()
                .map(material -> {
                    var productId = material.getId().getProductId();
                    String productName = null;
                    try {
                        var product = productInventoryClient.getProductById(productId);
                        productName = product != null ? product.productName() : null;
                    } catch (Exception e) {
                        productName = null;
                    }
                    return new ServiceMaterialResponseDto(
                        productId,
                        productName,
                        material.getQuantityConsumed()
                    );
                })
                .collect(Collectors.toList());
    }

    public List<ServiceSimpleDto> getAllServicesSimple() {
        return serviceRepository.findAll()
                .stream()
                .filter(Service::isActive)
                .map(service -> new ServiceSimpleDto(service.getId(), service.getServiceName()))
                .collect(Collectors.toList());
    }
}
