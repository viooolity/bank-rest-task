package com.example.bankrest.dto.card;

import com.example.bankrest.entity.CardStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardCreateRequest {

    @NotBlank(message = "Owner name is required")
    @Size(min = 1, max = 100, message = "Owner name must be between 1 and 100 characters")
    private String owner;

    @NotNull(message = "Expiry date is required")
    @FutureOrPresent(message = "Expiry date must be in the present or future")
    private LocalDate expiryDate;

    @NotNull(message = "Card status is required")
    private CardStatus status;

    @NotNull(message = "Balance is required")
    @DecimalMin(value = "0.00", message = "Balance must be non-negative")
    private BigDecimal balance;
}
