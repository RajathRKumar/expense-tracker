package com.mycompany.expensetracker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@Controller
public class CategoryController {

    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private UserRepository userRepository;

    @GetMapping("/categories")
    public String viewCategories(Model model, Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        List<Category> categories = categoryRepository.findByUser(user);
        model.addAttribute("categories", categories);
        model.addAttribute("category", new Category());
        return "categories";
    }

    @PostMapping("/categories/add")
    public String addCategory(@ModelAttribute Category category, Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        category.setUser(user);
        categoryRepository.save(category);
        return "redirect:/categories";
    }

    @GetMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, Principal principal) {
        Category category = categoryRepository.findById(id).orElse(null);
        if (category != null) {
            User user = userRepository.findByUsername(principal.getName());
            if (category.getUser().getUserId().equals(user.getUserId())) {
                categoryRepository.delete(category);
            }
        }
        return "redirect:/categories";
    }
}
