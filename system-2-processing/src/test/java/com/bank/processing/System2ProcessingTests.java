package com.bank.processing;

import com.bank.processing.model.CardAccount;
import com.bank.processing.repository.CardAccountRepository;
import com.bank.processing.security.CardEncryptionUtil;
import com.bank.processing.security.PinHashUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class System2ProcessingTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CardAccountRepository cardAccountRepository;

    @Autowired
    private CardEncryptionUtil cardEncryptionUtil;

    @Test
    void testPinHashingAndCardEncryptionProtectSensitiveData() {
        String lookupHash = cardEncryptionUtil.hashForLookup("4111111111111111");
        CardAccount aliceCard = cardAccountRepository.findByCardLookupHash(lookupHash).orElseThrow();

        // PIN is stored as a 64-char SHA-256 hex digest, never plain text
        assertThat(aliceCard.getPinHash()).isEqualTo(PinHashUtil.sha256("1234"));
        assertThat(aliceCard.getPinHash()).isNotEqualTo("1234");
        assertThat(aliceCard.getPinHash()).hasSize(64);

        // Card number is encrypted at rest and decrypts back cleanly
        assertThat(aliceCard.getEncryptedCardNumber()).doesNotContain("4111111111111111");
        assertThat(cardEncryptionUtil.decrypt(aliceCard.getEncryptedCardNumber())).isEqualTo("4111111111111111");
    }

    @Test
    void testSuccessfulWithdrawalWithValidCardAndPin() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "card_number", "4111111111111111",
                "pin", "1234",
                "amount", new BigDecimal("150.00"),
                "type", "withdraw"
        ));

        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.type").value("withdraw"))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.balance").value(850.00));
    }

    @Test
    void testSuccessfulTopupWithValidCardAndPin() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "card_number", "4222222222222222",
                "pin", "5678",
                "amount", new BigDecimal("100.00"),
                "type", "topup"
        ));

        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.type").value("topup"))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.balance").value(350.00));
    }

    @Test
    void testInvalidCardNumberReturnsNotFound() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "card_number", "4999999999999999",
                "pin", "1234",
                "amount", new BigDecimal("50.00"),
                "type", "withdraw"
        ));

        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value("Card not found"));
    }

    @Test
    void testInvalidPinReturnsUnauthorized() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "card_number", "4111111111111111",
                "pin", "9999",
                "amount", new BigDecimal("50.00"),
                "type", "withdraw"
        ));

        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value("Invalid PIN"))
                .andExpect(jsonPath("$.balance").doesNotExist());
    }

    @Test
    void testInsufficientBalanceReturnsBadRequest() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "card_number", "4222222222222222",
                "pin", "5678",
                "amount", new BigDecimal("9999.00"),
                "type", "withdraw"
        ));

        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value("Insufficient balance"));
    }

    @Test
    void testValidationRejectsMissingAndInvalidFields() throws Exception {
        // Missing card_number
        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // Zero amount
        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":0,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // Negative amount
        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":-20,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // Invalid transaction type
        mockMvc.perform(post("/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":20,\"type\":\"transfer\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("Invalid transaction type")));
    }

    @Test
    void testCustomerCanViewBalanceAndOnlyOwnTransactions() throws Exception {
        mockMvc.perform(get("/balance").with(httpBasic("alice", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        mockMvc.perform(get("/transactions").with(httpBasic("alice", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].customerUsername", everyItem(is("alice"))));
    }

    @Test
    void testCustomerCannotAccessSuperAdminApis() throws Exception {
        mockMvc.perform(get("/admin/transactions").with(httpBasic("alice", "password123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard").with(httpBasic("alice", "password123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void testSuperAdminCanViewAllTransactionsAndDashboard() throws Exception {
        mockMvc.perform(get("/admin/transactions").with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].customerUsername", hasItems("alice", "bob")));

        mockMvc.perform(get("/admin/dashboard").with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTransactions").value(3))
                .andExpect(jsonPath("$.successfulTransactions").value(2))
                .andExpect(jsonPath("$.failedTransactions").value(1));
    }

    @Test
    void testUnauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/balance")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/transactions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/transactions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isUnauthorized());
    }
}

