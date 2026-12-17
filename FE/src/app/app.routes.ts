import { Routes } from '@angular/router';
import { PatientLayout } from './layouts/patient-layout/patient-layout';
import { AdminLayout } from './layouts/admin-layout/admin-layout';
import { DoctorLayout } from './layouts/doctor-layout/doctor-layout';
import { authGuard } from './core/guards/auth-guard';
import { adminGuard } from './core/guards/admin-guard';
import { doctorGuard } from './core/guards/doctor.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', loadComponent: () => import('./features/auth/login-page').then(m => m.LoginPage) },
  { path: 'auth/login', redirectTo: 'login' },
  { path: 'payment-return', redirectTo: 'payments' },
  { path: 'staff/payment-return', redirectTo: 'payments' },
  { path: 'payments/:id', canActivate: [authGuard], loadComponent: () => import('./features/payments/payment-detail').then(m => m.PaymentDetail) },
  { path: 'payments', canActivate: [authGuard], loadComponent: () => import('./features/payments/payments').then(m => m.Payments) },
  { path: 'admin', component: AdminLayout, canActivate: [adminGuard], loadChildren: () => import('./features/admin/admin.routes').then(m => m.ADMIN_ROUTES) },
  { path: 'doctor', component: DoctorLayout, canActivate: [doctorGuard], loadChildren: () => import('./features/doctor/doctor.routes').then(m => m.DOCTOR_ROUTES) },
  { path: 'staff', loadChildren: () => import('./features/staff/staff.routes').then(m => m.staffRoutes) },
  { path: '', component: PatientLayout, canActivate: [authGuard], loadChildren: () => import('./features/patient/patient.routes').then(m => m.PATIENT_ROUTES) },
  { path: '**', redirectTo: 'login' }
];
