package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.service.TransactionService;
import com.smartcashflow.opp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final UserService userService;

    // Endpoint utama — validasi, simpan transaksi, dan jalankan mesin alokasi jika INCOME
    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@RequestBody Transaction transaction) {
        return ResponseEntity.ok(transactionService.createTransaction(transaction));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Transaction>> getTransactions(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTransactionsByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/range")
    public ResponseEntity<List<Transaction>> getTransactionsByRange(
            @PathVariable UUID userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(
                        transactionService.getTransactionsByDateRange(user, start, end)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/income")
    public ResponseEntity<List<Transaction>> getIncomeTransactions(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getIncomeTransactions(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/expense")
    public ResponseEntity<List<Transaction>> getExpenseTransactions(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getExpenseTransactions(user)))
                .orElse(ResponseEntity.notFound().build());
    }
}