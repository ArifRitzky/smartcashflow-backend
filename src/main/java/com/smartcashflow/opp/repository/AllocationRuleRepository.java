package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.AllocationRule;
import com.smartcashflow.opp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface AllocationRuleRepository extends JpaRepository<AllocationRule, UUID> {
    List<AllocationRule> findByUserAndParentRuleIsNullAndIsActiveTrueOrderByUrutanAsc(User user);
    List<AllocationRule> findByParentRuleAndIsActiveTrueOrderByUrutanAsc(AllocationRule parentRule);
}