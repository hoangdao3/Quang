import assert from 'node:assert/strict';
import fs from 'node:fs';

const base = process.env.API_URL || 'http://localhost:8089';
const runId = Date.now().toString();
const password = 'Clinic@12345';
let checks = 0;
async function request(method, route, data, token, expected = 200) {
  const response = await fetch(base + route, {
    method,
    headers: { ...(data === undefined ? {} : {'Content-Type': 'application/json'}), ...(token ? {Authorization: `Bearer ${token}`} : {}) },
    ...(data === undefined ? {} : {body: JSON.stringify(data)}),
    signal: AbortSignal.timeout(20000),
  });
  const raw = await response.text();
  assert.ok((Array.isArray(expected) ? expected : [expected]).includes(response.status), `${method} ${route}: ${response.status} ${raw.slice(0, 800)}`);
  checks++;
  try { return JSON.parse(raw); } catch { return raw; }
}
async function login(email, pass = password) {
  const result = await request('POST', '/auth/login', {email, password: pass});
  assert.ok(result.accessToken, 'Login must issue a JWT');
  const claims = JSON.parse(Buffer.from(result.accessToken.split('.')[1], 'base64url'));
  return {token: result.accessToken, id: claims.userId, email};
}
async function register(role, admin, branchId, label = role) {
  const email = `e2e.${label}.${runId}@clinic.test`;
  await request('POST', `/auth/register/${role === 'patient' ? 'patient' : 'staff'}`,
    {email, password, fullName: `E2E ${role} ${runId}`, role, branchId}, admin?.token);
  return login(email);
}

for (let attempt = 0; attempt < 45; attempt++) {
  try { if ((await fetch(base + '/actuator/health')).ok) break; } catch {}
  await new Promise(resolve => setTimeout(resolve, 1000));
}
await request('GET', '/actuator/health');
await request('GET', '/branches/simple');
await request('GET', '/services/simple');
await request('GET', '/users', undefined, undefined, 401);
await request('GET', '/patient-profiles/me', undefined, 'invalid.jwt', 401);
await request('POST', '/auth/register/staff', {}, undefined, 401);
await request('POST', '/auth/login', {email: 'missing@clinic.test', password: 'wrong'}, undefined, 401);
console.log('PASS health, public catalog and authentication rejection');

