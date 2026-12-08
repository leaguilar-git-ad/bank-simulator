package com.leandro.learning.bank.entities;

import jakarta.validation.constraints.*;
public record SimulationRequest(@NotNull Scenario scenario, @Min(0) @Max(30000) long delayMs) {}
