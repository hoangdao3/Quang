package com.service.appointment_service.controller;

import com.service.appointment_service.config.BankTransferConfig;
import com.service.appointment_service.service.BankTransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class BankTransferController {
    private final BankTransferService payments;
    private final BankTransferConfig config;

    @GetMapping("/config") public BankTransferConfig.Details config() { return config.details(); }
    @PostMapping("/appointments/{id}") public BankTransferService.View appointment(@PathVariable UUID id, Principal user) { return payments.prepareAppointment(id, user.getName()); }
    @PostMapping("/appointments/{id}/services") public BankTransferService.View services(@PathVariable UUID id, Principal user) { return payments.prepareMedical(id, "SERVICE", user.getName()); }
    @PostMapping("/appointments/{id}/prescription") public BankTransferService.View prescription(@PathVariable UUID id, Principal user) { return payments.prepareMedical(id, "DRUG", user.getName()); }
    @PostMapping("/bills/{id}") public BankTransferService.View bill(@PathVariable UUID id, Principal user) { return payments.prepareBill(id, user.getName()); }
    @GetMapping("/{id}") public BankTransferService.View get(@PathVariable UUID id, Principal user) { return payments.get(id, user.getName()); }
    @PostMapping("/{id}/submit") public BankTransferService.View submit(@PathVariable UUID id, Principal user) { return payments.submit(id, user.getName()); }
    @PostMapping("/{id}/confirm") @PreAuthorize("hasAuthority('staff')")
    public BankTransferService.Receipt confirm(@PathVariable UUID id, Principal user) { return payments.confirm(id, user.getName()); }
    @GetMapping("/mine") public Page<BankTransferService.View> mine(Principal user, @RequestParam(required=false) String status, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) { return payments.mine(user.getName(), status, page, size); }
    @GetMapping("/queue") @PreAuthorize("hasAuthority('staff')")
    public Page<BankTransferService.Receipt> queue(Principal user, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) { return payments.queue(user.getName(), page, size); }
}