const admin = await login(process.env.ADMIN_EMAIL || 'admin@gmail.com', process.env.ADMIN_PASSWORD || 'sa123456');
const frontend = await fetch(process.env.FRONTEND_URL || 'http://localhost:4200');
assert.equal(frontend.status, 200);
assert.ok((await frontend.text()).includes('<app-root'));
checks++;
const branch = await request('POST', '/branches', {branchName: `E2E Branch ${runId}`, address: 'Local integration test'}, admin.token);
const doctor = await register('doctor', admin, branch.id);
const staff = await register('staff', admin, branch.id);
const otherBranch = (await request('GET', '/branches/simple')).find(b => b.id !== branch.id);
const otherStaff = await register('staff', admin, otherBranch.id, 'staff.other');
const patient = await register('patient', null, branch.id);
await request('GET', '/users/getId', undefined, staff.token);
await request('GET', `/users/${staff.id}`, undefined, staff.token);
const name = `E2E Staff Updated ${runId}`;
const phoneNumber = `0${runId.slice(-9)}`;
const editedStaff = await request('PUT', '/users/me', {fullName: name, phoneNumber, role: 'admin', branchId: otherBranch.id}, staff.token);
assert.equal(editedStaff.fullName, name);
assert.equal(editedStaff.phoneNumber, phoneNumber);
assert.equal(editedStaff.branchId, branch.id);
assert.match(editedStaff.role, /^staff$/i);
await request('PUT', '/users/me', {fullName: ' ', phoneNumber}, staff.token, 400);
await request('PUT', '/users/me', {fullName: name, phoneNumber}, patient.token, 403);
for (const actor of [staff, patient]) {
  const newPassword = 'Updated@12345';
  await request('PUT', '/auth/password', {currentPassword: 'wrong', newPassword}, actor.token, 400);
  await request('PUT', '/auth/password', {currentPassword: password, newPassword}, actor.token, 204);
  await request('POST', '/auth/login', {email: actor.email, password}, undefined, 401);
  const relogin = await login(actor.email, newPassword);
  await request('PUT', '/auth/password', {currentPassword: newPassword, newPassword: password}, relogin.token, 204);
}
const message = {name, email: patient.email, subject: `E2E contact ${runId}`, message: 'Please confirm the clinic hours.'};
await request('POST', '/contact-messages', message, undefined, 401);
await request('POST', '/contact-messages', {...message, email: 'invalid'}, patient.token, 400);
await request('POST', '/contact-messages', message, patient.token, 201);
await request('GET', '/contact-messages', undefined, patient.token, 403);
const inbox = await request('GET', '/contact-messages', undefined, admin.token);
assert.ok(inbox.content.some(row => row.subject === message.subject && row.message === message.message));
await request('POST', '/branches', {branchName: 'Forbidden'}, patient.token, 403);
const profile = await request('GET', '/patient-profiles/me', undefined, patient.token);
assert.equal(profile.user?.id, patient.id, 'Patient profile must include the user required by the frontend');
assert.equal(profile.user.passwordHash, undefined);
await request('PUT', '/patient-profiles/me', {dateOfBirth: '1998-01-02', gender: 'male', address: 'Local test', allergies: 'None'}, patient.token);
const doctorName = `E2E Doctor Updated ${runId}`;
await request('PUT', '/doctor-profiles/me', {fullName: doctorName, specialty: 'E2E Internal Medicine', degree: 'MD'}, doctor.token);
assert.equal((await request('GET', '/doctor-profiles/me', undefined, doctor.token)).user.fullName, doctorName);
for (const role of ['doctors', 'patients', 'staffs']) await request('POST', `/users/${role}/search`, {page: 0, size: 10}, admin.token);
console.log('PASS registration, all roles, profiles and role restrictions');

const product = await request('POST', '/products', {productName: `E2E Medicine ${runId}`, price: 10000, productType: 'MEDICINE', category: 'E2E'}, admin.token);
await request('POST', '/products/search', {search: product.productName, page: 0, size: 10});
await request('PATCH', '/inventory/stock', {branchId: branch.id, productId: product.id, quantityChange: 100}, staff.token);
const service = await request('POST', '/services', {serviceName: `E2E Consultation ${runId}`, price: 150000}, admin.token);
await request('POST', '/service-materials', {serviceId: service.id, productId: product.id, quantityConsumed: 1}, admin.token);
const protocol = await request('POST', '/protocols', {protocolName: `E2E Protocol ${runId}`, totalSessions: 2, price: 300000}, admin.token);
await request('POST', `/protocols/${protocol.id}/services`, {serviceIds: [service.id]}, admin.token);
await request('POST', '/protocol-tracking/start', {protocolId: protocol.id}, patient.token);
await request('GET', `/protocol-tracking/patient/${patient.id}`, undefined, patient.token);
await request('POST', '/inventory/branch/search', {branchId: branch.id, page: 0, size: 10}, staff.token);
await request('POST', '/inventory/low-stock/search', {branchId: branch.id, page: 0, size: 10}, staff.token);
const noHistory = await request('POST', '/api/forecast/medicine/batch', {branch_id: branch.id, product_ids: [product.id], history_days: 7}, staff.token);
assert.equal(noHistory[product.id].success, false);
console.log('PASS services, protocols and inventory entry');

