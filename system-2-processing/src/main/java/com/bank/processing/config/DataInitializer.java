package com.bank.processing.config;

import com.bank.processing.model.*;
import com.bank.processing.repository.BankUserRepository;
import com.bank.processing.repository.CardAccountRepository;
import com.bank.processing.repository.TransactionRecordRepository;
import com.bank.processing.security.CardEncryptionUtil;
import com.bank.processing.security.PinHashUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Seeds fictional demo users, cards (with SHA-256 PIN hashes and AES-256-GCM encrypted PANs),
 * and sample historical transactions on startup.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final BankUserRepository bankUserRepository;
    private final CardAccountRepository cardAccountRepository;
    private final TransactionRecordRepository transactionRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final CardEncryptionUtil cardEncryptionUtil;

    public DataInitializer(
            BankUserRepository bankUserRepository,
            CardAccountRepository cardAccountRepository,
            TransactionRecordRepository transactionRecordRepository,
            PasswordEncoder passwordEncoder,
            CardEncryptionUtil cardEncryptionUtil) {
        this.bankUserRepository = bankUserRepository;
        this.cardAccountRepository = cardAccountRepository;
        this.transactionRecordRepository = transactionRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.cardEncryptionUtil = cardEncryptionUtil;
    }

    @Override
    public void run(String... args) {
        if (bankUserRepository.count() > 0) {
            return;
        }

        BankUser alice = bankUserRepository.save(new BankUser(
                "alice",
                passwordEncoder.encode("password123"),
                "Alice Johnson",
                UserRole.CUSTOMER
        ));

        BankUser bob = bankUserRepository.save(new BankUser(
                "bob",
                passwordEncoder.encode("password123"),
                "Bob Smith",
                UserRole.CUSTOMER
        ));

        bankUserRepository.save(new BankUser(
                "admin",
                passwordEncoder.encode("admin123"),
                "Super Admin",
                UserRole.SUPER_ADMIN
        ));

        CardAccount aliceCard = createCardAccount(alice, "4111111111111111", "1234", new BigDecimal("1000.00"));
        CardAccount bobCard = createCardAccount(bob, "4222222222222222", "5678", new BigDecimal("250.00"));

        seedSampleTransactions(aliceCard, bobCard);
        log.info("Initialized demo users (alice, bob, admin) and fictional sample card accounts.");
    }

    private CardAccount createCardAccount(BankUser user, String cardNumber, String rawPin, BigDecimal balance) {
        CardAccount card = new CardAccount(
                user,
                cardEncryptionUtil.hashForLookup(cardNumber),
                cardEncryptionUtil.encrypt(cardNumber),
                cardEncryptionUtil.mask(cardNumber),
                PinHashUtil.sha256(rawPin),
                balance
        );
        return cardAccountRepository.save(card);
    }

    private void seedSampleTransactions(CardAccount aliceCard, CardAccount bobCard) {
        Instant now = Instant.now();

        TransactionRecord t1 = new TransactionRecord();
        t1.setTransactionRef("TXN-SEED0001");
        t1.setCardAccount(aliceCard);
        t1.setCustomerUsername("alice");
        t1.setMaskedCardNumber(aliceCard.getMaskedCardNumber());
        t1.setType(TransactionType.TOPUP);
        t1.setAmount(new BigDecimal("500.00"));
        t1.setStatus(TransactionStatus.SUCCESS);
        t1.setBalanceAfter(new BigDecimal("1050.00"));
        t1.setCreatedAt(now.minus(3, ChronoUnit.HOURS));
        transactionRecordRepository.save(t1);

        TransactionRecord t2 = new TransactionRecord();
        t2.setTransactionRef("TXN-SEED0002");
        t2.setCardAccount(aliceCard);
        t2.setCustomerUsername("alice");
        t2.setMaskedCardNumber(aliceCard.getMaskedCardNumber());
        t2.setType(TransactionType.WITHDRAW);
        t2.setAmount(new BigDecimal("50.00"));
        t2.setStatus(TransactionStatus.SUCCESS);
        t2.setBalanceAfter(new BigDecimal("1000.00"));
        t2.setCreatedAt(now.minus(2, ChronoUnit.HOURS));
        transactionRecordRepository.save(t2);

        TransactionRecord t3 = new TransactionRecord();
        t3.setTransactionRef("TXN-SEED0003");
        t3.setCardAccount(bobCard);
        t3.setCustomerUsername("bob");
        t3.setMaskedCardNumber(bobCard.getMaskedCardNumber());
        t3.setType(TransactionType.WITHDRAW);
        t3.setAmount(new BigDecimal("400.00"));
        t3.setStatus(TransactionStatus.FAILED);
        t3.setFailureReason("Insufficient balance");
        t3.setBalanceAfter(new BigDecimal("250.00"));
        t3.setCreatedAt(now.minus(1, ChronoUnit.HOURS));
        transactionRecordRepository.save(t3);
    }
}

