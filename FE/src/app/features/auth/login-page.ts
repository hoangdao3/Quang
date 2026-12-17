import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LoginForm } from '../../shared/components/login-form/login-form';
import { RegisterForm } from '../../shared/components/register-form/register-form';

@Component({
  selector: 'app-login-page', standalone: true, imports: [CommonModule, LoginForm, RegisterForm],
  template: `
    <main class="login-page">
      <section class="login-card" aria-labelledby="login-title">
        <div class="brand"><i class="bi bi-heart-pulse-fill"></i> Phòng khám</div>
        <h1 id="login-title">{{ register ? 'Tạo tài khoản' : 'Đăng nhập' }}</h1>
        <p class="intro">{{ register ? 'Đăng ký để đặt lịch và trao đổi với phòng khám.' : 'Chào mừng bạn trở lại. Đăng nhập để tiếp tục.' }}</p>
        <app-login-form *ngIf="!register" (showRegister)="register = true"></app-login-form>
        <app-register-form *ngIf="register" (showLogin)="register = false" (registerSuccess)="register = false"></app-register-form>
      </section>
    </main>`,
  styles: [`:host { display:block; } .login-page { min-height:100dvh; display:grid; place-items:center; padding:32px 16px; background:linear-gradient(135deg,#edf5ff,#eaf8f3); } .login-card { width:min(100%,460px); padding:36px; border-radius:24px; background:white; box-shadow:0 20px 70px #163d6614; } .brand { color:#1566c1; font-weight:700; margin-bottom:28px; display:flex; align-items:center; gap:10px; } .brand i { font-size:28px; } h1 { font-size:28px; font-weight:700; } .intro { color:#607086; margin-bottom:28px; } @media(max-width:480px) { .login-card { padding:24px; } }`]
})
export class LoginPage { register = false; }
