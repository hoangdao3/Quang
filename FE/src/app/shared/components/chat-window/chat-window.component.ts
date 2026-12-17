import {
  Component, OnInit, OnDestroy, Output, EventEmitter, Input,
  ViewChild, ElementRef, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatService, ChatRoom, ChatMessage, ChatContact } from '../../../core/services/chat.service';
import { AuthService } from '../../../core/services/auth';
import { Subscription, interval, Subject, of, debounceTime, switchMap, catchError, map } from 'rxjs';
import { Pagination } from '../pagination/pagination';
import { PageResult, boundPage } from '../../../core/models/page-result';

@Component({
  selector: 'app-chat-window',
  standalone: true,
  imports: [CommonModule, FormsModule, Pagination],
  templateUrl: './chat-window.component.html',
  styleUrl: './chat-window.component.scss'
})
export class ChatWindowComponent implements OnInit, OnDestroy {

  @Input() userRole = 'PATIENT';
  searchTerm = '';
  contacts: ChatContact[] = [];
  searching = false;
  searchError = '';
  contactPage = 0; contactSize = 10; contactTotal = 0;
  roomPage = 0; roomSize = 10;
  private searches = new Subject<{q: string; page: number; size: number}>();
  get visibleRooms() { return this.rooms.slice(this.roomPage * this.roomSize, (this.roomPage + 1) * this.roomSize); }
  @Input() targetUserId: string | null = null;
  @Output() closeChat = new EventEmitter<void>();

  @ViewChild('bottomAnchor') private bottomAnchor!: ElementRef;
  @ViewChild('chatInput') private chatInput!: ElementRef<HTMLTextAreaElement>;

  currentView: 'rooms' | 'chat' = 'rooms';
  rooms: ChatRoom[] = [];
  selectedRoom: ChatRoom | null = null;
  messages: ChatMessage[] = [];
  newMessage = '';
  currentUserId: string | null = null;
  isLoading = false;
  isSending = false;
  isTyping = false;
  
  @Output() targetOpened = new EventEmitter<void>();
  private subs = new Subscription();
  private opening?: Subscription;
  private loading?: Subscription;
  private sending?: Subscription;
  private lastRead = 0;
  error = '';
  hasOlder = false;
  @ViewChild('messagesContainer') container?: ElementRef<HTMLElement>;

  constructor(public chat: ChatService, private auth: AuthService, private cdr: ChangeDetectorRef) {}

  ngOnChanges(): void {
    if (this.targetUserId && this.currentUserId) this.createRoomWithUser(this.targetUserId);
  }

  ngOnInit(): void {
    this.subs.add(this.searches.pipe(
      debounceTime(250),
      switchMap(({q, page, size}) => {
        const empty: PageResult<ChatContact> = {content: [], number: page, size, totalElements: 0, totalPages: 0};
        this.searchError = '';
        this.searching = q.length >= 2;
        const request = q.length < 2 ? of(empty) : this.chat.searchUsers(q, page, size).pipe(catchError(() => {
          if (q === this.searchTerm.trim() && page === this.contactPage) this.searchError = 'Không tìm được người dùng. Hãy thử lại.';
          return of(empty);
        }));
        return request.pipe(map(result => ({ q, page, result })));
      })
    ).subscribe(({ q, page, result }) => {
      if (q !== this.searchTerm.trim() || page !== this.contactPage) return;
      this.contacts = result.content; this.contactTotal = result.totalElements; this.searching = false;
      if (!this.contacts.length && this.contactPage > 0) { this.contactPage = boundPage(this.contactPage, this.contactTotal, this.contactSize); this.findContacts(); }
    }));
    this.subs.add(this.auth.getUserIdFromToken().subscribe({
      next: id => {
        this.currentUserId = id;
        if (this.targetUserId) this.createRoomWithUser(this.targetUserId);
        else this.chat.refreshRooms();
      },
      error: () => this.error = 'Không xác định được tài khoản. Vui lòng đăng nhập lại.'
    }));
    this.subs.add(this.chat.rooms.subscribe(rooms => { this.rooms = rooms; this.roomPage = boundPage(this.roomPage, rooms.length, this.roomSize); }));
    this.subs.add(this.chat.incoming.subscribe(msg => {
      if (msg.roomId === this.selectedRoom?.id) this.merge([msg]);
    }));
    this.subs.add(this.chat.connected.subscribe(online => {
      if (online && this.selectedRoom) this.loadHistory();
    }));
    this.subs.add(interval(5000).subscribe(() => {
      if (!this.chat.connected.value && this.selectedRoom && !this.isLoading) this.loadHistory();
    }));
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
    this.opening?.unsubscribe();
    this.loading?.unsubscribe();
    this.sending?.unsubscribe();
  }

  searchUsers(): void {
    this.contactPage = 0;
    this.findContacts();
  }

