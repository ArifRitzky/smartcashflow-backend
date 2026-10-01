package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.Transaction;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    List<Transaction> findByUser(User user);
    List<Transaction> findByUserAndTanggalBetween(User user, LocalDate start, LocalDate end);
    List<Transaction> findByWallet(Wallet wallet);
    List<Transaction> findByUserAndTipe(User user, Transaction.TipeTransaksi tipe);
}