import { ComponentFixture, TestBed } from '@angular/core/testing';

import { InventoryCard } from './inventory-card';

describe('InventoryCard', () => {
  let component: InventoryCard;
  let fixture: ComponentFixture<InventoryCard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [InventoryCard]
    })
    .compileComponents();

    fixture = TestBed.createComponent(InventoryCard);
    fixture.componentRef.setInput('item', { branchId: 'branch', productId: 'item', productName: 'Sample', quantity: 0 });
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
