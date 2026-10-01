package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.AllocationDeficit;
import com.smartcashflow.opp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface AllocationDeficitRepository extends JpaRepository<AllocationDeficit, UUID> {
    List<AllocationDeficit> findByUser(User user);
    List<AllocationDeficit> findByUserAndStatus(User user, AllocationDeficit.StatusDeficit status);
}