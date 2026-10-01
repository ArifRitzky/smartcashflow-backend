package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Data
public class Transaction {


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "transaction_id")
    private UUID transactionId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "nominal", precision = 15, scale = 2, nullable = false)
    private BigDecimal nominal;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipe", nullable = false)
    private TipeTransaksi tipe;  // INCOME / EXPENSE

    @Column(name = "tanggal")
    private LocalDate tanggal;

    @Column(name = "keterangan")
    private String keterangan;

    @Enumerated(EnumType.STRING)
    @Column(name = "ocr_status")
    private OcrStatus ocrStatus = OcrStatus.NONE;

    @Column(name = "ocr_raw_text", columnDefinition = "TEXT")
    private String ocrRawText;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (tanggal == null) tanggal = LocalDate.now();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public enum TipeTransaksi { INCOME, EXPENSE }
    public enum OcrStatus { NONE, PENDING, SUCCESS, FAILED }
}