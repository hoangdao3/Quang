import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';

import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  let component: Dashboard;
  let fixture: ComponentFixture<Dashboard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Dashboard]
    })
    .compileComponents();

    fixture = TestBed.createComponent(Dashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders the completed and pending record counts from the branch API', () => {
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(request => request.url.endsWith('/medical-records/staff/dashboard'))
      .flush({ total: 4, completed: 3, pending: 1 });
    fixture.detectChanges();
    const cards = (fixture.nativeElement as HTMLElement).querySelectorAll('.stat-content h3');
    expect(Array.from(cards, card => card.textContent?.trim())).toEqual(['4', '3', '1', '75%']);
    http.verify();
  });
});
