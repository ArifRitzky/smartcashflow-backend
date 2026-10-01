package com.smartcashflow.opp.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.repository.TransactionRepository;
import com.smartcashflow.opp.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.itextpdf.text.pdf.draw.LineSeparator;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PdfService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;

    public byte[] generateLaporanBulanan(User user, int bulan, int tahun) throws Exception {

        // Ambil data
        LocalDate start = LocalDate.of(tahun, bulan, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<Transaction> transactions = transactionRepository.findByUserAndTanggalBetween(user, start, end);
        List<Wallet> wallets = walletRepository.findByUserAndIsActiveTrue(user);

        // Hitung total
        BigDecimal totalIncome = transactions.stream()
                .filter(t -> t.getTipe() == Transaction.TipeTransaksi.INCOME)
                .map(Transaction::getNominal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = transactions.stream()
                .filter(t -> t.getTipe() == Transaction.TipeTransaksi.EXPENSE)
                .map(Transaction::getNominal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Setup PDF
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 60, 40);
        PdfWriter.getInstance(document, baos);
        document.open();

        // Font
        Font fontJudul = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, new BaseColor(29, 158, 117));
        Font fontSubjudul = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.DARK_GRAY);
        Font fontNormal = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.DARK_GRAY);
        Font fontBold = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.DARK_GRAY);
        Font fontHeader = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);
        Font fontIncome = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, new BaseColor(29, 158, 117));
        Font fontExpense = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, new BaseColor(226, 75, 74));

        DateTimeFormatter bulanFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"));
        String periodeName = start.format(bulanFormatter);

        // Header
        Paragraph judul = new Paragraph("SmartCashFlow AI", fontJudul);
        judul.setAlignment(Element.ALIGN_CENTER);
        document.add(judul);

        Paragraph subjudul = new Paragraph("Laporan Keuangan Bulanan — " + periodeName, fontSubjudul);
        subjudul.setAlignment(Element.ALIGN_CENTER);
        subjudul.setSpacingAfter(5);
        document.add(subjudul);

        Paragraph info = new Paragraph("Dibuat untuk: " + user.getNama() + " | " + user.getEmail(), fontNormal);
        info.setAlignment(Element.ALIGN_CENTER);
        info.setSpacingAfter(20);
        document.add(info);

        // Garis pemisah
        LineSeparator line = new LineSeparator();
        line.setLineColor(new BaseColor(29, 158, 117));
        document.add(new Chunk(line));
        document.add(Chunk.NEWLINE);

        // Ringkasan
        Paragraph ringkasanTitle = new Paragraph("Ringkasan", fontSubjudul);
        ringkasanTitle.setSpacingAfter(10);
        document.add(ringkasanTitle);

        PdfPTable summaryTable = new PdfPTable(2);
        summaryTable.setWidthPercentage(100);
        summaryTable.setSpacingAfter(20);

        addSummaryRow(summaryTable, "Total Pemasukan", formatRp(totalIncome), fontBold, fontIncome);
        addSummaryRow(summaryTable, "Total Pengeluaran", formatRp(totalExpense), fontBold, fontExpense);
        addSummaryRow(summaryTable, "Selisih Bersih", formatRp(totalIncome.subtract(totalExpense)), fontBold, fontBold);
        addSummaryRow(summaryTable, "Jumlah Transaksi", String.valueOf(transactions.size()), fontBold, fontBold);
        document.add(summaryTable);

        // Saldo Dompet
        Paragraph walletTitle = new Paragraph("Saldo Dompet", fontSubjudul);
        walletTitle.setSpacingAfter(10);
        document.add(walletTitle);

        PdfPTable walletTable = new PdfPTable(2);
        walletTable.setWidthPercentage(100);
        walletTable.setSpacingAfter(20);

        PdfPCell wh1 = new PdfPCell(new Phrase("Nama Dompet", fontHeader));
        PdfPCell wh2 = new PdfPCell(new Phrase("Saldo", fontHeader));
        wh1.setBackgroundColor(new BaseColor(29, 158, 117));
        wh2.setBackgroundColor(new BaseColor(29, 158, 117));
        wh1.setPadding(8);
        wh2.setPadding(8);
        walletTable.addCell(wh1);
        walletTable.addCell(wh2);

        for (Wallet w : wallets) {
            PdfPCell c1 = new PdfPCell(new Phrase(w.getNamaWallet(), fontNormal));
            PdfPCell c2 = new PdfPCell(new Phrase(formatRp(w.getSaldo()), fontNormal));
            c1.setPadding(6);
            c2.setPadding(6);
            walletTable.addCell(c1);
            walletTable.addCell(c2);
        }
        document.add(walletTable);

        // Detail Transaksi
        Paragraph txTitle = new Paragraph("Detail Transaksi", fontSubjudul);
        txTitle.setSpacingAfter(10);
        document.add(txTitle);

        PdfPTable txTable = new PdfPTable(4);
        txTable.setWidthPercentage(100);
        txTable.setWidths(new float[]{3f, 2f, 1.5f, 2.5f});

        String[] headers = {"Keterangan", "Tanggal", "Tipe", "Nominal"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, fontHeader));
            cell.setBackgroundColor(new BaseColor(29, 158, 117));
            cell.setPadding(8);
            txTable.addCell(cell);
        }

        DateTimeFormatter tglFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Transaction t : transactions) {
            boolean isIncome = t.getTipe() == Transaction.TipeTransaksi.INCOME;

            PdfPCell c1 = new PdfPCell(new Phrase(t.getKeterangan() != null ? t.getKeterangan() : "-", fontNormal));
            PdfPCell c2 = new PdfPCell(new Phrase(t.getTanggal() != null ? t.getTanggal().format(tglFormatter) : "-", fontNormal));
            PdfPCell c3 = new PdfPCell(new Phrase(isIncome ? "Pemasukan" : "Pengeluaran", isIncome ? fontIncome : fontExpense));
            PdfPCell c4 = new PdfPCell(new Phrase((isIncome ? "+" : "-") + formatRp(t.getNominal()), isIncome ? fontIncome : fontExpense));

            c1.setPadding(6);
            c2.setPadding(6);
            c3.setPadding(6);
            c4.setPadding(6);

            txTable.addCell(c1);
            txTable.addCell(c2);
            txTable.addCell(c3);
            txTable.addCell(c4);
        }
        document.add(txTable);

        // Footer
        document.add(Chunk.NEWLINE);
        document.add(new Chunk(line));
        Paragraph footer = new Paragraph(
                "Digenerate otomatis oleh SmartCashFlow AI | " +
                        LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))),
                fontNormal);
        footer.setAlignment(Element.ALIGN_CENTER);
        footer.setSpacingBefore(10);
        document.add(footer);

        document.close();
        return baos.toByteArray();
    }

    private void addSummaryRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        PdfPCell c2 = new PdfPCell(new Phrase(value, valueFont));
        c1.setPadding(6);
        c2.setPadding(6);
        table.addCell(c1);
        table.addCell(c2);
    }

    private String formatRp(BigDecimal amount) {
        if (amount == null) return "Rp 0";
        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
        return "Rp " + nf.format(amount);
    }
}