const day = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10);
const booking = {doctorId: doctor.id, branchId: branch.id, appointmentTime: `${day}T08:00:00+07:00`, notes: 'E2E consultation'};
await request('GET', `/slots/available?doctorId=${doctor.id}&date=${day}`);
const appointment = await request('POST', '/appointments', booking, patient.token);
assert.equal(appointment.patient.id, patient.id);
assert.equal(appointment.doctor.id, doctor.id);
await request('POST', '/appointments', booking, patient.token, 400);
await request('GET', `/appointments/patient/${patient.id}`, undefined, patient.token);
await request('GET', `/appointments/doctor/${doctor.id}`, undefined, doctor.token);
await request('PUT', `/appointments/${appointment.id}`, {notes: 'E2E updated notes'}, patient.token);
await request('POST', `/appointments/doctor/${doctor.id}/appointments`, {page: 0, size: 10}, doctor.token);
await request('POST', '/appointments/staff/appointments', {page: 0, size: 10}, staff.token);
await request('PATCH', `/appointments/status/${appointment.id}`, {status: 'CONFIRMED'}, staff.token);
const canceled = await request('POST', '/appointments', {...booking, appointmentTime: `${day}T08:15:00+07:00`}, patient.token);
await request('PUT', `/appointments/${canceled.id}/cancel`, undefined, patient.token);
const freeSlots = await request('GET', `/slots/available?doctorId=${doctor.id}&date=${day}`);
assert.ok(freeSlots.includes('08:15:00'), 'Cancellation must release the booked slot');
console.log('PASS booking, duplicate protection, listing, confirmation and cancellation');

const record = await request('POST', '/medical-records', {
  appointmentId: appointment.id, diagnosis: 'E2E diagnosis', icd10Code: 'Z00', serviceIds: [service.id],
  prescriptionItems: [{productId: product.id, quantity: 2, dosage: 'E2E test only'}],
}, doctor.token);
const recordDetail = await request('GET', `/medical-records/${record.id}/details`, undefined, doctor.token);
assert.ok(recordDetail);
const serviceTotal = await request('GET', `/medical-records/${record.id}/calculate-total?type=SERVICE_PAYMENT`, undefined, staff.token);
assert.equal(serviceTotal.totalAmount, 150000);
const drugTotal = await request('GET', `/medical-records/${record.id}/calculate-total?type=DRUG_PAYMENT`, undefined, staff.token);
assert.equal(drugTotal.totalAmount, 20000);
const history = await request('GET', '/medical-records/patient/me', undefined, patient.token);
assert.ok(history.content.some(row => row.medicalRecordId === record.id));
assert.deepEqual(await request('GET', '/medical-records/staff/dashboard', undefined, staff.token), {total: 1, completed: 0, pending: 1});
await request('GET', '/medical-records/staff/dashboard', undefined, patient.token, 403);
await request('POST', `/medical-records/${record.id}/lock`, {signatureData: 'E2E signature'}, doctor.token);
await request('PATCH', `/appointments/status/${appointment.id}`, {status: 'COMPLETED'}, staff.token);
assert.deepEqual(await request('GET', '/medical-records/staff/dashboard', undefined, staff.token), {total: 1, completed: 1, pending: 0});
await request('PATCH', `/appointments/status/${appointment.id}`, {status: 'COMPLETED'}, staff.token);
const completedProfile = await request('GET', '/patient-profiles/me', undefined, patient.token);
assert.equal(completedProfile.points, 15, 'Only completion awards points, once');
await request('POST', '/reviews', {appointmentId: appointment.id, rating: 5, comment: 'E2E review'}, patient.token);
await request('POST', '/reviews', {appointmentId: appointment.id, rating: 5, comment: 'Duplicate'}, patient.token, 400);
await request('GET', `/reviews/doctor/${doctor.id}`, undefined, patient.token);
console.log('PASS medical records, prescriptions, totals, history and signature');

const medicalStockBefore = (await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token)).result.quantity;
const servicePayment = await request('POST', `/api/v1/payment/appointments/${appointment.id}/services`, {}, patient.token);
assert.equal(servicePayment.amount, 150000);
await request('POST', `/api/v1/payment/${servicePayment.id}/submit`, {}, patient.token);
assert.equal((await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token)).result.quantity, medicalStockBefore);
await request('POST', `/api/v1/payment/${servicePayment.id}/confirm`, {}, staff.token);
await request('POST', `/api/v1/payment/${servicePayment.id}/confirm`, {}, admin.token, 403);
assert.equal((await request('GET', `/appointments/${appointment.id}`, undefined, patient.token)).status, 'COMPLETED');
assert.equal((await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token)).result.quantity, medicalStockBefore - 1);
const prescriptionPayment = await request('POST', `/api/v1/payment/appointments/${appointment.id}/prescription`, {}, patient.token);
assert.equal(prescriptionPayment.amount, 20000);
await request('POST', `/api/v1/payment/${prescriptionPayment.id}/submit`, {}, patient.token);
await request('POST', `/api/v1/payment/${prescriptionPayment.id}/confirm`, {}, staff.token);
assert.equal((await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token)).result.quantity, medicalStockBefore - 3);
console.log('PASS service and prescription transfer approval with separate stock deductions');

