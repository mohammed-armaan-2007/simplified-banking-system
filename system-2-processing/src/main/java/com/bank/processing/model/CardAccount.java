package com.bank.processing.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "card_accounts")
public class CardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private BankUser user;

    @Column(nullable = false, unique = true, length = 64)
    private String cardLookupHash;

    @Column(nullable = false, length = 512)
    private String encryptedCardNumber;

    @Column(nullable = false, length = 32)
    private String maskedCardNumber;

    @Column(nullable = false, length = 64)
    private String pinHash;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    public CardAccount() {
    }

    public CardAccount(
            BankUser user,
            String cardLookupHash,
            String encryptedCardNumber,
            String maskedCardNumber,
            String pinHash,
            BigDecimal balance) {
        this.user = user;
        this.cardLookupHash = cardLookupHash;
        this.encryptedCardNumber = encryptedCardNumber;
        this.maskedCardNumber = maskedCardNumber;
        this.pinHash = pinHash;
        this.balance = balance;
        this.status = "ACTIVE";
    }

    public Long getId() {
        return id;
    }

    public BankUser getUser() {
        return user;
    }

    public void setUser(BankUser user) {
        this.user = user;
    }

    public String getCardLookupHash() {
        return cardLookupHash;
    }

    public void setCardLookupHash(String cardLookupHash) {
        this.cardLookupHash = cardLookupHash;
    }

    public String getEncryptedCardNumber() {
        return encryptedCardNumber;
    }

    public void setEncryptedCardNumber(String encryptedCardNumber) {
        this.encryptedCardNumber = encryptedCardNumber;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public void setMaskedCardNumber(String maskedCardNumber) {
        this.maskedCardNumber = maskedCardNumber;
    }

    public String getPinHash() {
        return pinHash;
    }

    public void setPinHash(String pinHash) {
        this.pinHash = pinHash;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

