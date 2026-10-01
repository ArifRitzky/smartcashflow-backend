package com.smartcashflow.opp.repository;

import com.smartcashflow.opp.model.Category;
import com.smartcashflow.opp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByUserIsNull();
    List<Category> findByUser(User user);
}