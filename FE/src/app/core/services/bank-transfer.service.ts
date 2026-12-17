import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

export interface BankDetails { stk: string; bank: string; qrImage: string; demo: boolean; }
export interface TransferPayment {
  id: string; orderId: string; transferContent: string; amount: number;
  status: 'PENDING' | 'AWAITING_CONFIRMATION' | 'PAID';
  purpose: string; appointmentId: string | null; billId: string | null;
  patientName: string; email: string; createdAt: string; submittedAt: string | null;
  paidAt: string | null; confirmedBy: string | null; bankDetails: BankDetails;
}
export type Receipt = Pick<TransferPayment, 'id' | 'transferContent' | 'amount' | 'purpose' | 'status' | 'createdAt' | 'submittedAt'>;
export interface PaymentPage { content: Receipt[]; totalPages: number; totalElements: number; }

export const paymentStatusLabel = (status: string): string => ({
  PENDING: 'Chưa thanh toán', AWAITING_CONFIRMATION: 'Đang chờ xác nhận', PAID: 'Đã thanh toán'
} as Record<string, string>)[status] || status;
export const paymentPurposeLabel = (purpose: string): string => ({
  APPOINTMENT: 'Đặt lịch khám', SERVICE: 'Dịch vụ khám', DRUG: 'Đơn thuốc', BILL: 'Đơn hàng'
} as Record<string, string>)[purpose] || purpose;

@Injectable({ providedIn: 'root' })
export class BankTransferService {
  private http = inject(HttpClient);
  private url = environment.apiUrl + '/api/v1/payment';
  appointment(id: string) { return this.http.post<TransferPayment>(`${this.url}/appointments/${id}`, {}); }
  services(id: string) { return this.http.post<TransferPayment>(`${this.url}/appointments/${id}/services`, {}); }
  prescription(id: string) { return this.http.post<TransferPayment>(`${this.url}/appointments/${id}/prescription`, {}); }
  bill(id: string) { return this.http.post<TransferPayment>(`${this.url}/bills/${id}`, {}); }
  get(id: string) { return this.http.get<TransferPayment>(`${this.url}/${id}`); }
  submit(id: string) { return this.http.post<TransferPayment>(`${this.url}/${id}/submit`, {}); }
  confirm(id: string) { return this.http.post<Receipt>(`${this.url}/${id}/confirm`, {}); }
  list(manage: boolean, status = '', page = 0, size = 20) {
    return this.http.get<PaymentPage>(`${this.url}/${manage ? 'queue' : 'mine'}`, { params: { status, page, size } });
  }
}
