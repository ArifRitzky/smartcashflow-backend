package com.smartcashflow.opp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "wallets")
@Data
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "wallet_id")
    private UUID walletId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    // User.defaultWallet -> Wallet.user -> User would loop forever when writing JSON.
    // allowSetters keeps the ignoral on output only: applied to reading too, Jackson cannot
    // build a deserializer for this User <-> Wallet cycle and every POST /api/wallets fails with 400.
    @JsonIgnoreProperties(value = "defaultWallet", allowSetters = true)
    private User user;

    @Column(name = "nama_wallet", nullable = false)
    private String namaWallet;

    @Column(name = "saldo", precision = 15, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Column(name = "currency", length = 3)
    private String currency = "IDR";

    @Column(name = "is_active")
    private Boolean isActive = true;
}