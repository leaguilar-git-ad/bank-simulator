package com.leandro.learning.bank.entities;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record CreateBankRequest(@NotBlank @Size(max=100) String reference, @NotNull @Positive @Digits(integer=17,fraction=2) BigDecimal amount, @NotBlank @Pattern(regexp="[A-Z]{3}") String currency) {}
