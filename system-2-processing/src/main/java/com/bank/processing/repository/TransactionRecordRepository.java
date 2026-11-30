package com.bank.processing.repository;

import com.bank.processing.model.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, Long> {

    List<TransactionRecord> findAllByCustomerUsernameOrderByCreatedAtDescIdDesc(String customerUsername);

    List<TransactionRecord> findAllByOrderByCreatedAtDescIdDesc();
}

