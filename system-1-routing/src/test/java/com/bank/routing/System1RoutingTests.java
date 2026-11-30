package com.bank.routing;

import com.bank.routing.client.HttpProcessingGatewayClient;
import com.bank.routing.dto.TransactionRequest;
import com.bank.routing.dto.TransactionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.web.client.match.MockRestRequestMatchers;

@SpringBootTest
@AutoConfigureMockMvc
class System1RoutingTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HttpProcessingGatewayClient gatewayClient;

    @Test
    void testUnsupportedCardRangeIsDeclinedWithoutCallingSystem2() throws Exception {
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "card_number": "5111111111111111",
                                  "pin": "1234",
                                  "amount": 50.00,
                                  "type": "withdraw"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("Unsupported card range")));

        verifyNoInteractions(gatewayClient);
    }

    @Test
    void testMissingRequiredFieldsAndInvalidAmountsAreRejected() throws Exception {
        // Missing card_number
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("card_number")));

        // Missing pin
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"amount\":50,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("pin")));

        // Missing amount
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("amount")));

        // Zero amount
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":0,\"type\":\"topup\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // Negative amount
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":-15,\"type\":\"withdraw\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // Invalid transaction type
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":25,\"type\":\"wire\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.message").value(containsString("Invalid transaction type")));

        verifyNoInteractions(gatewayClient);
    }

    @Test
    void testSupportedCardRoutesToSystem2AndReturnsProcessorResponse() throws Exception {
        TransactionResponse system2Reply = new TransactionResponse(
                "TXN-12345678",
                "SUCCESS",
                "Top-up processed successfully.",
                "topup",
                new BigDecimal("100.00"),
                "4111 **** **** 1111",
                new BigDecimal("1100.00"),
                Instant.now()
        );
        when(gatewayClient.forwardToProcessor(any(TransactionRequest.class)))
                .thenReturn(ResponseEntity.ok(system2Reply));

        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "card_number": "4111111111111111",
                                  "pin": "1234",
                                  "amount": 100.00,
                                  "type": "topup"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionRef").value("TXN-12345678"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.balance").value(1100.00));

        verify(gatewayClient, times(1)).forwardToProcessor(any(TransactionRequest.class));
    }

    @Test
    void testHttpGatewayClientSendsExactJsonPayloadToSystem2ProcessEndpoint() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        HttpProcessingGatewayClient client = new HttpProcessingGatewayClient(builder, "http://localhost:8082", mapper);

        server.expect(requestTo("http://localhost:8082/process"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(MockRestRequestMatchers.jsonPath("$.card_number").value("4111111111111111"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.pin").value("1234"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.amount").value(75.00))
                .andExpect(MockRestRequestMatchers.jsonPath("$.type").value("withdraw"))
                .andRespond(withSuccess("""
                        {
                          "transactionRef": "TXN-AAAABBBB",
                          "status": "SUCCESS",
                          "message": "Withdrawal processed successfully.",
                          "type": "withdraw",
                          "amount": 75.00,
                          "maskedCardNumber": "4111 **** **** 1111",
                          "balance": 925.00
                        }
                        """, MediaType.APPLICATION_JSON));

        ResponseEntity<TransactionResponse> response = client.forwardToProcessor(
                new TransactionRequest("4111111111111111", "1234", new BigDecimal("75.00"), "withdraw")
        );

        server.verify();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("SUCCESS");
        assertThat(response.getBody().balance()).isEqualByComparingTo("925.00");
    }

    @Test
    void testHttpGatewayClientPreservesSystem2ErrorStatusAndBody() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        HttpProcessingGatewayClient client = new HttpProcessingGatewayClient(builder, "http://localhost:8082", mapper);

        server.expect(requestTo("http://localhost:8082/process"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "transactionRef": "TXN-FAIL0001",
                                  "status": "FAILED",
                                  "message": "Invalid PIN",
                                  "type": "withdraw",
                                  "amount": 50.00,
                                  "maskedCardNumber": "4111 **** **** 1111"
                                }
                                """));

        ResponseEntity<TransactionResponse> response = client.forwardToProcessor(
                new TransactionRequest("4111111111111111", "9999", new BigDecimal("50.00"), "withdraw")
        );

        server.verify();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("FAILED");
        assertThat(response.getBody().message()).isEqualTo("Invalid PIN");
    }
}
