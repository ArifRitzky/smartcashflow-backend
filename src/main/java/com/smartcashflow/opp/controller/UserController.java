package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.service.UserService;
import com.smartcashflow.opp.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        if (userService.emailExists(user.getEmail())) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(userService.saveUser(user));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<User> getUserById(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<User> getUserByEmail(@PathVariable String email) {
        return userService.findByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Wallet tujuan untuk sisa (residu) alokasi. Wallet harus milik user yang sama.
    @PatchMapping("/{userId}/default-wallet/{walletId}")
    public ResponseEntity<User> setDefaultWallet(@PathVariable UUID userId, @PathVariable UUID walletId) {
        Optional<User> user = userService.findById(userId);
        Optional<Wallet> wallet = walletService.findById(walletId);
        if (user.isEmpty() || wallet.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!wallet.get().getUser().getUserId().equals(userId)) {
            return ResponseEntity.badRequest().build();
        }
        user.get().setDefaultWallet(wallet.get());
        return ResponseEntity.ok(userService.saveUser(user.get()));
    }
}
