package com.example.banking_app.repository;

import com.example.banking_app.entity.TransferRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransferRecordRepository extends JpaRepository<TransferRecord, Long> {

    Optional<TransferRecord> findByUsernameAndIdempotencyKey(String username, String idempotencyKey);
}
