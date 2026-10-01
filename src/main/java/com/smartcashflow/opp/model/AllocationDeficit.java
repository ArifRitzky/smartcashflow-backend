package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "allocation_deficits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AllocationDeficit {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID deficitId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "rule_id", nullable = false)
    private AllocationRule rule;

    @ManyToOne
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @Column(precision = 15, scale = 2)
    private BigDecimal nominalDibutuhkan;

    @Column(precision = 15, scale = 2)
    private BigDecimal saldoTersedia;

    @Column(precision = 15, scale = 2)
    private BigDecimal selisih;

    @Enumerated(EnumType.STRING)
    private StatusDeficit status; // UNRESOLVED atau RESOLVED

    public enum StatusDeficit { UNRESOLVED, RESOLVED }
}