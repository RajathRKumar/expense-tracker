package com.mycompany.expensetracker;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUser(User user);

    Page<Transaction> findByUser(User user, Pageable pageable);

    Page<Transaction> findByUserAndTypeIgnoreCase(User user, String type, Pageable pageable);
}
