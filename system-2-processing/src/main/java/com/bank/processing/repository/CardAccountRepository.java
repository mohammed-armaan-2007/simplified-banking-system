package com.bank.processing.repository;

import com.bank.processing.model.CardAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CardAccountRepository extends JpaRepository<CardAccount, Long> {

    Optional<CardAccount> findByCardLookupHash(String cardLookupHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CardAccount c JOIN FETCH c.user WHERE c.cardLookupHash = :hash")
    Optional<CardAccount> findByCardLookupHashForUpdate(@Param("hash") String hash);

    @Query("SELECT c FROM CardAccount c JOIN FETCH c.user u WHERE u.username = :username")
    Optional<CardAccount> findByUserUsername(@Param("username") String username);
}

