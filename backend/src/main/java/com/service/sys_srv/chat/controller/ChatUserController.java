package com.service.sys_srv.chat.controller;

import com.service.sys_srv.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/chat/users")
@RequiredArgsConstructor
public class ChatUserController {
    private final UserRepository users;
    public record Contact(UUID id, String fullName, String email, String role, String avatarUrl) {}

    @GetMapping
    public List<Contact> search(Principal principal, @RequestParam(defaultValue="") String q) {
        return page(principal, q, 0, 20).content();
    }

    @GetMapping("/search")
    public com.clinic.api.PageResponse<Contact> page(Principal principal, @RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100), Sort.by("fullName", "id"));
        String term = q.strip().toLowerCase(Locale.ROOT);
        if (term.length() < 2) return com.clinic.api.PageResponse.of(org.springframework.data.domain.Page.empty(pageable));
        if (term.length() > 100) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Từ khóa quá dài.");
        String pattern = "%" + term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return com.clinic.api.PageResponse.of(users.findAll((root, query, cb) -> cb.and(cb.isTrue(root.get("isActive")),
                cb.notEqual(root.get("email"), principal.getName()),
                cb.or(cb.like(cb.lower(root.get("fullName")), pattern, '\\'), cb.like(cb.lower(root.get("email")), pattern, '\\'))),
                pageable).map(user -> new Contact(user.getId(), user.getFullName(),
                user.getEmail(), user.getRole().name().toLowerCase(), user.getAvatarUrl())));
    }
}
