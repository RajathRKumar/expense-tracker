package com.mycompany.expensetracker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@Controller
public class TransactionController {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @GetMapping("/transactions")
    public String viewTransactions(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "type", required = false) String type,
            Principal principal,
            Model model) {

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

    // Keep existing add/edit/delete code here unchanged ...
    // ...
}
