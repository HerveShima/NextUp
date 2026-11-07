package edu.augustana.nextup.controller;

import com.mongodb.MongoException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.MongoTransactionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> requestRejected(ResponseStatusException exception) {
        String message = exception.getReason() == null ? "This request could not be completed." : exception.getReason();
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, String>> concurrentUpdate(OptimisticLockingFailureException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "This changed at the same time as another request. Please refresh and try again."));
    }

    @ExceptionHandler(MongoTransactionException.class)
    public ResponseEntity<Map<String, String>> concurrentTransaction(MongoTransactionException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "Another request updated this court or game at the same time. Refresh and retry."));
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ResponseEntity<Map<String, String>> transactionCommitConflict(TransactionSystemException exception) {
        Throwable cause = exception.getMostSpecificCause();
        if (cause instanceof MongoException mongo && (mongo.hasErrorLabel("TransientTransactionError")
                || mongo.hasErrorLabel("UnknownTransactionCommitResult") || mongo.getCode() == 112)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Another request updated this court or game at the same time. Refresh and retry."));
        }
        throw exception;
    }
}
