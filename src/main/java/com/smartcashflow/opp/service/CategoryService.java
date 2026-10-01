package com.smartcashflow.opp.service;

import com.smartcashflow.opp.model.Category;
import com.smartcashflow.opp.model.User;
import com.smartcashflow.opp.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public Category createCategory(Category category) {
        return categoryRepository.save(category);
    }

    // Gabungkan kategori default sistem + kategori custom user
    public List<Category> getCategoriesForUser(User user) {
        List<Category> result = new ArrayList<>();
        result.addAll(categoryRepository.findByUserIsNull());   // default sistem
        result.addAll(categoryRepository.findByUser(user));     // custom user
        return result;
    }
}