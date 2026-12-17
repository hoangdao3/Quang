import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ToastrService } from 'ngx-toastr';
import { AuthService } from '../../../core/services/auth';

@Component({
  selector: 'app-change-password',
  imports: [ReactiveFormsModule],
  template: `
    <form [formGroup]="form" (ngSubmit)="save()" class="row g-3" autocomplete="off">
      <div class="col-12">
        <label for="current-password" class="form-label">Mật khẩu hiện tại</label>
        <input id="current-password" class="form-control" type="password" formControlName="current"
          autocomplete="current-password" required>
      </div>
      <div class="col-md-6">
        <label for="new-password" class="form-label">Mật khẩu mới</label>
        <input id="new-password" class="form-control" type="password" formControlName="next"
          autocomplete="new-password" aria-describedby="password-hint" required minlength="8">
        <div id="password-hint" class="form-text">Dùng ít nhất 8 ký tự.</div>
      </div>
      <div class="col-md-6">
        <label for="confirm-password" class="form-label">Nhập lại mật khẩu mới</label>
        <input id="confirm-password" class="form-control" type="password" formControlName="confirmation"
          autocomplete="new-password" required>
        @if (form.controls.confirmation.touched && !matches) {
          <div class="text-danger small">Mật khẩu nhập lại phải trùng với mật khẩu mới.</div>
        }
      </div>
      @if (error) { <div class="col-12 text-danger" role="alert">{{ error }}</div> }
      <div class="col-12">
        <button class="btn btn-primary" [disabled]="form.invalid || !matches || saving">
          {{ saving ? 'Đang cập nhật…' : 'Đổi mật khẩu' }}
        </button>
      </div>
    </form>
  `,
})
export class ChangePassword {
  private readonly auth = inject(AuthService);
  private readonly toastr = inject(ToastrService);
  readonly form = inject(FormBuilder).nonNullable.group({
    current: ['', Validators.required],
    next: ['', [Validators.required, Validators.minLength(8)]],
    confirmation: ['', Validators.required],
  });
  saving = false;
  error = '';

  get matches(): boolean {
    return this.form.controls.next.value === this.form.controls.confirmation.value;
  }

  save(): void {
    if (this.form.invalid || !this.matches || this.saving) return;
    this.saving = true;
    this.error = '';
    const { current, next } = this.form.getRawValue();
    this.auth.changePassword(current, next).subscribe({
      next: () => {
        this.saving = false;
        this.form.reset();
        this.toastr.success('Đổi mật khẩu thành công.');
      },
      error: err => {
        this.saving = false;
        this.error = err.error?.message || 'Không thể đổi mật khẩu. Vui lòng thử lại.';
      },
    });
  }
}
