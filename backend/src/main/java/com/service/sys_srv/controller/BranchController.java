package com.service.sys_srv.controller;

import com.service.sys_srv.dto.response.BranchSimpleDto;
import com.service.sys_srv.entity.Branch;
import com.service.sys_srv.service.BranchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/branches")
@RequiredArgsConstructor
public class BranchController {

    private final BranchService branchService;
    private final com.service.sys_srv.repository.BranchRepository branches;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('admin')")
    public com.clinic.api.PageResponse<Branch> page(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="10") int size, @RequestParam(defaultValue="") String q) {
        String term = "%" + q.strip().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return com.clinic.api.PageResponse.of(branches.findAll((root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("branchName")), term, '\\'), cb.like(cb.lower(root.get("address")), term, '\\')),
                org.springframework.data.domain.PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100),
                        org.springframework.data.domain.Sort.by("branchName", "id"))));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<Branch> createBranch(@RequestBody Branch branch) {
        return ResponseEntity.ok(branchService.createBranch(branch));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<Branch> updateBranch(@PathVariable UUID id, @RequestBody Branch branch) {
        return ResponseEntity.ok(branchService.updateBranch(id, branch));
    }

    @GetMapping
    public ResponseEntity<List<Branch>> getAllBranches() {
        return ResponseEntity.ok(branchService.getAllBranches());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Branch> getBranchById(@PathVariable UUID id) {
        try {
            return ResponseEntity.ok(branchService.getBranchById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/simple")
    public ResponseEntity<List<BranchSimpleDto>> getAllBranchesSimple() {
        return ResponseEntity.ok(branchService.getAllBranchesSimple());
    }
}
