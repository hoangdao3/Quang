package com.clinic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.product_inventory_service.product_inventory_service.entity.*;
import com.product_inventory_service.product_inventory_service.repository.*;
import com.service.appointment_service.entity.Appointment;
import com.service.appointment_service.entity.Enum.AppointmentStatus;
import com.service.appointment_service.repository.AppointmentRepository;
import com.service.appointment_service.repository.PaymentRepository;
import com.service.medical_record_service.entity.*;
import com.service.medical_record_service.entity.Enum.*;
import com.service.medical_record_service.repository.*;
import com.service.sys_srv.entity.Branch;
import com.service.sys_srv.entity.User;
import com.service.sys_srv.entity.Enum.UserRole;
import com.service.sys_srv.repository.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Transactional
class BankTransferFlowTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired BranchRepository branches;
    @Autowired BillRepository bills;
    @Autowired BillLineRepository lines;
    @Autowired ProductRepository products;
    @Autowired InventoryRepository inventory;
    @Autowired AppointmentRepository appointments;
    @Autowired PaymentRepository payments;
    @Autowired com.service.medical_record_service.repository.ServiceRepository catalog;

    private User person(UserRole role) {
        User u = new User();
        u.setEmail("transfer." + UUID.randomUUID() + "@clinic.test");
        u.setFullName("Transfer test " + role);
        u.setPasswordHash("unused-in-authenticated-request");
        u.setRole(role); u.setActive(true);
        return users.saveAndFlush(u);
    }
    private RequestPostProcessor as(User u) {
        return user(u.getEmail()).authorities(new SimpleGrantedAuthority(u.getRole().name().toLowerCase()));
    }
    private Branch branch() {
        Branch b = new Branch(); b.setBranchName("Transfer branch " + UUID.randomUUID());
        return branches.saveAndFlush(b);
    }

    @Test
    void onlyBranchStaffCanSettleAfterPayerSubmissionAndRepeatedClicksDoNotDeductTwice() throws Exception {
        User payer = person(UserRole.patient), stranger = person(UserRole.patient), staff = person(UserRole.staff);
        User cashier = person(UserRole.staff), admin = person(UserRole.ADMIN);
        Branch branch = branch();
        cashier.setBranchId(branch.getId()); users.saveAndFlush(cashier);
        Product product = new Product(); product.setProductName("Transfer stock " + UUID.randomUUID()); product.setPrice(BigDecimal.TEN);
        product = products.saveAndFlush(product);
        InventoryId stockId = new InventoryId(); stockId.setBranchId(branch.getId()); stockId.setProductId(product.getId());
        Inventory stock = new Inventory(); stock.setId(stockId); stock.setQuantity(10); inventory.saveAndFlush(stock);
        staff.setBranchId(branch().getId()); users.saveAndFlush(staff);
        Bill bill = new Bill(); bill.setRecipientAddress("Delivery"); bill.setPatientId(payer.getId()); bill.setCreatorId(payer.getId());
        bill.setBranchId(branch.getId()); bill.setBillType(BillType.DRUG_PAYMENT); bill.setTotalAmount(new BigDecimal("20"));
        bill = bills.saveAndFlush(bill);
        BillLine line = new BillLine(); line.setBill(bill); line.setProductId(product.getId()); line.setQuantity(2);
        line.setUnitPrice(BigDecimal.TEN); line.setLineAmount(new BigDecimal("20")); lines.saveAndFlush(line);
        String path = "/api/v1/payment";
        http.perform(post(path + "/bills/" + bill.getId())).andExpect(status().isUnauthorized());
        String raw = http.perform(post(path + "/bills/" + bill.getId()).with(as(payer)))
                .andExpect(status().isOk()).andExpect(jsonPath("status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(raw).get("id").asText();
        http.perform(post(path + "/bills/" + bill.getId()).with(as(payer))).andExpect(jsonPath("id").value(id));
        for (User other : List.of(admin, staff, cashier, stranger, person(UserRole.doctor))) {
            http.perform(get(path + "/" + id).with(as(other))).andExpect(status().isForbidden());
            http.perform(post(path + "/" + id + "/submit").with(as(other))).andExpect(status().isForbidden());
            http.perform(post(path + "/bills/" + bill.getId()).with(as(other))).andExpect(status().isForbidden());
            http.perform(get("/bills/" + bill.getId()).with(as(other))).andExpect(status().isForbidden());
            http.perform(get("/bills/" + bill.getId() + "/check-stock").with(as(other))).andExpect(status().isForbidden());
            http.perform(get("/bills/mine/orders").with(as(other))).andExpect(jsonPath("totalElements").value(0));
            http.perform(post("/bills/search").with(as(other)).contentType("application/json").content("{}"))
                    .andExpect(jsonPath("totalElements").value(0));
        }
        http.perform(get("/bills/mine/orders").with(as(payer))).andExpect(jsonPath("content[0].id").value(bill.getId().toString()));
        http.perform(get(path + "/queue").with(as(admin))).andExpect(status().isForbidden());
        http.perform(get(path + "/queue").with(as(person(UserRole.staff)))).andExpect(status().isForbidden());
        http.perform(get(path + "/queue").with(as(cashier))).andExpect(jsonPath("totalElements").value(0));
        http.perform(get(path + "/" + id).with(as(stranger))).andExpect(status().isForbidden());
        http.perform(post(path + "/" + id + "/submit").with(as(stranger))).andExpect(status().isForbidden());
        http.perform(post(path + "/" + id + "/confirm").with(as(cashier))).andExpect(status().isConflict());
        http.perform(post(path + "/" + id + "/confirm").with(as(staff))).andExpect(status().isForbidden());
        http.perform(post("/bills/" + bill.getId() + "/mark-paid").with(as(staff))).andExpect(status().isForbidden());
        http.perform(get(path + "/queue").with(as(payer))).andExpect(status().isForbidden());
        http.perform(post(path + "/" + id + "/submit").with(as(payer))).andExpect(status().isOk())
                .andExpect(jsonPath("status").value("AWAITING_CONFIRMATION")).andExpect(jsonPath("paidAt").isEmpty());
        http.perform(post(path + "/" + id + "/submit").with(as(payer))).andExpect(jsonPath("status").value("AWAITING_CONFIRMATION"));
        assertThat(bills.findById(bill.getId()).orElseThrow().getStatus()).isEqualTo(BillStatus.AWAITING_CONFIRMATION);
        assertThat(inventory.findById(stockId).orElseThrow().getQuantity()).isEqualTo(10);
        http.perform(post(path + "/" + id + "/confirm").with(as(payer))).andExpect(status().isForbidden());
        http.perform(get(path + "/queue").with(as(cashier))).andExpect(jsonPath("content[0].id").value(id))
                .andExpect(jsonPath("content[0].email").doesNotExist());
        http.perform(get(path + "/queue").param("branchId", branch.getId().toString()).with(as(staff)))
                .andExpect(jsonPath("totalElements").value(0));
        for (User forbidden : List.of(admin, staff, stranger)) {
            http.perform(post(path + "/" + id + "/confirm").with(as(forbidden))).andExpect(status().isForbidden());
            http.perform(post("/bills/" + bill.getId() + "/mark-paid").with(as(forbidden))).andExpect(status().isForbidden());
        }
        http.perform(post(path + "/" + id + "/confirm").with(as(cashier))).andExpect(status().isOk())
                .andExpect(jsonPath("status").value("PAID"));
        assertThat(payments.findById(UUID.fromString(id)).orElseThrow().getConfirmedBy()).isEqualTo(cashier.getId());
        http.perform(post("/bills/" + bill.getId() + "/mark-paid").with(as(cashier))).andExpect(status().isOk()).andExpect(jsonPath("status").value("PAID"));
        assertThat(inventory.findById(stockId).orElseThrow().getQuantity()).isEqualTo(8);
        assertThat(bills.findById(bill.getId()).orElseThrow().getStatus()).isEqualTo(BillStatus.PAID);
    }

    @Test
    void staffCannotConfirmTheirOwnPurchaseEvenInTheirAssignedBranch() throws Exception {
        Branch branch = branch();
        User buyer = person(UserRole.staff);
        buyer.setBranchId(branch.getId());
        users.saveAndFlush(buyer);
        Bill bill = new Bill();
        bill.setPatientId(buyer.getId());
        bill.setBranchId(branch.getId());
        bill.setTotalAmount(BigDecimal.TEN);
        bill.setBillType(BillType.DRUG_PAYMENT);
        bill = bills.saveAndFlush(bill);
        String raw = http.perform(post("/api/v1/payment/bills/" + bill.getId()).with(as(buyer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String path = "/api/v1/payment/" + json.readTree(raw).get("id").asText();
        http.perform(post(path + "/submit").with(as(buyer))).andExpect(status().isOk());
        http.perform(get("/api/v1/payment/queue").with(as(buyer))).andExpect(jsonPath("totalElements").value(0));
        http.perform(post(path + "/confirm").with(as(buyer))).andExpect(status().isForbidden());
        http.perform(post("/bills/" + bill.getId() + "/mark-paid").with(as(buyer))).andExpect(status().isForbidden());
    }

    @Test
    void appointmentIsConfirmedOnlyAfterReceiptAndCreatesOnePaidBill() throws Exception {
        User payer = person(UserRole.patient), cashier = person(UserRole.staff), doctor = person(UserRole.doctor);
        Branch branch = branch();
        cashier.setBranchId(branch.getId()); users.saveAndFlush(cashier);
        Appointment a = new Appointment(); a.setPatientId(payer.getId()); a.setDoctorId(doctor.getId());
        a.setBranchId(branch.getId()); a.setPriceAtBooking(new BigDecimal("150000")); a.setAppointmentTime(OffsetDateTime.now().plusDays(10));
        a.setStatus(AppointmentStatus.PENDING); a = appointments.saveAndFlush(a);
        String raw = http.perform(post("/api/v1/payment/appointments/" + a.getId()).with(as(payer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = json.readTree(raw).get("id").asText();
        http.perform(post("/api/v1/payment/" + id + "/submit").with(as(payer))).andExpect(status().isOk());
        assertThat(appointments.findById(a.getId()).orElseThrow().getStatus()).isEqualTo(AppointmentStatus.PENDING);
        http.perform(post("/api/v1/payment/" + id + "/confirm").with(as(cashier)))
                .andExpect(status().isOk()).andExpect(jsonPath("status").value("PAID")).andReturn().getResponse().getContentAsString();
        assertThat(appointments.findById(a.getId()).orElseThrow().getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        UUID bill = payments.findById(UUID.fromString(id)).orElseThrow().getBillId();
        assertThat(bills.findById(bill).orElseThrow().getStatus()).isEqualTo(BillStatus.PAID);
        http.perform(post("/api/v1/payment/" + id + "/confirm").with(as(cashier))).andExpect(status().isOk());
        assertThat(payments.findById(UUID.fromString(id)).orElseThrow().getBillId()).isEqualTo(bill);
    }

    @Test
    void searchFindsNamesAndEmailsAndDoctorCanMessageStaffWithParticipantProtection() throws Exception {
        User doctor = person(UserRole.doctor), staff = person(UserRole.staff), outsider = person(UserRole.patient);
        staff.setFullName("Nguyễn " + UUID.randomUUID()); users.saveAndFlush(staff);
        http.perform(get("/api/chat/users")).andExpect(status().isUnauthorized());
        http.perform(get("/api/chat/users").param("q", staff.getEmail().toUpperCase()).with(as(doctor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(staff.getId().toString()))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
        http.perform(get("/api/chat/users").param("q", staff.getFullName().toUpperCase()).with(as(doctor)))
                .andExpect(jsonPath("$[0].id").value(staff.getId().toString()));
        http.perform(get("/api/chat/users").param("q", doctor.getEmail()).with(as(doctor))).andExpect(content().json("[]"));
        http.perform(post("/api/chat/rooms/one2one").param("userB", doctor.getId().toString()).with(as(doctor))).andExpect(status().isBadRequest());
        String raw = http.perform(post("/api/chat/rooms/one2one").param("userB", staff.getId().toString()).with(as(doctor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long room = json.readTree(raw).get("id").asLong();
        http.perform(post("/api/chat/rooms/one2one").param("userB", doctor.getId().toString()).with(as(staff))).andExpect(jsonPath("id").value(room));
        http.perform(post("/api/chat/rooms/" + room + "/messages").with(as(doctor)).contentType("application/json").content("{\"content\":\"Xin chao\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("senderId").value(doctor.getId().toString()));
        http.perform(get("/api/chat/rooms/" + room + "/messages").with(as(staff))).andExpect(jsonPath("$[0].content").value("Xin chao"));
        http.perform(get("/api/chat/rooms/" + room + "/messages").with(as(outsider))).andExpect(status().isForbidden());
        staff.setActive(false); users.saveAndFlush(staff);
        http.perform(get("/api/chat/users").param("q", staff.getEmail()).with(as(doctor))).andExpect(content().json("[]"));
    }

    @Test
    void separateManagerRoleCannotBeRegistered() throws Exception {
        User admin = person(UserRole.admin);
        String email = "rejected." + UUID.randomUUID() + "@clinic.test";
        String body = json.writeValueAsString(Map.of("email", email, "fullName", "New user", "password", "Clinic@12345", "role", "manager"));
        http.perform(post("/auth/register/staff").with(as(admin)).contentType("application/json").content(body)).andExpect(status().isBadRequest());
        assertThat(users.findByEmail(email)).isEmpty();
    }

    @Test
    void pagedContactSearchReturnsEveryMatchWithoutDuplicatesOrInactiveUsers() throws Exception {
        User caller = person(UserRole.patient);
        String key = "contactpage" + UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            User contact = person(i % 2 == 0 ? UserRole.doctor : UserRole.patient);
            contact.setFullName(key + " Same name"); users.saveAndFlush(contact);
        }
        User hidden = person(UserRole.doctor); hidden.setFullName(key + " hidden"); hidden.setActive(false); users.saveAndFlush(hidden);
        Set<String> ids = new HashSet<>();
        for (int page = 0; page < 3; page++) {
            String raw = http.perform(get("/api/chat/users/search").param("q", key.toUpperCase())
                    .param("page", String.valueOf(page)).param("size", "2").with(as(caller)))
                    .andExpect(status().isOk()).andExpect(jsonPath("totalElements").value(5))
                    .andExpect(jsonPath("totalPages").value(3)).andExpect(jsonPath("number").value(page))
                    .andReturn().getResponse().getContentAsString();
            var rows = json.readTree(raw).get("content");
            assertThat(rows.size()).isEqualTo(page == 2 ? 1 : 2);
            for (var row : rows) {
                assertThat(ids.add(row.get("id").asText())).isTrue();
                assertThat(row.has("passwordHash")).isFalse();
            }
        }
        assertThat(ids).hasSize(5);
        http.perform(get("/api/chat/users/search").param("q", key).param("page", "99").param("size", "2").with(as(caller)))
                .andExpect(jsonPath("content").isEmpty()).andExpect(jsonPath("totalElements").value(5));
        http.perform(get("/api/chat/users/search").param("q", key).param("page", "-1").param("size", "1000").with(as(caller)))
                .andExpect(jsonPath("number").value(0)).andExpect(jsonPath("size").value(100));
        http.perform(get("/api/chat/users/search").param("q", "x").with(as(caller))).andExpect(jsonPath("totalElements").value(0));
    }

    @Test
    void pagedBranchAndServiceListsExposeAccurateTotalsAndRetainPermissions() throws Exception {
        User admin = person(UserRole.admin), patient = person(UserRole.patient);
        String key = "listpage" + UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            Branch branch = branch(); branch.setBranchName(key + " " + i); branches.saveAndFlush(branch);
            var service = new com.service.medical_record_service.entity.Service();
            service.setServiceName(key + " " + i); service.setDescription(key); service.setPrice(BigDecimal.TEN); catalog.saveAndFlush(service);
        }
        User otherRole = person(UserRole.doctor); otherRole.setFullName(key); users.saveAndFlush(otherRole);
        {
            String path = "/branches/page";
            http.perform(get(path).param("q", key).param("size", "2").param("page", "2").with(as(admin)))
                    .andExpect(status().isOk()).andExpect(jsonPath("totalElements").value(5))
                    .andExpect(jsonPath("totalPages").value(3)).andExpect(jsonPath("content.length()").value(1));
            http.perform(get(path).param("q", key).with(as(patient))).andExpect(status().isForbidden());
        }
        String request = json.writeValueAsString(Map.of("search", key, "page", 2, "size", 2, "sortBy", "unknownField", "sortDir", "ASC"));
        http.perform(post("/services/search/page").with(as(admin)).contentType("application/json").content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("totalElements").value(5))
                .andExpect(jsonPath("totalPages").value(3)).andExpect(jsonPath("content.length()").value(1));
        http.perform(post("/services/search/page").with(as(admin)).contentType("application/json").content("{\"search\":\"missingPaginationFixture\"}"))
                .andExpect(jsonPath("totalElements").value(0)).andExpect(jsonPath("content").isEmpty());
    }
}
