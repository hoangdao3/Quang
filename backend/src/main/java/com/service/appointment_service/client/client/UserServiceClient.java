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
import com.service.appointment_service.client.dto.*;
import com.service.appointment_service.dto.response.BranchDto;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class UserServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.sys_srv.service.AuthService users;
  @Autowired @Lazy private com.service.sys_srv.service.BranchService branches;

  public UserDto getUserById(UUID id) { return map(users.getUserById(id), UserDto.class); }
  public BranchDto getBranchById(UUID id) { return map(branches.getBranchById(id), BranchDto.class); }
  public PatientProfileDto getPatientProfile(UUID id) { return map(users.getPatientProfileByUserId(id), PatientProfileDto.class); }
  public UserDto getUserByEmail(String email) { return map(users.getUserByEmail(email), UserDto.class); }
  public void addPointsToPatient(UUID id, AddPointsRequest request) { users.addPointsToPatient(id, request.getPointsToAdd()); }
  public List<UUID> searchUsersByNameAndRole(String name, String role) { return users.searchUserIdsByNameAndRole(name, role); }
  public Map<UUID, String> getPatientNames(List<UUID> ids) { return users.getPatientNames(ids); }
  public Page<StaffSearchResponseDto> searchStaffs(StaffSearchRequest request) {
    return users.searchStaffs(map(request, com.service.sys_srv.dto.request.StaffSearchRequest.class)).map(item -> map(item, StaffSearchResponseDto.class));
  }

}
