import { TestBed } from '@angular/core/testing';
import { NavigationEnd, Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { filter, firstValueFrom, of } from 'rxjs';
import { ToastrService } from 'ngx-toastr';
import { routes } from '../../app.routes';
import { AuthService } from '../../core/services/auth';
import { BillService } from '../../core/services/billService';
import { ChatService } from '../../core/services/chat.service';

describe('Patient order navigation', () => {
  it('opens the signed-in patient’s orders from the account menu', async () => {
    const auth = { isAuthenticated: () => true, getCurrentUser: () => of(null), logout: jasmine.createSpy('logout') };
    const myOrders = jasmine.createSpy('myOrders').and.returnValue(of({
      content: [], totalElements: 0, totalPages: 0, number: 0, size: 10
    }));
    TestBed.configureTestingModule({ providers: [
      provideRouter(routes), { provide: AuthService, useValue: auth },
      { provide: ChatService, useValue: {} }, { provide: ToastrService, useValue: {} },
      { provide: BillService, useValue: { myOrders } }
    ] });
    const harness = await RouterTestingHarness.create('/cart');
    const router = TestBed.inject(Router);
    const link = Array.from(harness.routeNativeElement!.querySelectorAll('a'))
      .find(a => a.textContent?.includes('Đơn hàng của tôi'))!;
    expect(link.getAttribute('href')).toBe('/my-orders');
    const navigation = firstValueFrom(router.events.pipe(filter(e => e instanceof NavigationEnd)));
    link.click();
    await navigation;
    harness.detectChanges();
    expect(router.url).toBe('/my-orders');
    expect(harness.routeNativeElement!.textContent).toContain('Bạn chưa có đơn hàng.');
    expect(myOrders).toHaveBeenCalledWith(0, 10);
    expect(auth.logout).not.toHaveBeenCalled();
  });
});
