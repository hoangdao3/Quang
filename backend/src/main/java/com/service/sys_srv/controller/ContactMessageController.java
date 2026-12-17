package com.service.sys_srv.controller;

import com.clinic.api.PageResponse;
import com.service.sys_srv.entity.ContactMessage;
import com.service.sys_srv.repository.ContactMessageRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contact-messages")
@RequiredArgsConstructor
public class ContactMessageController {
    private final ContactMessageRepository messages;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@Valid @RequestBody Submission request) {
        messages.save(new ContactMessage(request.name(), request.email(), request.subject(), request.message()));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('admin')")
    public PageResponse<ContactMessage> inbox(@RequestParam(defaultValue = "0") int page) {
        return PageResponse.of(messages.findAll(PageRequest.of(Math.max(0, page), 10,
                Sort.by(Sort.Direction.DESC, "createdAt", "id"))));
    }

    public record Submission(
            @NotBlank @Size(max = 120) String name,
            @Email @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 200) String subject,
            @NotBlank @Size(max = 4000) String message
    ) {}
}
