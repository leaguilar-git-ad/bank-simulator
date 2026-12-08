package com.leandro.learning.bank.entities;

import java.math.BigDecimal;
public record BankTransactionView(String reference, String bankReference, BigDecimal amount, String currency, BankStatus status, boolean debited, int debitCount, Scenario scenario, long delayMs) {}
