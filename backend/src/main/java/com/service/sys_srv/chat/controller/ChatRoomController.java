package com.service.sys_srv.chat.controller;

import com.service.sys_srv.chat.dto.ChatMessageDto;
import com.service.sys_srv.chat.entity.ChatRoom;
import com.service.sys_srv.chat.entity.ChatParticipant;
import com.service.sys_srv.chat.repository.ChatMessageRepository;
import com.service.sys_srv.chat.service.ChatRoomService;
import com.service.sys_srv.chat.service.ChatService;
import com.service.sys_srv.repository.UserRepository;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chat/rooms")
@RequiredArgsConstructor
public class ChatRoomController {
  private final ChatRoomService rooms;
  private final ChatService messages;
  private final ChatMessageRepository repository;
  private final UserRepository users;
  private final ChatController chat;

  private String current(Principal principal) {
    return users.findByEmail(principal.getName()).orElseThrow().getId().toString();
  }

  private String member(Principal principal, Long roomId) {
    String id = current(principal);
    if (!rooms.isParticipant(roomId, id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    return id;
  }

  public record Participant(String userId, String userName, String role) {}
  public record Room(Long id, String type, List<Participant> participants,
                     long unreadCount, ChatMessageDto lastMessage) {}

  private Room describe(ChatRoom room, String id) {
    var people = room.getParticipants().stream()
        .map(p -> new Participant(p.getUserId(), p.getUserName(), p.getRole())).toList();
    return new Room(room.getId(), room.getType(), people,
        repository.countByRoomIdAndSenderIdNotAndReadFalse(room.getId(), id),
        messages.getRecentMessages(room.getId(), 1).stream().findFirst().orElse(null));
  }

  @PostMapping("/one2one")
  public synchronized Room createOneToOne(Principal principal, @RequestParam UUID userB) {
    var sender = users.findByEmail(principal.getName()).orElseThrow();
    var recipient = users.findById(userB).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    if (sender.getId().equals(recipient.getId()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể tự nhắn tin cho chính mình.");
    if (!sender.isActive() || !recipient.isActive())
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    String id = sender.getId().toString();
    return describe(rooms.createOneToOne(id, userB.toString()), id);
  }

  @GetMapping("/{roomId}/participants")
  public List<ChatParticipant> participants(Principal principal, @PathVariable Long roomId) {
    member(principal, roomId);
    return rooms.listParticipants(roomId);
  }

  @GetMapping({"/mine", "/by-user/{userId}"})
  public List<Room> list(Principal principal, @PathVariable(required = false) String userId) {
    String id = current(principal);
    if (userId != null && !id.equals(userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    return rooms.findRoomsByUserId(id).stream().map(room -> describe(room, id)).toList();
  }

  @GetMapping("/{roomId}/messages")
  public List<ChatMessageDto> history(Principal principal, @PathVariable Long roomId,
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size,
      @RequestParam(required = false) Long before) {
    member(principal, roomId);
    return messages.getMessagesByRoom(roomId, Math.max(0, page), Math.clamp(size, 1, 100),
        before == null ? Long.MAX_VALUE : before);
  }

  public record Text(String content) {}

  @PostMapping("/{roomId}/messages")
  public ChatMessageDto send(Principal principal, @PathVariable Long roomId, @RequestBody Text text) {
    return chat.send(roomId, current(principal), text.content());
  }

  @PostMapping("/{roomId}/read")
  public int read(Principal principal, @PathVariable Long roomId, @RequestParam Long through) {
    return repository.markReadThrough(roomId, member(principal, roomId), through);
  }
}
