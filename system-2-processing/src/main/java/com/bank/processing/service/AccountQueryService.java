package com.bank.processing.service;

import com.bank.processing.dto.*;
import com.bank.processing.model.*;
import com.bank.processing.repository.BankUserRepository;
import com.bank.processing.repository.CardAccountRepository;
import com.bank.processing.repository.TransactionRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountQueryService {

    private final BankUserRepository bankUserRepository;
    private final CardAccountRepository cardAccountRepository;
    private final TransactionRecordRepository transactionRecordRepository;

    public AccountQueryService(
            BankUserRepository bankUserRepository,
            CardAccountRepository cardAccountRepository,
            TransactionRecordRepository transactionRecordRepository) {
        this.bankUserRepository = bankUserRepository;
        this.cardAccountRepository = cardAccountRepository;
        this.transactionRecordRepository = transactionRecordRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String username) {
        BankUser user = bankUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String maskedCard = cardAccountRepository.findByUserUsername(username)
                .map(CardAccount::getMaskedCardNumber)
                .orElse(null);

        return new UserProfileResponse(
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                maskedCard
        );
    }

    @Transactional(readOnly = true)
    public BalanceResponse getCustomerBalance(String username) {
        CardAccount account = cardAccountRepository.findByUserUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card account not found for user"));

        return new BalanceResponse(
                account.getUser().getUsername(),
                account.getUser().getFullName(),
                account.getMaskedCardNumber(),
                account.getBalance(),
                "USD"
        );
    }

    @Transactional(readOnly = true)
    public List<TransactionItemResponse> getCustomerTransactions(String username) {
        return transactionRecordRepository.findAllByCustomerUsernameOrderByCreatedAtDescIdDesc(username)
                .stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionItemResponse> getAllTransactionsForAdmin() {
        return transactionRecordRepository.findAllByOrderByCreatedAtDescIdDesc()
                .stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        List<TransactionRecord> all = transactionRecordRepository.findAll();

        long totalCount = all.size();
        long successCount = all.stream().filter(t -> t.getStatus() == TransactionStatus.SUCCESS).count();
        long failedCount = all.stream().filter(t -> t.getStatus() == TransactionStatus.FAILED).count();

        BigDecimal totalTopup = all.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.TOPUP)
                .map(TransactionRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalWithdraw = all.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.WITHDRAW)
                .map(TransactionRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAccountsBalance = cardAccountRepository.findAll().stream()
                .map(CardAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AdminDashboardResponse(
                totalCount,
                successCount,
                failedCount,
                totalTopup,
                totalWithdraw,
                totalTopup.add(totalWithdraw),
                totalAccountsBalance
        );
    }

    private TransactionItemResponse toItemResponse(TransactionRecord record) {
        return new TransactionItemResponse(
                record.getId(),
                record.getTransactionRef(),
                record.getCustomerUsername(),
                record.getMaskedCardNumber(),
                record.getType().name(),
                record.getAmount(),
                record.getStatus().name(),
                record.getFailureReason(),
                record.getBalanceAfter(),
                record.getCreatedAt()
        );
    }
}

