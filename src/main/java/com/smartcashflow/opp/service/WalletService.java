package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    public Wallet createWallet(Wallet wallet) {
        return walletRepository.save(wallet);
    }

    public List<Wallet> getActiveWalletsByUser(User user) {
        return walletRepository.findByUserAndIsActiveTrue(user);
    }

    public List<Wallet> getAllWalletsByUser(User user) {
        return walletRepository.findByUser(user);
    }

    public Optional<Wallet> findById(UUID walletId) {
        return walletRepository.findById(walletId);
    }

    // Soft delete — tidak hapus permanen
    public void deactivateWallet(UUID walletId) {
        walletRepository.findById(walletId).ifPresent(wallet -> {
            wallet.setIsActive(false);
            walletRepository.save(wallet);
        });
    }
}