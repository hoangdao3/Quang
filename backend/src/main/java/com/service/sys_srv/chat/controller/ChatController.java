package com.service.sys_srv.chat.controller;

import com.service.sys_srv.chat.dto.ChatMessageDto;
import com.service.sys_srv.chat.service.ChatRoomService;
import com.service.sys_srv.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class ChatController {
  private final SimpMessagingTemplate broker;
  private final ChatService messages;
  private final ChatRoomService rooms;

  @MessageMapping("/chat.send")
  public void sendMessage(ChatMessageDto message, Principal principal) {
    send(message.getRoomId(), principal.getName().substring("user-".length()), message.getContent());
  }

  public ChatMessageDto send(Long roomId, String sender, String content) {
    if (!rooms.isParticipant(roomId, sender)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    if (content == null || content.isBlank() || content.length() > 4000)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    var message = new ChatMessageDto();
    message.setRoomId(roomId);
    message.setSenderId(sender);
    message.setContent(content.strip());
    var saved = messages.saveMessage(message);
    for (var participant : rooms.listParticipants(roomId)) {
      broker.convertAndSendToUser("user-" + participant.getUserId(), "/queue/chat", saved);
    }
    return saved;
  }
}
