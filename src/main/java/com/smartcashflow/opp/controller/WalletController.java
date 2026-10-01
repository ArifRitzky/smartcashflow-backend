package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.service.UserService;
import com.smartcashflow.opp.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final UserService userService;

    @PostMapping
    public ResponseEntity<Wallet> createWallet(@RequestBody Wallet wallet) {
        return ResponseEntity.ok(walletService.createWallet(wallet));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Wallet>> getActiveWallets(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(walletService.getActiveWalletsByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{walletId}")
    public ResponseEntity<Void> deactivateWallet(@PathVariable UUID walletId) {
        walletService.deactivateWallet(walletId);
        return ResponseEntity.ok().build();
    }
}