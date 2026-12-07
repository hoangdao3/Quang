package com.service.sys_srv.chat.service;

import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {
  private final ConcurrentHashMap<String, Set<String>> sessions = new ConcurrentHashMap<>();

  // mark online: we keep a count of active sessions per user to support multi-device
  public void markDoctorOnline(String userId, String sessionId) {
    sessions.compute(userId, (id, active) -> {
      if (active == null) active = ConcurrentHashMap.newKeySet();
      active.add(sessionId);
      return active;
    });
  }

  public void markDoctorOffline(String userId, String sessionId) {
    sessions.computeIfPresent(userId, (id, active) -> {
      active.remove(sessionId);
      return active.isEmpty() ? null : active;
    });
  }

  public boolean isDoctorOnline(String userId) {
    return sessions.containsKey(userId);
  }

  // return set of online doctor ids
  public Set<String> listOnlineDoctors() {
    return Set.copyOf(sessions.keySet());
  }
}
