package com.ashutosh.banking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Audit trail for money movements, written to the "audit" logger.
 * Inside a transaction the entry is logged only after the commit succeeds, so a rolled-back
 * transfer never shows up as done.
 */
public final class AuditLog {

    private static final Logger log = LoggerFactory.getLogger("audit");

    private AuditLog() {
    }

    public static void record(String message, Object... args) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    log.info(message, args);
                }
            });
        } else {
            log.info(message, args);
        }
    }
}
