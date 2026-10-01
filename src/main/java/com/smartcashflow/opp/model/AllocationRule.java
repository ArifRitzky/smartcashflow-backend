package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "allocation_rules")
@Data
public class AllocationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "rule_id")
    private UUID ruleId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "nama_pos", nullable = false)
    private String namaPos;

    @Column(name = "persentase", precision = 5, scale = 2)
    private BigDecimal persentase;  // salah satu dari dua ini diisi

    @Column(name = "fixed_nominal", precision = 15, scale = 2)
    private BigDecimal fixedNominal;  // salah satu dari dua ini diisi

    @ManyToOne
    @JoinColumn(name = "parent_rule_id")  // nullable = root node
    private AllocationRule parentRule;

    @ManyToOne
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;

    @Column(name = "urutan")
    private Integer urutan;

    @Column(name = "is_active")
    private Boolean isActive = true;
}