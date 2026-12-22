package com.buildpc.setting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "store_setting")
@Getter
@Setter
@NoArgsConstructor
public class StoreSetting {

    public static final int ONLY = 1;

    @Id
    @Setter(AccessLevel.NONE)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String hotline;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false, length = 100)
    private String bankName;

    @Column(nullable = false, length = 30)
    private String bankAccount;

    @Column(nullable = false, length = 100)
    private String bankOwner;

    @Column(nullable = false)
    private int transferHours;

    private Long assemblyFee;

    @Version
    @Setter(AccessLevel.NONE)
    private int version;
}