  findContacts(): void {
    this.contacts = [];
    this.searchError = '';
    this.searching = this.searchTerm.trim().length >= 2;
    if (!this.searching) this.contactTotal = 0;
    this.searches.next({q: this.searchTerm.trim(), page: this.contactPage, size: this.contactSize});
  }

  roleLabel(role: string): string {
    return ({ doctor: 'Bác sĩ', patient: 'Bệnh nhân', staff: 'Nhân viên', admin: 'Admin' } as Record<string, string>)[role.toLowerCase()] || role;
  }

  createRoomWithUser(id: string): void {
    this.backToRooms();
    this.isLoading = true;
    this.opening = this.chat.createRoom(id).subscribe({
      next: room => {
        this.searchTerm = '';
        this.contacts = [];
        this.contactPage = 0;
        this.contactTotal = 0;
        this.roomPage = 0;
        this.findContacts();
        this.targetOpened.emit();
        this.openRoom(room);
        this.chat.refreshRooms();
      },
      error: () => {
        this.isLoading = false;
        this.error = 'Không mở được cuộc trò chuyện. Vui lòng thử lại.';
        this.targetOpened.emit();
      }
    });
  }

  backToRooms(): void {
    this.opening?.unsubscribe();
    this.loading?.unsubscribe();
    this.sending?.unsubscribe();
    this.selectedRoom = null;
    this.messages = [];
    this.lastRead = 0;
    this.newMessage = this.error = '';
    this.hasOlder = this.isLoading = this.isSending = false;
    this.currentView = 'rooms';
  }

  openRoom(room: ChatRoom): void {
    if (!this.currentUserId) return;
    this.backToRooms();
    this.selectedRoom = room;
    this.currentView = 'chat';
    this.loadHistory();
  }

  loadHistory(older = false): void {
    if (!this.selectedRoom) return;
    this.loading?.unsubscribe();
    this.isLoading = true;
    const before = older ? this.messages[0]?.id : undefined;
    this.loading = this.chat.history(this.selectedRoom.id, before).subscribe({
      next: rows => {
        this.isLoading = false;
        if (before || this.messages.length <= 50) this.hasOlder = rows.length === 50;
        this.merge(rows, older);
      },
      error: () => {
        this.isLoading = false;
        this.error = 'Không tải được tin nhắn. Hãy mở lại cuộc trò chuyện.';
      }
    });
  }

  private merge(rows: ChatMessage[], older = false): void {
    const el = this.container?.nativeElement;
    const height = el?.scrollHeight ?? 0;
    const unique = new Map(this.messages.map(m => [m.id, m]));
    for (const m of rows) unique.set(m.id, m);
    if (!rows.length || unique.size === this.messages.length) return;
    this.messages = [...unique.values()].sort((a,b) => a.id! - b.id!);
    const unread = this.messages.filter(m => !m.read && !this.isMyMessage(m)).at(-1);
    if (unread?.id && unread.id > this.lastRead) {
      this.lastRead = unread.id;
      this.chat.markRead(unread.roomId, unread.id);
    }
    this.cdr.detectChanges();
    if (older && el) el.scrollTop += el.scrollHeight - height;
    else this.bottomAnchor?.nativeElement.scrollIntoView({block:'end'});
  }

  sendMessage(): void {
    const text = this.newMessage.trim();
    if (!this.selectedRoom || !text || this.isSending) return;
    this.isSending = true;
    this.error = '';
    this.sending = this.chat.send(this.selectedRoom.id, text).subscribe({
      next: saved => {
        this.isSending = false;
        this.newMessage = '';
        this.resetInputHeight();
        this.merge([saved]);
        this.chat.refreshRooms();
        this.chatInput?.nativeElement.focus();
      },
      error: () => {
        this.isSending = false;
        this.error = 'Chưa xác nhận được tin nhắn. Kiểm tra kết nối rồi thử lại.';
      }
    });
  }

  isMyMessage(m: ChatMessage): boolean { return m.senderId === this.currentUserId; }

  getRoomName(room: ChatRoom): string {
    return room.participants?.find(p => p.userId !== this.currentUserId)?.userName || 'Chat';
  }

  getOtherParticipantRole(room: ChatRoom): string {
    return room.participants?.find(p => p.userId !== this.currentUserId)?.role || '';
  }

  autoResize(target: any): void {
    const textarea = target as HTMLTextAreaElement;
    textarea.style.height = 'auto';
    textarea.style.height = textarea.scrollHeight + 'px';
  }

  onKeyDown(e: KeyboardEvent): void {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      this.sendMessage();
    }
  }

  private resetInputHeight(): void {
    if (this.chatInput) {
      const textarea = this.chatInput.nativeElement;
      textarea.style.height = 'auto';
    }
  }

  close(): void { this.closeChat.emit(); }
  formatTime(ts?: string): string {
    if (!ts) return '';
    return new Date(ts).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
  }
}
