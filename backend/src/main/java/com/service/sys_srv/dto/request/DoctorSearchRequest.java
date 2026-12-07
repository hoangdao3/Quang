package com.service.sys_srv.dto.request;

import lombok.Data;
import java.util.UUID;

@Data
public class DoctorSearchRequest {
    private String fullName;
    private String email;
    private String phoneNumber;
    private String specialty;
    private UUID branchId;
    private Boolean active;


    private int page = 0;
    private int size = 10;
}