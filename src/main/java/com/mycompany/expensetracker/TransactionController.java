package com.mycompany.expensetracker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@Controller
public class TransactionController {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @ModelAttribute("transactionForm")
    public Transaction transactionForm() {
        // New transaction instance for form binding
        return new Transaction();
    }

    @ModelAttribute("categories")
    public List<Category> categoryList(Principal principal) {
        // Return categories only for logged-in user
        User user = userRepository.findByUsername(principal.getName());
        return categoryRepository.findByUser(user);
    }

    @GetMapping("/transactions")
    public String viewTransactions(@RequestParam(value = "page", defaultValue = "0") int page,
                                   @RequestParam(value = "size", defaultValue = "10") int size,
                                   @RequestParam(value = "type", required = false) String type,
                                   Principal principal, Model model) {
        User user = userRepository.findByUsername(principal.getName());
        PageRequest pageable = PageRequest.of(page, size);
        Page<Transaction> transactionsPage;

        if (type != null && !type.isEmpty()) {
            transactionsPage = transactionRepository.findByUserAndTypeIgnoreCase(user, type, pageable);
        } else {
            transactionsPage = transactionRepository.findByUser(user, pageable);
        }

        model.addAttribute("transactionsPage", transactionsPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("type", type);

        return "transactions";
    }

    @PostMapping("/transactions/save")
    public String saveTransaction(@ModelAttribute("transactionForm") Transaction transaction, Principal principal, Model model) {
        User user = userRepository.findByUsername(principal.getName());
        transaction.setUser(user);

        if (transaction.getCategory() != null && transaction.getCategory().getCategoryId() != null) {
            // Set category entity fetched from DB
            categoryRepository.findById(transaction.getCategory().getCategoryId())
                .ifPresent(transaction::setCategory);
        } else {
            transaction.setCategory(null);
        }

        // Normalize type to lowercase & default "expense"
        if (transaction.getType() != null) {
            String t = transaction.getType().toLowerCase();
            if ("income".equals(t) || "expense".equals(t)) {
                transaction.setType(t);
            } else {
                transaction.setType("expense");
            }
        } else {
            transaction.setType("expense");
        }

        try {
            transactionRepository.save(transaction);
        } catch (Exception e) {
            // If saving fails, add error message and return with form data preserved
            model.addAttribute("errorMessage", "Error saving transaction: " + e.getMessage());
            return "transactions";
        }
        return "redirect:/transactions";
    }

    @GetMapping("/transactions/delete/{id}")
    public String deleteTransaction(@PathVariable("id") Long id, Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        transactionRepository.findById(id).ifPresent(txn -> {
            if (txn.getUser() != null && txn.getUser().getUserId().equals(user.getUserId())) {
                transactionRepository.delete(txn);
            }
        });
        return "redirect:/transactions";
    }
}
