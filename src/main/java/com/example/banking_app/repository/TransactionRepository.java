package com.example.banking_app.repository;

import com.example.banking_app.entity.Transaction;
import com.example.banking_app.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByAccountIdOrderByTimestampDescIdDesc(Long accountId);

    Page<Transaction> findByAccountIdAndTimestampGreaterThanEqualAndTimestampLessThan(
            Long accountId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    Page<Transaction> findByAccountIdAndTypeAndTimestampGreaterThanEqualAndTimestampLessThan(
            Long accountId, TransactionType type, LocalDateTime from, LocalDateTime to, Pageable pageable);

    /** Sum of amounts for the given types in [from, to). Returns null when there are none. */
    @Query("select sum(t.amount) from Transaction t where t.account.id = :accountId "
            + "and t.type in :types and t.timestamp >= :from and t.timestamp < :to")
    BigDecimal sumAmount(@Param("accountId") Long accountId, @Param("types") Collection<TransactionType> types,
                         @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
