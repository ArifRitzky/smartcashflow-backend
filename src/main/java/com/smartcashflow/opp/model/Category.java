package com.smartcashflow.opp.model;

import jakarta.persistence.*;
import lombok.Data;
import java.util.UUID;

@Entity
@Table(name = "categories")
@Data
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "category_id")
    private UUID categoryId;

    @ManyToOne
    @JoinColumn(name = "user_id")  // nullable = kategori default sistem
    private User user;

    @Column(name = "nama_kategori", nullable = false)
    private String namaKategori;

    @Column(name = "icon_key")
    private String iconKey;
}