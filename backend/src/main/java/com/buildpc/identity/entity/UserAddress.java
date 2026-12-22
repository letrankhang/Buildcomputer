package com.buildpc.identity.entity;

import java.time.Instant;

import com.buildpc.common.address.Province;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_address")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String recipient;

    @Column(nullable = false, length = 15)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32, columnDefinition = "varchar(32)")
    private Province province;

    @Column(nullable = false, length = 100)
    private String ward;

    @Column(nullable = false, length = 200)
    private String street;

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public UserAddress(Long userId, Instant now) {
        this.userId = userId;
        this.createdAt = now;
    }

    public void change(String recipient, String phone, Province province, String ward, String street) {
        this.recipient = recipient;
        this.phone = phone;
        this.province = province;
        this.ward = ward;
        this.street = street;
    }

    public void makeDefault() {
        this.defaultAddress = true;
    }
}
