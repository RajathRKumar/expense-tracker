package com.mycompany.expensetracker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model, Principal principal) {

        User user = userRepository.findByUsername(principal.getName());

        List<Transaction> transactions = transactionRepository.findByUser(user);

        if (startDate != null && endDate != null) {
            transactions = transactions.stream()
                    .filter(t -> !t.getTransactionDate().isBefore(startDate) && !t.getTransactionDate().isAfter(endDate))
                    .toList();
        }

        Map<YearMonth, Double> incomePerMonth = transactions.stream()
                .filter(t -> "income".equalsIgnoreCase(t.getType()))
                .collect(Collectors.groupingBy(
                        t -> YearMonth.from(t.getTransactionDate()),
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ));

        Map<YearMonth, Double> expensePerMonth = transactions.stream()
                .filter(t -> "expense".equalsIgnoreCase(t.getType()))
                .collect(Collectors.groupingBy(
                        t -> YearMonth.from(t.getTransactionDate()),
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ));

        List<String> labels = new ArrayList<>();
        List<Double> incomeData = new ArrayList<>();
        List<Double> expenseData = new ArrayList<>();

        YearMonth currentMonth = YearMonth.now();

        for (int i = 5; i >= 0; i--) {
            YearMonth month = currentMonth.minusMonths(i);
            labels.add(month.toString());
            incomeData.add(incomePerMonth.getOrDefault(month, 0.0));
            expenseData.add(expensePerMonth.getOrDefault(month, 0.0));
        }

        Map<String, Double> expenseByCategory = transactions.stream()
                .filter(t -> "expense".equalsIgnoreCase(t.getType()))
                .collect(Collectors.groupingBy(
                        t -> t.getCategory().getName(),
                        LinkedHashMap::new,
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ));

        List<String> categoryLabels = new ArrayList<>(expenseByCategory.keySet());
        List<Double> categoryData = new ArrayList<>(expenseByCategory.values());

        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("categoryData", categoryData);
        model.addAttribute("labels", labels);
        model.addAttribute("incomeData", incomeData);
        model.addAttribute("expenseData", expenseData);

        double totalIncome = incomeData.stream().mapToDouble(Double::doubleValue).sum();
        double totalExpense = expenseData.stream().mapToDouble(Double::doubleValue).sum();
        double balance = totalIncome - totalExpense;

        model.addAttribute("totalIncome", totalIncome);
        model.addAttribute("totalExpense", totalExpense);
        model.addAttribute("balance", balance);

        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        return "dashboard";
    }
}
