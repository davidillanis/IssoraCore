package com.issora.core.application.model.dto.request;

import com.issora.core.application.model.enums.EOsType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTest {
    private static final UUID SENDER = UUID.randomUUID();
    private static final UUID RECEIVER = UUID.randomUUID();
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private static <T> Set<String> invalidProperties(T request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void transferRequiresBothUsersAndPositiveAmount() {
        assertEquals(Set.of("userSenderId", "userReceiverId", "amount"),
                invalidProperties(new TransferRequestPortDTO(null, null, new BigDecimal("-1"), null)));
        assertEquals(Set.of("amount"),
                invalidProperties(new TransferRequestPortDTO(SENDER, RECEIVER, null, null)));
        assertEquals(Set.of("amount"),
                invalidProperties(new TransferRequestPortDTO(SENDER, RECEIVER, BigDecimal.ZERO, null)));
        assertTrue(invalidProperties(new TransferRequestPortDTO(SENDER, RECEIVER, new BigDecimal("0.01"), null))
                .isEmpty());
    }

    @Test
    void transferRejectsSameUserWithoutReportingDuplicateNullErrors() {
        assertEquals(Set.of("userReceiverId"),
                invalidProperties(new TransferRequestPortDTO(SENDER, SENDER, BigDecimal.ONE, null)));
        assertEquals(Set.of("userSenderId"),
                invalidProperties(new TransferRequestPortDTO(null, RECEIVER, BigDecimal.ONE, null)));
    }

    @Test
    void adjustmentRequiresUserNonZeroAmountAndIdempotencyKey() {
        assertEquals(Set.of("userId", "amount", "idempotencyKey"),
                invalidProperties(new WalletAdjustmentRequestPortDTO(null, BigDecimal.ZERO, null, "  ")));
        assertEquals(Set.of("amount"),
                invalidProperties(new WalletAdjustmentRequestPortDTO(SENDER, null, null, "key")));
        assertEquals(Set.of("idempotencyKey"),
                invalidProperties(new WalletAdjustmentRequestPortDTO(SENDER, BigDecimal.ONE, null, null)));
        assertTrue(invalidProperties(new WalletAdjustmentRequestPortDTO(SENDER, new BigDecimal("2.50"), null, "key"))
                .isEmpty());
        assertTrue(invalidProperties(new WalletAdjustmentRequestPortDTO(SENDER, new BigDecimal("-2.50"), null, "key"))
                .isEmpty());
    }

    @Test
    void notificationRequiresTokensWithContentAndMessage() {
        assertEquals(Set.of("tokens", "title", "body"),
                invalidProperties(new NotificationAnyRequestPortDTO(null, null, " ")));
        assertEquals(Set.of("tokens"),
                invalidProperties(new NotificationAnyRequestPortDTO(List.of(), "Title", "Body")));
        assertTrue(invalidProperties(new NotificationAnyRequestPortDTO(
                java.util.Arrays.asList("token", null, "  "), "Title", "Body"))
                .stream().anyMatch(path -> path.startsWith("tokens[")));
        assertTrue(invalidProperties(new NotificationAnyRequestPortDTO(List.of("token"), "Title", "Body"))
                .isEmpty());
    }

    @Test
    void userCreationRequiresNameAndWellFormedEmail() {
        assertEquals(Set.of("name", "email"),
                invalidProperties(new UserCreateRequestPortDTO(" ", null, null, null, null, null)));
        assertEquals(Set.of("email"),
                invalidProperties(new UserCreateRequestPortDTO("Name", null, null, "not-an-email", null, null)));
        assertTrue(invalidProperties(new UserCreateRequestPortDTO(
                "Name", null, null, "name@example.com", null, null)).isEmpty());
    }

    @Test
    void deviceRequiresIdAndOsButAllowsMissingModelAndToken() {
        assertEquals(Set.of("deviceId", "osType"),
                invalidProperties(new DeviceRequestPortDTO("  ", null, null, null)));
        assertTrue(invalidProperties(new DeviceRequestPortDTO("device", null, null, EOsType.WEB)).isEmpty());
        assertTrue(invalidProperties(new DeviceRequestPortDTO("device", null, null, EOsType.ANDROID)).isEmpty());
    }
}
