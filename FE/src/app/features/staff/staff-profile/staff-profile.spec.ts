import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../../core/services/auth';

import { StaffProfile } from './staff-profile';

describe('StaffProfile', () => {
  let component: StaffProfile;
  let fixture: ComponentFixture<StaffProfile>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StaffProfile]
    })
    .compileComponents();

    fixture = TestBed.createComponent(StaffProfile);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('saves profile edits and restores the selected staff landing page', async () => {
    const http = TestBed.inject(HttpTestingController);
    const userKey = 'healthcare_user_id';
    const previousUser = localStorage.getItem(userKey);
    const staffId = 'staff-profile-test';
    const user = { id: staffId, fullName: 'Original Name', email: 'staff@example.test', phoneNumber: '0123456789' };
    try {
      http.expectOne(request => request.url.endsWith('/users/getId')).flush(staffId);
      http.expectOne(request => request.url.endsWith(`/users/${staffId}`)).flush(user);
      fixture.detectChanges();

      const el = fixture.nativeElement as HTMLElement;
      el.querySelectorAll<HTMLButtonElement>('.nav-link')[1].click();
      fixture.detectChanges();
      await fixture.whenStable();
      const name = el.querySelector<HTMLInputElement>('#staff-name')!;
      name.value = 'Updated Name';
      name.dispatchEvent(new Event('input'));
      fixture.detectChanges();
      name.form!.querySelector('button')!.click();
      const save = http.expectOne(request => request.url.endsWith('/users/me'));
      expect(save.request.method).toBe('PUT');
      expect(save.request.body).toEqual({ fullName: 'Updated Name', phoneNumber: '0123456789' });
      save.flush({ ...user, fullName: 'Updated Name' });
      fixture.detectChanges();
      expect(el.textContent).toContain('Updated Name');

      el.querySelectorAll<HTMLButtonElement>('.nav-link')[2].click();
      fixture.detectChanges();
      await fixture.whenStable();
      const select = el.querySelector<HTMLSelectElement>('#staff-start-page')!;
      select.value = 'dashboard';
      select.dispatchEvent(new Event('change'));
      select.form!.querySelector('button')!.click();
      expect(TestBed.inject(AuthService).getStaffStartPage()).toBe('dashboard');
      http.verify();
    } finally {
      localStorage.removeItem(`staff-start-page:${staffId}`);
      if (previousUser === null) localStorage.removeItem(userKey);
      else localStorage.setItem(userKey, previousUser);
    }
  });
});
