package com.smartcashflow.opp.controller;

import com.smartcashflow.opp.model.Category;
import com.smartcashflow.opp.service.CategoryService;
import com.smartcashflow.opp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final UserService userService;

    @PostMapping
    public ResponseEntity<Category> createCategory(@RequestBody Category category) {
        return ResponseEntity.ok(categoryService.createCategory(category));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Category>> getCategoriesForUser(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(categoryService.getCategoriesForUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }
}