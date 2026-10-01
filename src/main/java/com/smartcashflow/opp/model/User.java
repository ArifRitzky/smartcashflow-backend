package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "google_id")
    private String googleId;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(name = "nama")
    private String nama;

    @Column(name = "phone_number")
    private String phoneNumber;

    @ManyToOne
    @JoinColumn(name = "default_wallet_id")
    private Wallet defaultWallet;

    @Column(name = "background_type")
    @Enumerated(EnumType.STRING)
    private BackgroundType backgroundType = BackgroundType.DEFAULT;

    @Column(name = "background_value")
    private String backgroundValue; // hex / gradient key / URL gambar

    @Column(name = "theme_color")
    private String themeColor = "#1D9E75"; // warna aksen default hijau

    public enum BackgroundType { DEFAULT, COLOR, GRADIENT, CUSTOM_IMAGE }

}