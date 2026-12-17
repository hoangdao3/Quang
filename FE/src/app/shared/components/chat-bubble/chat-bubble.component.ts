import { Component, OnInit, OnDestroy, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ChatService } from '../../../core/services/chat.service';
import { ChatWindowComponent } from '../chat-window/chat-window.component';
import { Subscription, interval } from 'rxjs';

@Component({
  selector: 'app-chat-bubble',
  standalone: true,
  imports: [CommonModule, ChatWindowComponent],
  templateUrl: './chat-bubble.component.html',
  styleUrl: './chat-bubble.component.scss'
})
export class ChatBubbleComponent implements OnInit, OnDestroy {
  @Input() userRole = 'PATIENT';
  
  isOpen = false;
  unreadCount = 0;
  targetUserId: string | null = null;
  private subscriptions = new Subscription();

  constructor(private chat: ChatService) {}

  ngOnInit(): void {
    const token = localStorage.getItem('healthcare_token');
    if (token) this.chat.connect(token);
    this.subscriptions.add(this.chat.rooms.subscribe(rooms => {
      this.unreadCount = rooms.reduce((n,r) => n + (r.unreadCount ?? 0), 0);
    }));
    this.subscriptions.add(this.chat.openWith.subscribe(id => {
      this.targetUserId = id;
      this.isOpen = true;
    }));
    this.subscriptions.add(interval(5000).subscribe(() => {
      if (!this.chat.connected.value) this.chat.refreshRooms();
    }));
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
    this.chat.disconnect();
  }

  toggleChat(): void {
    this.targetUserId = null;
    this.isOpen = !this.isOpen;
  }
}
