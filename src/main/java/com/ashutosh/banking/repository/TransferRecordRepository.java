package com.ashutosh.banking.repository;

import com.ashutosh.banking.entity.TransferRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransferRecordRepository extends JpaRepository<TransferRecord, Long> {

    Optional<TransferRecord> findByUsernameAndIdempotencyKey(String username, String idempotencyKey);
}
