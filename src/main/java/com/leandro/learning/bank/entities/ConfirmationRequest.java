package com.leandro.learning.bank.entities;

import jakarta.validation.constraints.NotNull;
public record ConfirmationRequest(@NotNull BankStatus status) {}
