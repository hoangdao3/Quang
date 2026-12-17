import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';

import { ProductManagement } from './product-management';

describe('ProductManagement', () => {
  let component: ProductManagement;
  let fixture: ComponentFixture<ProductManagement>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProductManagement]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ProductManagement);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('withdraws the selected product and renders the updated status', () => {
    const http = TestBed.inject(HttpTestingController);
    const row = { id: 'product', productName: 'Test product', active: true };
    const search = () => http.expectOne(request => request.url.endsWith('/products/search'));
    search().flush({ content: [row], totalPages: 1, totalElements: 1 });
    fixture.detectChanges();
    spyOn(window, 'confirm').and.returnValue(true);
    const el = fixture.nativeElement as HTMLElement;
    el.querySelector<HTMLButtonElement>('[title="Ngừng bán"]')!.click();
    const deletion = http.expectOne(request => request.url.endsWith('/products/product'));
    expect(deletion.request.method).toBe('DELETE');
    deletion.flush(null, { status: 204, statusText: 'No Content' });
    search().flush({ content: [{ ...row, active: false }], totalPages: 1, totalElements: 1 });
    fixture.detectChanges();
    expect(el.querySelector('.product-name')?.textContent).toContain('Ngừng bán');
    expect(el.querySelector('[title="Ngừng bán"]')).toBeNull();
    http.verify();
  });
});
