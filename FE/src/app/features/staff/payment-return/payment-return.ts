import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
@Component({ selector: 'app-payment-return', standalone: true, template: '<p>Đang mở thanh toán…</p>' })
export class PaymentReturn { constructor() { inject(Router).navigate(['/payments']); } }
