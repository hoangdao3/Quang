package com.service.sys_srv.chat.repository;

import com.service.sys_srv.chat.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
  List<ChatMessage> findByRoomIdOrderByCreatedAtDesc(Long roomId, Pageable pageable);
  List<ChatMessage> findByRoomIdAndIdLessThanOrderByIdDesc(Long roomId, Long before, Pageable pageable);
  long countByRoomIdAndSenderIdNotAndReadFalse(Long roomId, String senderId);

  @org.springframework.data.jpa.repository.Modifying
  @org.springframework.transaction.annotation.Transactional
  @org.springframework.data.jpa.repository.Query("""
      update ChatMessage m set m.read = true, m.delivered = true
      where m.roomId = :room and m.senderId <> :userId and m.id <= :through and m.read = false
      """)
  int markReadThrough(Long room, String userId, Long through);
}