const bill = await request('POST', '/bills/prod', {patientId: patient.id, branchId: branch.id, billType: 'DRUG_PAYMENT', items: [{productId: product.id, quantity: 3, unitPrice: 1}]}, staff.token);
assert.equal(bill.totalAmount, 30000, 'Prices must come from the product catalog');
await request('GET', `/bills/${bill.billId}`, undefined, staff.token, 403);
const checkout = await request('POST', `/api/v1/payment/bills/${bill.billId}`, {}, patient.token);
assert.equal(checkout.status, 'PENDING');
assert.ok(checkout.bankDetails.stk && checkout.bankDetails.bank && checkout.bankDetails.qrImage);
await request('POST', `/api/v1/payment/${checkout.id}/confirm`, {}, staff.token, 409);
await request('POST', `/api/v1/payment/${checkout.id}/confirm`, {}, otherStaff.token, 403);
await request('POST', `/bills/${bill.billId}/mark-paid`, {}, otherStaff.token, 403);
const submitted = await request('POST', `/api/v1/payment/${checkout.id}/submit`, {}, patient.token);
assert.equal(submitted.status, 'AWAITING_CONFIRMATION');
assert.equal((await request('GET', `/bills/${bill.billId}`, undefined, patient.token)).status, 'AWAITING_CONFIRMATION');
await request('POST', `/api/v1/payment/${checkout.id}/confirm`, {}, patient.token, 403);
await request('GET', '/api/v1/payment/queue?status=AWAITING_CONFIRMATION', undefined, staff.token);
await request('GET', '/api/v1/payment/queue', undefined, admin.token, 403);
await request('GET', `/api/v1/payment/${checkout.id}`, undefined, staff.token, 403);
await request('POST', `/api/v1/payment/${checkout.id}/submit`, {}, admin.token, 403);
const confirmations = await Promise.all([staff, staff].map(actor => request('POST', `/api/v1/payment/${checkout.id}/confirm`, {}, actor.token)));
assert.ok(confirmations.every(p => p.status === 'PAID'));
const inventory = await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token);
assert.equal(inventory.result.quantity, medicalStockBefore - 6);
await request('POST', `/api/v1/payment/${checkout.id}/confirm`, {}, staff.token);
const inventoryAgain = await request('GET', `/inventory/${branch.id}/${product.id}`, undefined, staff.token);
assert.equal(inventoryAgain.result.quantity, medicalStockBefore - 6, 'Repeated settlement must not deduct inventory again');
const checkoutAgain = await request('POST', `/api/v1/payment/bills/${bill.billId}`, {}, patient.token);
assert.equal(checkoutAgain.id, checkout.id);
assert.equal(checkoutAgain.status, 'PAID');
console.log('PASS bank transfer acknowledgement, branch staff approval, permissions and concurrent settlement');
await request('POST', '/bills/search', {branchId: branch.id, page: 0, size: 20}, staff.token);
await request('POST', '/bills/prod', {patientId: patient.id, branchId: branch.id, billType: 'DRUG_PAYMENT', items: [{productId: product.id, quantity: -1, unitPrice: 1}]}, staff.token, 400);
const report = await request('GET', `/reports/revenue?branchId=${branch.id}`, undefined, admin.token);
assert.equal(report.result?.totalRevenue ?? report.data?.totalRevenue, 200000);
assert.deepEqual(report.result.topProducts[0], {productName: product.productName, quantity: 5, revenue: 50000, percentageOfTotal: 25});
const serviceReport = await request('GET', `/reports/revenue?branchId=${branch.id}&billType=SERVICE_PAYMENT`, undefined, admin.token);
assert.equal(serviceReport.result.totalRevenue, 150000);
assert.deepEqual(serviceReport.result.topProducts, []);
const dashboard = await request('GET', '/reports/dashboard', undefined, admin.token);
assert.ok(dashboard.today >= 200000);
assert.equal(dashboard.trend.length, 7);
await request('GET', '/reports/dashboard', undefined, staff.token, 403);
await request('GET', `/reports/revenue/export/excel?branchId=${branch.id}`, undefined, admin.token);
await request('GET', `/reports/revenue/export/pdf?branchId=${branch.id}`, undefined, admin.token);
const forecast = await request('POST', '/api/forecast/medicine/batch', {branch_id: branch.id, product_ids: [product.id], history_days: 7}, staff.token);
assert.equal(forecast[product.id].success, true);
assert.equal(forecast[product.id].forecast.length, 7);
console.log('PASS server-priced bills, settlement, stock, reports, exports and forecasts');

