package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "allocation_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AllocationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID historyId;

    @ManyToOne
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @ManyToOne
    @JoinColumn(name = "rule_id", nullable = false)
    private AllocationRule rule;

    private String namaPosSnapshot;

    @Column(precision = 5, scale = 2)
    private BigDecimal persentaseSnapshot;

    @Column(precision = 15, scale = 2)
    private BigDecimal nominalDialokasikan;

    @ManyToOne
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;

    private LocalDateTime executedAt = LocalDateTime.now();
}