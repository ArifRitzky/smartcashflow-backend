package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import com.smartcashflow.opp.repository.TransactionRepository;
import com.smartcashflow.opp.repository.UserRepository;
import com.smartcashflow.opp.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final AllocationEngineService allocationEngineService;

    /**
     * Validates and saves a transaction. If it is INCOME, runs the allocation engine
     * in the same database transaction, so a failed allocation rolls back the save.
     * The user is reloaded from the database: the request body only carries the user id,
     * and the engine needs the full user (e.g. its default wallet).
     */
    @Transactional
    public Transaction createTransaction(Transaction transaction) {
        validate(transaction);

        User user = userRepository.findById(transaction.getUser().getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        transaction.setUser(user);

        if (transaction.getTipe() == Transaction.TipeTransaksi.EXPENSE) {
            deductFromWallet(user, transaction);
        }

        Transaction saved = transactionRepository.save(transaction);

        if (saved.getTipe() == Transaction.TipeTransaksi.INCOME) {
            allocationEngineService.executeAllocation(user, saved);
        }
        return saved;
    }

    /**
     * Deducts an EXPENSE from the wallet named in the request, or from the user's default
     * wallet when none is named. The wallet must belong to the user, be active, and hold
     * enough balance: like the allocation engine, no partial deduction is ever made.
     */
    private void deductFromWallet(User user, Transaction transaction) {
        Wallet wallet;
        if (transaction.getWallet() != null && transaction.getWallet().getWalletId() != null) {
            wallet = walletRepository.findById(transaction.getWallet().getWalletId())
                    .orElseThrow(() -> new IllegalArgumentException("Wallet tidak ditemukan"));
        } else if (user.getDefaultWallet() != null) {
            wallet = user.getDefaultWallet();
        } else {
            throw new IllegalArgumentException("wallet.walletId wajib diisi untuk EXPENSE (user belum punya default wallet)");
        }

        if (wallet.getUser() == null || !user.getUserId().equals(wallet.getUser().getUserId())) {
            throw new IllegalArgumentException("Wallet bukan milik user ini");
        }
        if (!Boolean.TRUE.equals(wallet.getIsActive())) {
            throw new IllegalArgumentException("Wallet sudah tidak aktif");
        }
        BigDecimal saldo = wallet.getSaldo() == null ? BigDecimal.ZERO : wallet.getSaldo();
        if (saldo.compareTo(transaction.getNominal()) < 0) {
            throw new IllegalArgumentException("Saldo wallet tidak cukup");
        }

        wallet.setSaldo(saldo.subtract(transaction.getNominal()));
        walletRepository.save(wallet);
        transaction.setWallet(wallet);
    }

    private void validate(Transaction t) {
        if (t == null) {
            throw new IllegalArgumentException("Body transaksi wajib diisi");
        }
        if (t.getUser() == null || t.getUser().getUserId() == null) {
            throw new IllegalArgumentException("user.userId wajib diisi");
        }
        if (t.getNominal() == null || t.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("nominal harus lebih dari 0");
        }
        if (t.getTipe() == null) {
            throw new IllegalArgumentException("tipe wajib diisi (INCOME atau EXPENSE)");
        }
    }

    public List<Transaction> getTransactionsByUser(User user) {
        return transactionRepository.findByUser(user);
    }

    public List<Transaction> getTransactionsByDateRange(User user, LocalDate start, LocalDate end) {
        return transactionRepository.findByUserAndTanggalBetween(user, start, end);
    }

    public List<Transaction> getIncomeTransactions(User user) {
        return transactionRepository.findByUserAndTipe(user, Transaction.TipeTransaksi.INCOME);
    }

    public List<Transaction> getExpenseTransactions(User user) {
        return transactionRepository.findByUserAndTipe(user, Transaction.TipeTransaksi.EXPENSE);
    }

    public Optional<Transaction> findById(UUID transactionId) {
        return transactionRepository.findById(transactionId);
    }
}
