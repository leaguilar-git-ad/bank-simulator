package com.leandro.learning.bank.entities;

import java.math.BigDecimal;
public record BankPaymentResponse(String reference, String bankReference, String statusCode, BigDecimal amount, String currency, String message) {}
