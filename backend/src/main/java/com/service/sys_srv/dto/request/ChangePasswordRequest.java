package com.service.sys_srv.dto.request;

public record ChangePasswordRequest(String currentPassword, String newPassword) {}
