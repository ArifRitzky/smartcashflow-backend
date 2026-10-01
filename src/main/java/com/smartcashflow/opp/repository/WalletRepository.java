package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.model.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    List<Wallet> findByUser(User user);
    List<Wallet> findByUserAndIsActiveTrue(User user);
}