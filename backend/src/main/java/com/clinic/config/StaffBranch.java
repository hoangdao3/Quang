package com.clinic.config;

import com.service.sys_srv.entity.Enum.UserRole;
import com.service.sys_srv.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class StaffBranch {
    private final UserRepository users;

    public UUID resolve(UUID requested) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("staff"))) {
            return requested;
        }
        return users.findByEmail(auth.getName())
                .filter(user -> user.getRole().name().equalsIgnoreCase(UserRole.staff.name()))
                .map(user -> user.getBranchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Tài khoản nhân viên chưa được gán chi nhánh."));
    }
}
