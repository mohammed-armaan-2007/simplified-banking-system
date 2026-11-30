package com.bank.processing.service;

import com.bank.processing.dto.ProcessTransactionRequest;
import com.bank.processing.dto.ProcessTransactionResponse;
import com.bank.processing.model.CardAccount;
import com.bank.processing.model.TransactionRecord;
import com.bank.processing.model.TransactionStatus;
import com.bank.processing.model.TransactionType;
import com.bank.processing.repository.CardAccountRepository;
import com.bank.processing.repository.TransactionRecordRepository;
import com.bank.processing.security.CardEncryptionUtil;
import com.bank.processing.security.PinHashUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransactionProcessingService {

    private static final Logger log = LoggerFactory.getLogger(TransactionProcessingService.class);

    private final CardAccountRepository cardAccountRepository;
    private final TransactionRecordRepository transactionRecordRepository;
    private final CardEncryptionUtil cardEncryptionUtil;

    public TransactionProcessingService(
            CardAccountRepository cardAccountRepository,
            TransactionRecordRepository transactionRecordRepository,
            CardEncryptionUtil cardEncryptionUtil) {
        this.cardAccountRepository = cardAccountRepository;
        this.transactionRecordRepository = transactionRecordRepository;
        this.cardEncryptionUtil = cardEncryptionUtil;
    }

    public record ProcessingOutcome(HttpStatus httpStatus, ProcessTransactionResponse body) {
    }

    @Transactional
    public ProcessingOutcome process(ProcessTransactionRequest request) {
        TransactionType transactionType = parseType(request.getType());
        if (transactionType == null) {
            return new ProcessingOutcome(
                    HttpStatus.BAD_REQUEST,
                    new ProcessTransactionResponse(
                            null,
                            TransactionStatus.FAILED.name(),
                            "Invalid transaction type. Allowed values are 'withdraw' or 'topup'.",
                            request.getType(),
                            request.getAmount(),
                            cardEncryptionUtil.mask(request.getCardNumber()),
                            null,
                            Instant.now()
                    )
            );
        }

        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return new ProcessingOutcome(
                    HttpStatus.BAD_REQUEST,
                    new ProcessTransactionResponse(
                            null,
                            TransactionStatus.FAILED.name(),
                            "Transaction amount must be greater than zero.",
                            transactionType.name().toLowerCase(Locale.ROOT),
                            request.getAmount(),
                            cardEncryptionUtil.mask(request.getCardNumber()),
                            null,
                            Instant.now()
                    )
            );
        }

        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        String normalizedCard = cardEncryptionUtil.normalize(request.getCardNumber());
        String maskedCard = cardEncryptionUtil.mask(normalizedCard);
        String lookupHash = cardEncryptionUtil.hashForLookup(normalizedCard);
        String txRef = generateRef();
        Instant now = Instant.now();

        Optional<CardAccount> optionalAccount = cardAccountRepository.findByCardLookupHashForUpdate(lookupHash);
        if (optionalAccount.isEmpty()) {
            saveTransaction(txRef, null, null, maskedCard, transactionType, amount,
                    TransactionStatus.FAILED, "Card not found", null, now);
            log.info("Transaction {} FAILED for card {}: Card not found", txRef, maskedCard);
            return new ProcessingOutcome(
                    HttpStatus.NOT_FOUND,
                    new ProcessTransactionResponse(
                            txRef,
                            TransactionStatus.FAILED.name(),
                            "Card not found",
                            transactionType.name().toLowerCase(Locale.ROOT),
                            amount,
                            maskedCard,
                            null,
                            now
                    )
            );
        }

        CardAccount account = optionalAccount.get();
        String username = account.getUser().getUsername();

        if (!PinHashUtil.matches(request.getPin(), account.getPinHash())) {
            saveTransaction(txRef, account, username, account.getMaskedCardNumber(), transactionType, amount,
                    TransactionStatus.FAILED, "Invalid PIN", null, now);
            log.info("Transaction {} FAILED for card {}: Invalid PIN", txRef, account.getMaskedCardNumber());
            return new ProcessingOutcome(
                    HttpStatus.UNAUTHORIZED,
                    new ProcessTransactionResponse(
                            txRef,
                            TransactionStatus.FAILED.name(),
                            "Invalid PIN",
                            transactionType.name().toLowerCase(Locale.ROOT),
                            amount,
                            account.getMaskedCardNumber(),
                            null,
                            now
                    )
            );
        }

        if (transactionType == TransactionType.WITHDRAW && account.getBalance().compareTo(amount) < 0) {
            saveTransaction(txRef, account, username, account.getMaskedCardNumber(), transactionType, amount,
                    TransactionStatus.FAILED, "Insufficient balance", account.getBalance(), now);
            log.info("Transaction {} FAILED for card {}: Insufficient balance", txRef, account.getMaskedCardNumber());
            return new ProcessingOutcome(
                    HttpStatus.BAD_REQUEST,
                    new ProcessTransactionResponse(
                            txRef,
                            TransactionStatus.FAILED.name(),
                            "Insufficient balance",
                            transactionType.name().toLowerCase(Locale.ROOT),
                            amount,
                            account.getMaskedCardNumber(),
                            account.getBalance(),
                            now
                    )
            );
        }

        BigDecimal newBalance = (transactionType == TransactionType.WITHDRAW)
                ? account.getBalance().subtract(amount)
                : account.getBalance().add(amount);

        account.setBalance(newBalance);
        cardAccountRepository.save(account);

        saveTransaction(txRef, account, username, account.getMaskedCardNumber(), transactionType, amount,
                TransactionStatus.SUCCESS, null, newBalance, now);

        String successMsg = (transactionType == TransactionType.WITHDRAW)
                ? "Withdrawal processed successfully."
                : "Top-up processed successfully.";

        log.info("Transaction {} SUCCESS ({} {}) for card {}", txRef, transactionType, amount, account.getMaskedCardNumber());

        return new ProcessingOutcome(
                HttpStatus.OK,
                new ProcessTransactionResponse(
                        txRef,
                        TransactionStatus.SUCCESS.name(),
                        successMsg,
                        transactionType.name().toLowerCase(Locale.ROOT),
                        amount,
                        account.getMaskedCardNumber(),
                        newBalance,
                        now
                )
        );
    }

    private TransactionType parseType(String rawType) {
        if (rawType == null) {
            return null;
        }
        String normalized = rawType.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "withdraw" -> TransactionType.WITHDRAW;
            case "topup" -> TransactionType.TOPUP;
            default -> null;
        };
    }

    private void saveTransaction(
            String txRef,
            CardAccount account,
            String username,
            String maskedCard,
            TransactionType type,
            BigDecimal amount,
            TransactionStatus status,
            String failureReason,
            BigDecimal balanceAfter,
            Instant createdAt) {
        TransactionRecord record = new TransactionRecord();
        record.setTransactionRef(txRef);
        record.setCardAccount(account);
        record.setCustomerUsername(username);
        record.setMaskedCardNumber(maskedCard);
        record.setType(type);
        record.setAmount(amount);
        record.setStatus(status);
        record.setFailureReason(failureReason);
        record.setBalanceAfter(balanceAfter);
        record.setCreatedAt(createdAt);
        transactionRecordRepository.save(record);
    }

    private String generateRef() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }
}

