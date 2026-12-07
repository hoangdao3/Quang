import fs from 'node:fs';
import assert from 'node:assert/strict';

const base = process.env.API_URL || 'http://localhost:8088';
const previous = JSON.parse(fs.readFileSync('.local/smoke-result.json', 'utf8'));
async function api(method, path, data, token) {
  const response = await fetch(base + path, {
    method, headers: {...(token ? {Authorization: `Bearer ${token}`} : {}), ...(data ? {'Content-Type': 'application/json'} : {})},
    ...(data ? {body: JSON.stringify(data)} : {}), signal: AbortSignal.timeout(20000),
  });
  const raw = await response.text();
  assert.equal(response.status, 200, `${method} ${path}: ${response.status} ${raw.slice(0,300)}`);
  try { return JSON.parse(raw); } catch { return raw; }
}
for (let attempt = 0; attempt < 45; attempt++) {
  try { if ((await fetch(base + '/actuator/health')).ok) break; } catch {}
  await new Promise(resolve => setTimeout(resolve, 1000));
}
const patient = await api('POST', '/auth/login', {email: previous.accounts.patient, password: 'Clinic@12345'});
const doctor = await api('POST', '/auth/login', {email: previous.accounts.doctor, password: 'Clinic@12345'});
const doctorId = JSON.parse(Buffer.from(doctor.accessToken.split('.')[1], 'base64url')).userId;
const date = new Date(Date.now() + 14 * 86400000).toISOString().slice(0,10);
const slots = await api('GET', `/slots/available?doctorId=${doctorId}&date=${date}`);
assert.ok(slots.length, 'A free appointment slot is required');
const appointment = await api('POST', '/appointments', {doctorId, branchId: previous.branchId, appointmentTime: `${date}T${slots[0]}+07:00`, notes: 'VNPay sandbox configuration check'}, patient.accessToken);
const paymentUrl = await api('POST', `/api/v1/payment/create-payment/${appointment.id}`, {}, patient.accessToken);
const parsed = new URL(paymentUrl);
assert.equal(parsed.hostname, 'sandbox.vnpayment.vn');
assert.equal(parsed.searchParams.get('vnp_TmnCode')?.length, 8);
assert.match(parsed.searchParams.get('vnp_SecureHash'), /^[a-f0-9]{128}$/);
assert.equal(parsed.searchParams.get('vnp_ReturnUrl'), 'http://localhost:4200/payment-return');
assert.equal(parsed.searchParams.get('vnp_Amount'), String(appointment.priceAtBooking * 100));
const tampered = new URLSearchParams(parsed.searchParams);
tampered.set('vnp_SecureHash', '0'.repeat(128));
tampered.set('vnp_ResponseCode', '00');
tampered.set('vnp_TransactionStatus', '00');
const rejected = await api('GET', '/api/v1/payment/vnpay-return?' + tampered);
assert.equal(rejected.status, 'FAILED', 'Unsigned callback must never confirm an appointment');
const stillPending = await api('GET', `/appointments/${appointment.id}`, undefined, patient.accessToken);
assert.equal(stillPending.status, 'PENDING');
fs.writeFileSync('.local/vnpay-checkout-url.txt', paymentUrl);
console.log('PASS recovered merchant/signing configuration, signed checkout URL, frontend return URL, amount and invalid callback rejection');

const response = await fetch(paymentUrl, {redirect: 'follow', signal: AbortSignal.timeout(30000)});
const html = await response.text();
fs.writeFileSync('.local/vnpay-checkout.html', html);
const result = {
  at: new Date().toISOString(), status: response.status,
  finalPath: new URL(response.url).pathname,
  title: html.match(/<title[^>]*>([\s\S]*?)<\/title>/i)?.[1]?.trim(),
  providerAccepted: response.status === 200 && !/\/error/i.test(new URL(response.url).pathname),
  providerMessage: /not approved/i.test(html) ? 'The terminal (website) not approved' : undefined,
  contentBytes: Buffer.byteLength(html), appointmentId: appointment.id,
  signedUrlCreated: true, invalidCallbackRejected: true,
};
fs.writeFileSync('.local/vnpay-result.json', JSON.stringify(result, null, 2));
console.log(JSON.stringify(result));
assert.equal(response.status, 200);
assert.ok(result.providerAccepted, result.providerMessage || 'VNPay rejected the checkout request; inspect the saved sandbox response');
