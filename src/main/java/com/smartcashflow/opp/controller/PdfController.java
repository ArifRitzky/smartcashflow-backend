package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.service.PdfService;
import com.smartcashflow.opp.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/pdf")
@RequiredArgsConstructor
public class PdfController {

    private final PdfService pdfService;
    private final UserService userService;

    @GetMapping("/laporan/{userId}")
    public ResponseEntity<byte[]> downloadLaporan(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int bulan,
            @RequestParam(defaultValue = "0") int tahun) {

        // Default ke bulan & tahun sekarang
        LocalDate now = LocalDate.now();
        int b = bulan > 0 ? bulan : now.getMonthValue();
        int t = tahun > 0 ? tahun : now.getYear();

        if (b > 12 || t < 2000 || t > 2100) {
            return ResponseEntity.badRequest().build();
        }

        Optional<User> user = userService.findById(userId);
        if (user.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            byte[] pdf = pdfService.generateLaporanBulanan(user.get(), b, t);
            String filename = "laporan-smartcashflow-" + t + "-" + String.format("%02d", b) + ".pdf";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (Exception e) {
            log.error("Gagal membuat laporan PDF untuk user {} ({}/{})", userId, b, t, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