const stockPath = `/inventory/branch/${branch.id}/product/${product.id}`;
await request('DELETE', stockPath, undefined, staff.token, 403);
await request('DELETE', stockPath, undefined, admin.token, 409);
await request('PATCH', '/inventory/stock', {branchId: branch.id, productId: product.id, quantityChange: -inventoryAgain.result.quantity}, staff.token);
await request('DELETE', stockPath, undefined, admin.token, 204);
await request('DELETE', stockPath, undefined, admin.token, 204);
const branchStock = await request('POST', '/inventory/branch/search', {branchId: branch.id, page: 0, size: 10}, admin.token);
assert.ok(!branchStock.result.content.some(row => row.productId === product.id));
await request('DELETE', `/products/${product.id}`, undefined, admin.token, 204);
const activeProducts = await request('POST', '/products/search', {search: product.productName, includeInactive: true}, patient.token);
assert.equal(activeProducts.totalElements, 0);
const inactiveProducts = await request('POST', '/products/search', {search: product.productName, includeInactive: true}, admin.token);
assert.equal(inactiveProducts.content[0].active, false);
await request('POST', '/bills/prod', {branchId: branch.id, billType: 'DRUG_PAYMENT', items: [{productId: product.id, quantity: 1, unitPrice: 1}]}, staff.token, 400);
console.log('PASS inventory deletion, catalog withdrawal and preserved admin visibility');

const png = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/lXcAAAAASUVORK5CYII=', 'base64');
for (const [route, actor] of [['/users/avatar', patient], [`/products/${product.id}/image`, admin]]) {
  const form = new FormData(); form.append('file', new Blob([png], {type: 'image/png'}), 'e2e.png');
  const uploaded = await fetch(base + route, {method: 'POST', headers: {Authorization: `Bearer ${actor.token}`}, body: form});
  assert.equal(uploaded.status, 200, `Upload ${route}`);
  const uploadedBody = await uploaded.json();
  const url = uploadedBody.avatarUrl || uploadedBody.imageUrl;
  assert.ok(url?.startsWith(base + '/uploads/'));
  assert.equal((await fetch(url)).status, 200);
  checks += 2;
}
console.log('PASS avatar and product image upload to local storage');

