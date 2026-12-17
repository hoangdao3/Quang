package com.service.sys_srv.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "contact_messages")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class ContactMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(nullable = false, length = 200)
    private String subject;
    @Column(nullable = false, length = 4000)
    private String message;
    @CreationTimestamp
    private Instant createdAt;

    public ContactMessage(String name, String email, String subject, String message) {
        this.name = name.strip();
        this.email = email.strip();
        this.subject = subject.strip();
        this.message = message.strip();
    }
}
