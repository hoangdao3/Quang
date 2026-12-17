import { environment } from '../../../environments/environment';
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, BehaviorSubject, Subject } from 'rxjs';
import { Client } from '@stomp/stompjs';
import { PageResult } from '../models/page-result';

export interface ChatMessage {
  id?: number;
  roomId: number;
  senderId: string;
  senderName?: string;
  content: string;
  createdAt?: string; // Backend uses createdAt, not timestamp
  delivered?: boolean;
  read?: boolean;
}

export interface ChatRoom {
  id: number;
  type: string;
  createdAt?: string;
  participants?: ChatParticipant[];
  lastMessage?: ChatMessage;
  unreadCount?: number;
}

export interface ChatParticipant {
  userId: string;
  role: string;
  joinedAt?: string;
  userName?: string;
}

export interface ChatContact {
  id: string;
  fullName: string;
  email: string;
  role: string;
  avatarUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly url = environment.apiUrl + '/api/chat/rooms';
  private client?: Client;
  private token?: string;
  readonly connected = new BehaviorSubject(false);
  readonly incoming = new Subject<ChatMessage>();
  readonly openWith = new Subject<string>();
  readonly rooms = new BehaviorSubject<ChatRoom[]>([]);
  readonly roomError = new BehaviorSubject(false);
  private refreshId = 0;

  constructor(private http: HttpClient) {}

  connect(token: string): void {
    if (this.client?.active && this.token === token) return;
    this.disconnect();
    this.token = token;
    const client = this.client = new Client({
      brokerURL: environment.apiUrl.replace(/^http/, 'ws') + '/ws-chat?access_token=' + encodeURIComponent(token),
      reconnectDelay: 3000
    });
    client.onConnect = () => {
      if (client !== this.client) return;
      client.subscribe('/user/queue/chat', frame => {
        if (client !== this.client) return;
        const msg: ChatMessage = JSON.parse(frame.body);
        if (!msg.id || !msg.senderId || !msg.content) return;
        this.incoming.next(msg);
        this.refreshRooms();
      });
      this.connected.next(true);
      this.refreshRooms();
    };
    client.onWebSocketClose = () => {
      if (client === this.client) this.connected.next(false);
    };
    client.activate();
    this.refreshRooms();
  }

  disconnect(): void {
    const client = this.client;
    this.client = undefined;
    this.token = undefined;
    void client?.deactivate();
    this.refreshId++;
    this.connected.next(false);
    this.rooms.next([]);
    this.roomError.next(false);
  }

  refreshRooms(): void {
    const id = ++this.refreshId;
    this.http.get<ChatRoom[]>(this.url + '/mine').subscribe({
      next: rooms => {
        if (id !== this.refreshId) return;
        this.roomError.next(false);
        this.rooms.next(rooms.sort((a,b) => (b.lastMessage?.id ?? 0) - (a.lastMessage?.id ?? 0)));
      },
      error: () => { if (id === this.refreshId) this.roomError.next(true); }
    });
  }

  triggerOpenChatWith(userId: string): void { this.openWith.next(userId); }

  searchUsers(q: string, page = 0, size = 10) {
    return this.http.get<PageResult<ChatContact>>(environment.apiUrl + '/api/chat/users/search', { params: { q, page, size } });
  }

  createRoom(userB: string) {
    return this.http.post<ChatRoom>(this.url + '/one2one', {}, { params: { userB } });
  }

  history(room: number, before?: number) {
    return this.http.get<ChatMessage[]>(this.url + '/' + room + '/messages',
      { params: before ? { before } : {} });
  }

  send(room: number, content: string) {
    return this.http.post<ChatMessage>(this.url + '/' + room + '/messages', { content });
  }

  markRead(room: number, through: number) {
    this.http.post<number>(this.url + '/' + room + '/read', {}, { params: { through } })
      .subscribe({ next: () => this.refreshRooms(), error: () => this.refreshRooms() });
  }
}