const contacts = await request('GET', '/api/chat/users?q=' + encodeURIComponent(doctor.email), undefined, patient.token);
assert.ok(contacts.some(contact => contact.id === doctor.id));
const staffRoom = await request('POST', '/api/chat/rooms/one2one?userB=' + staff.id, {}, doctor.token);
const staffMessage = await request('POST', '/api/chat/rooms/' + staffRoom.id + '/messages', {content: 'E2E doctor to staff'}, doctor.token);
assert.equal(staffMessage.senderId, doctor.id);
await request('GET', '/api/chat/rooms/' + staffRoom.id + '/messages', undefined, patient.token, 403);
const room = await request('POST', `/api/chat/rooms/one2one?userA=${patient.id}&userB=${doctor.id}`, undefined, patient.token);
await request('GET', `/api/chat/rooms/${room.id}/participants`, undefined, doctor.token);
await request('GET', '/api/chat/doctors/online', undefined, patient.token);
// Verify the actual STOMP broker and database persistence without any Redis server.
const ws = new WebSocket(base.replace('http', 'ws') + '/ws-chat?access_token=' + doctor.token);
await new Promise((resolve, reject) => {
  const timer = setTimeout(() => reject(new Error('WebSocket/STOMP timeout')), 15000);
  ws.addEventListener('open', () => ws.send('CONNECT\naccept-version:1.2\nheart-beat:0,0\n\n\0'));
  ws.addEventListener('error', reject);
  ws.addEventListener('message', event => {
    const frame = String(event.data);
    if (frame.startsWith('CONNECTED')) {
      ws.send(`SUBSCRIBE\nid:e2e\ndestination:/user/queue/chat\n\n\0`);
      const message = JSON.stringify({roomId: room.id, senderId: doctor.id, content: `E2E message ${runId}`, messageType: 'TEXT'});
      ws.send(`SEND\ndestination:/app/chat.send\ncontent-type:application/json\n\n${message}\0`);
    }
    if (frame.startsWith('MESSAGE') && frame.includes(`E2E message ${runId}`)) { clearTimeout(timer); resolve(); }
    if (frame.startsWith('ERROR')) { clearTimeout(timer); reject(new Error(frame)); }
  });
});
const online = await request('GET', '/api/chat/doctors/online', undefined, patient.token);
assert.ok(online.includes(doctor.id), 'Doctor presence must work without Redis');
await new Promise(resolve => { ws.addEventListener('close', resolve, {once: true}); ws.close(); });
let afterDisconnect = [];
for (let attempt = 0; attempt < 10; attempt++) {
  afterDisconnect = await request('GET', '/api/chat/doctors/online', undefined, patient.token);
  if (!afterDisconnect.includes(doctor.id)) break;
  await new Promise(resolve => setTimeout(resolve, 100));
}
assert.ok(!afterDisconnect.includes(doctor.id));
const messages = await request('GET', `/api/chat/rooms/${room.id}/messages`, undefined, patient.token);
assert.ok(messages.some(m => m.content === `E2E message ${runId}`));
console.log('PASS WebSocket/STOMP messages, online presence and chat persistence');

const branchPage = await request('GET', '/branches/page?size=1&q=' + encodeURIComponent(branch.branchName), undefined, admin.token);
assert.equal(branchPage.totalElements, 1); assert.equal(branchPage.content[0].id, branch.id);
const servicePage = await request('POST', '/services/search/page', {search: service.serviceName, page: 0, size: 1}, admin.token);
assert.equal(servicePage.totalElements, 1); assert.equal(servicePage.content[0].id, service.id);
const contactSearch = '/api/chat/users/search?q=' + encodeURIComponent(runId);
const firstContacts = await request('GET', contactSearch + '&page=0&size=2', undefined, patient.token);
const nextContacts = await request('GET', contactSearch + '&page=1&size=2', undefined, patient.token);
assert.equal(firstContacts.totalElements, 3);
assert.equal(firstContacts.content.length, 2);
assert.equal(nextContacts.content.length, 1);
assert.equal(firstContacts.number, 0); assert.equal(nextContacts.number, 1);
assert.equal(firstContacts.totalElements, nextContacts.totalElements);
const firstContactIds = new Set(firstContacts.content.map(u => u.id));
assert.ok(nextContacts.content.every(u => !firstContactIds.has(u.id)));
const emptyContacts = await request('GET', '/api/chat/users/search?q=missing-pagination-' + runId, undefined, patient.token);
assert.equal(emptyContacts.totalElements, 0); assert.equal(emptyContacts.content.length, 0);
console.log('PASS paged branch, service and contact search APIs with accurate totals');

fs.mkdirSync('.local', {recursive: true});
fs.writeFileSync('.local/smoke-result.json', JSON.stringify({at: new Date().toISOString(), base, checks, accounts: { doctor: doctor.email, staff: staff.email, patient: patient.email}, branchId: branch.id}, null, 2));
console.log(`PASS ${checks} HTTP checks plus business assertions and WebSocket delivery`);
