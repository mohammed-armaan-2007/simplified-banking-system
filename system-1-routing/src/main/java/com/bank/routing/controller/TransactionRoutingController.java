package com.bank.routing.controller;

import com.bank.routing.dto.TransactionRequest;
import com.bank.routing.dto.TransactionResponse;
import com.bank.routing.service.TransactionRoutingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransactionRoutingController {

    private final TransactionRoutingService routingService;

    public TransactionRoutingController(TransactionRoutingService routingService) {
        this.routingService = routingService;
    }

    @PostMapping("/transaction")
    public ResponseEntity<TransactionResponse> submitTransaction(@Valid @RequestBody TransactionRequest request) {
        return routingService.routeTransaction(request);
    }
}

