package com.ashutosh.banking.repository;

import com.ashutosh.banking.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByOwnerUsernameOrderByIdAsc(String ownerUsername);
}
