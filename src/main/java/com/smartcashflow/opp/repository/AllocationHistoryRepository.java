package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.AllocationHistory;
import com.smartcashflow.opp.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface AllocationHistoryRepository extends JpaRepository<AllocationHistory, UUID> {
    List<AllocationHistory> findByTransaction(Transaction transaction);
}