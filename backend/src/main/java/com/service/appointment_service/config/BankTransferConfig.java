package com.service.appointment_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BankTransferConfig {
    @Value("${app.payment.stk:0000000000}") private String stk;
    @Value("${app.payment.bank:Ngân hàng mẫu}") private String bank;
    @Value("${app.payment.qr-image:/assets/images/payment-qr-demo.svg}") private String qrImage;
    @Value("${app.payment.demo:true}") private boolean demo;

    public record Details(String stk, String bank, String qrImage, boolean demo) {}
    public Details details() { return new Details(stk, bank, qrImage, demo); }
}
