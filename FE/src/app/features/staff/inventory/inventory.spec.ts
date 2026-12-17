import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Inventory } from './inventory';
import { InventoryService } from '../../../core/services/inventory.service';
import { ToastrService } from 'ngx-toastr';
import { of } from 'rxjs';

describe('Inventory', () => {
  let component: Inventory;
  let fixture: ComponentFixture<Inventory>;
  const item = {branchId: 'branch', productId: 'product', productName: 'Test', quantity: 0};
  const updateStock = jasmine.createSpy().and.returnValue(of({code: 0, result: {...item, quantity: 5}}));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Inventory],
      providers: [
        {provide: InventoryService, useValue: {
          getInventoryByBranch: () => of({result: {content: [item], number: 0, totalPages: 1, totalElements: 1}}),
          updateStock
        }},
        {provide: ToastrService, useValue: {success: jasmine.createSpy()}}
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(Inventory);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('shows details and allows the first receipt without negative stock', () => {
    const root = fixture.nativeElement;
    root.querySelector('[title="Chi tiết"]').click();
    fixture.detectChanges();
    expect(root.querySelector('.modal').textContent).toContain('Test');
    root.querySelector('.modal .btn-primary').click();
    fixture.detectChanges();
    const input = root.querySelector('.quantity-input-wrapper input');
    const confirm = root.querySelector('.modal-footer button:last-child');
    input.value = '-1';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(confirm.disabled).toBeTrue();
    input.value = '5';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    confirm.click();
    expect(updateStock).toHaveBeenCalledWith({productId: 'product', quantityChange: 5});
    expect(component.inventoryItems[0].quantity).toBe(5);
  });
});
