package com.service.medical_record_service.client.client;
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
import com.service.medical_record_service.client.dto.UserDto;
/** In-process access to another module; no HTTP or service discovery. */
@Component
@Transactional
public class UserServiceClient extends LocalModuleAdapter {
  @Autowired @Lazy private com.service.sys_srv.service.AuthService users;

  public UserDto getUserByEmail(String email) { return map(users.getUserByEmail(email), UserDto.class); }
  public List<UUID> searchUserIdsByNameAndRole(String name, String role) { return users.searchUserIdsByNameAndRole(name, role); }
  public Map<UUID, String> getPatientNames(List<UUID> ids) { return users.getPatientNames(ids); }

}
