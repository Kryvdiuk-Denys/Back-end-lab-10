package com.coworking.booking.idempotency;

import com.coworking.booking.BookingService;
import com.coworking.booking.dto.BookingDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class IdempotentBookingService {

    private static final int MAX_KEY_LENGTH = 255;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final BookingService bookingService;

    public IdempotentBookingService(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            BookingService bookingService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.bookingService = bookingService;
    }

    @Transactional
    public BookingDto create(String principal, String key, BookingDto request) {
        validate(principal, key);
        String requestHash = hashRequest(request);

        int inserted = jdbcTemplate.update(
                "INSERT INTO idempotency_request " +
                        "(principal_id, idempotency_key, request_hash, created_at) " +
                        "VALUES (?, ?, ?, CURRENT_TIMESTAMP) " +
                        "ON CONFLICT (principal_id, idempotency_key) DO NOTHING",
                principal,
                key,
                requestHash
        );

        if (inserted == 0) {
            return replay(principal, key, requestHash);
        }

        BookingDto created = bookingService.create(request);
        String responseBody = writeResponse(created);
        int updated = jdbcTemplate.update(
                "UPDATE idempotency_request " +
                        "SET response_status = ?, response_body = ? " +
                        "WHERE principal_id = ? AND idempotency_key = ?",
                201,
                responseBody,
                principal,
                key
        );
        if (updated != 1) {
            throw new IllegalStateException("Could not save the idempotent booking response");
        }
        return created;
    }

    private BookingDto replay(String principal, String key, String requestHash) {
        StoredResponse saved = jdbcTemplate.queryForObject(
                "SELECT request_hash, response_status, response_body " +
                        "FROM idempotency_request " +
                        "WHERE principal_id = ? AND idempotency_key = ?",
                (resultSet, rowNumber) -> new StoredResponse(
                        resultSet.getString("request_hash"),
                        (Integer) resultSet.getObject("response_status"),
                        resultSet.getString("response_body")
                ),
                principal,
                key
        );

        if (!MessageDigest.isEqual(
                requestHash.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                saved.requestHash().getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new IdempotencyKeyConflictException(
                    "This Idempotency-Key was already used with a different booking request"
            );
        }
        if (saved.responseStatus() == null || saved.responseBody() == null) {
            throw new IllegalStateException("The saved idempotent booking response is incomplete");
        }
        return readResponse(saved.responseBody());
    }

    private String hashRequest(BookingDto request) {
        try {
            byte[] serialized = objectMapper.writeValueAsBytes(request);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(serialized));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Booking request could not be encoded", exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private String writeResponse(BookingDto response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Booking response could not be saved", exception);
        }
    }

    private BookingDto readResponse(String response) {
        try {
            return objectMapper.readValue(response, BookingDto.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Saved booking response could not be read", exception);
        }
    }

    private void validate(String principal, String key) {
        if (principal == null || principal.isBlank()) {
            throw new IllegalArgumentException("Authenticated user is required for an idempotent request");
        }
        if (key == null || key.isBlank()) {
            throw new IdempotencyKeyInvalidException("Idempotency-Key must not be blank");
        }
        if (key.length() > MAX_KEY_LENGTH) {
            throw new IdempotencyKeyInvalidException(
                    "Idempotency-Key must be no longer than " + MAX_KEY_LENGTH + " characters"
            );
        }
    }

    private record StoredResponse(String requestHash, Integer responseStatus, String responseBody) {
    }
}
