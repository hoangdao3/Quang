import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';

import { PatientProfile } from './patient-profile';

describe('PatientProfile', () => {
  let component: PatientProfile;
  let fixture: ComponentFixture<PatientProfile>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PatientProfile]
    })
    .compileComponents();

    fixture = TestBed.createComponent(PatientProfile);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('loads medical history from the history tab and submits the password form from the password tab', () => {
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(request => request.url.endsWith('/patient-profiles/me'))
      .flush({ user: { id: 'patient', fullName: 'Test Patient' } });
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    el.querySelectorAll<HTMLButtonElement>('.nav-link')[2].click();
    fixture.detectChanges();
    http.expectOne(request => request.url.endsWith('/medical-records/patient/me'))
      .flush({ content: [], totalPages: 0, totalElements: 0 });
    fixture.detectChanges();
    expect(el.textContent).toContain('Chưa có bệnh án.');

    el.querySelectorAll<HTMLButtonElement>('.nav-link')[3].click();
    fixture.detectChanges();
    const fill = (selector: string, value: string) => {
      const field = el.querySelector<HTMLInputElement>(selector)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
    };
    fill('#current-password', 'old-password');
    fill('#new-password', 'new-password');
    fill('#confirm-password', 'mismatch');
    fixture.detectChanges();
    const button = el.querySelector<HTMLButtonElement>('app-change-password button')!;
    expect(button.disabled).toBeTrue();
    fill('#confirm-password', 'new-password');
    fixture.detectChanges();
    expect(button.disabled).toBeFalse();
    button.click();
    const save = http.expectOne(request => request.url.endsWith('/auth/password'));
    expect(save.request.method).toBe('PUT');
    expect(save.request.body).toEqual({ currentPassword: 'old-password', newPassword: 'new-password' });
    save.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();
    expect(el.querySelector<HTMLInputElement>('#current-password')?.value).toBe('');
    http.verify();
  });
});
