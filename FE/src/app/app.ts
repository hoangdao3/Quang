import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from './core/services/auth';
import { ChatBubbleComponent } from './shared/components/chat-bubble/chat-bubble.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, CommonModule, RouterLink, ChatBubbleComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  constructor(public auth: AuthService, public router: Router) {}
  protected readonly title = signal('healthcare-pharmacy-fe');
}
