import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ForecastDashboard } from './forecast-dashboard';
import { InventoryService } from '../../../core/services/inventory.service';
import { ForecastService } from '../../../core/services/forecastService';
import { ToastrService } from 'ngx-toastr';
import { of } from 'rxjs';

describe('ForecastDashboard', () => {
  let component: ForecastDashboard;
  let fixture: ComponentFixture<ForecastDashboard>;
  const forecast = jasmine.createSpy().and.returnValue(of({
    p0: {success: true, forecast: Array(7).fill({yhat: 2})},
    p1: {success: false, data_points: 0}
  }));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ForecastDashboard],
      providers: [
        {provide: InventoryService, useValue: {
          getInventoryByBranch: ({page}: {page: number}) => of({result: {
            number: page, totalPages: 2, content: [
              {branchId: 'branch', productId: 'p' + page, productName: 'Test', quantity: 4}
            ]}})
        }},
        {provide: ForecastService, useValue: {forecastMedicineBatch: forecast}},
        {provide: ToastrService, useValue: {info: jasmine.createSpy()}}
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ForecastDashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('uses the inventory branch across pages and distinguishes missing sales history', () => {
    const root = fixture.nativeElement;
    root.querySelector('.page-header .btn-outline-primary').click();
    fixture.detectChanges();
    root.querySelector('.page-header .btn-primary').click();
    fixture.detectChanges();
    expect(forecast).toHaveBeenCalledWith('branch', ['p0', 'p1'], 730);
    expect(component.forecastResults[0].suggestedOrder).toBe(24);
    expect(root.textContent).toContain('Chưa có lịch sử bán');
  });
});
