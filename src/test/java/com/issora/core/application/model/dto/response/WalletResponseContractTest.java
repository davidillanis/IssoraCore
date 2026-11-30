package com.issora.core.application.model.dto.response;

import com.issora.core.infrastructure.mapper.MapperObject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletResponseContractTest {
    @Test
    void walletResponseKeepsAmountsStatusAndTimestampsInJson() {
        UUID id = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 1, 10, 15);
        LocalDateTime updatedAt = createdAt.plusHours(1);
        WalletResponsePortDTO response = new WalletResponsePortDTO(id,
                new BigDecimal("12.50"), new BigDecimal("10.25"), new BigDecimal("2.25"),
                "PEN", 3L, "ACTIVE", createdAt, updatedAt);

        String json = MapperObject.toJson(response);

        assertTrue(json.contains("\"id\":\"" + id + "\""));
        assertTrue(json.contains("\"balance\":12.50"));
        assertTrue(json.contains("\"availableBalance\":10.25"));
        assertTrue(json.contains("\"blockedBalance\":2.25"));
        assertTrue(json.contains("\"currency\":\"PEN\""));
        assertTrue(json.contains("\"version\":3"));
        assertTrue(json.contains("\"status\":\"ACTIVE\""));
        assertTrue(json.contains("\"createdAt\":\"2026-12-01T10:15:00\""));
        assertTrue(json.contains("\"updatedAt\":\"2026-12-01T11:15:00\""));
        assertEquals(response, MapperObject.fromJson(json, WalletResponsePortDTO.class));
    }

    @Test
    void transactionResponseKeepsAllPublishedFieldsInJson() {
        UUID id = UUID.randomUUID();
        WalletTransactionResponsePortDTO response = new WalletTransactionResponsePortDTO(
                id, new BigDecimal("-2.50"), new BigDecimal("12.50"), new BigDecimal("10.00"),
                "key-1", "adjustment", "ref-1", "manual", "DEBIT", "DONE",
                LocalDateTime.of(2026, 12, 1, 11, 15));

        String json = MapperObject.toJson(response);

        assertTrue(json.contains("\"id\":\"" + id + "\""));
        assertTrue(json.contains("\"amount\":-2.50"));
        assertTrue(json.contains("\"balanceBefore\":12.50"));
        assertTrue(json.contains("\"balanceAfter\":10.00"));
        assertTrue(json.contains("\"idempotencyKey\":\"key-1\""));
        assertTrue(json.contains("\"description\":\"adjustment\""));
        assertTrue(json.contains("\"externalReference\":\"ref-1\""));
        assertTrue(json.contains("\"paymentMethod\":\"manual\""));
        assertTrue(json.contains("\"type\":\"DEBIT\""));
        assertTrue(json.contains("\"status\":\"DONE\""));
        assertTrue(json.contains("\"createdAt\":\"2026-12-01T11:15:00\""));
        assertEquals(response, MapperObject.fromJson(json, WalletTransactionResponsePortDTO.class));
    }
}
