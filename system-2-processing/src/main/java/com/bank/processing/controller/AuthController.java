package com.bank.processing.controller;

import com.bank.processing.dto.UserProfileResponse;
import com.bank.processing.service.AccountQueryService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AccountQueryService accountQueryService;

    public AuthController(AccountQueryService accountQueryService) {
        this.accountQueryService = accountQueryService;
    }

    @GetMapping("/me")
    public UserProfileResponse getCurrentUser(Authentication authentication) {
        return accountQueryService.getProfile(authentication.getName());
    }
}

