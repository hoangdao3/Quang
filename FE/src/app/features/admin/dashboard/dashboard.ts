import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { environment } from '../../../../environments/environment';

interface DashboardData {
  doctors: number;
  staff: number;
  patients: number;
  appointments: number;
  today: number;
  week: number;
  month: number;
  year: number;
  trend: { day: string; revenue: number }[];
}

interface TopProduct {
  productName: string;
  quantity: number;
  revenue: number;
}

@Component({
  selector: 'app-admin-dashboard',
  imports: [CommonModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class AdminDashboard {
  private readonly http = inject(HttpClient);
  readonly userMetrics = [
    { key: 'doctors', label: 'Bác sĩ', icon: 'bi-person-badge' },
    { key: 'staff', label: 'Nhân viên', icon: 'bi-briefcase' },
    { key: 'patients', label: 'Bệnh nhân', icon: 'bi-people' },
    { key: 'appointments', label: 'Lịch hẹn', icon: 'bi-calendar-check' },
  ] as const;
  readonly incomeMetrics = [
    { key: 'today', label: 'Hôm nay' }, { key: 'week', label: 'Tuần này' },
    { key: 'month', label: 'Tháng này' }, { key: 'year', label: 'Năm nay' },
  ] as const;
  data?: DashboardData;
  products: TopProduct[] = [];
  maximumRevenue = 1;
  loading = false;
  error = false;

  ngOnInit(): void { this.load(); }

  load(): void {
    this.error = false;
    this.loading = true;
    forkJoin({
      dashboard: this.http.get<DashboardData>(`${environment.apiUrl}/reports/dashboard`),
      report: this.http.get<{ result: { topProducts: TopProduct[] } }>(`${environment.apiUrl}/reports/revenue`),
    }).subscribe({
      next: ({ dashboard, report }) => {
        this.data = dashboard;
        this.products = report.result.topProducts;
        this.maximumRevenue = Math.max(1, ...dashboard.trend.map(day => day.revenue));
        this.loading = false;
      },
      error: () => {
        this.error = true;
        this.loading = false;
      },
    });
  }
}
