package com.saiteja.operations.server;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ServerUpdateRequest(
    @NotBlank @Size(max = 100)
    @Pattern(regexp = "[A-Za-z0-9](?:[A-Za-z0-9.-]{0,98}[A-Za-z0-9])?") String hostname,
    @NotBlank @Size(max = 45) String ipAddress,
    @NotNull ServerEnvironment environment,
    @NotBlank @Size(max = 50) String operatingSystem,
    @NotBlank @Size(max = 30) String region,
    @NotNull @Positive Short cpuCores,
    @NotNull @Positive Short memoryGb,
    @NotNull @Positive Integer ownerEmployeeNumber,
    @NotBlank @Pattern(regexp = "d[0-9]{3}") String departmentNumber,
    @PastOrPresent Instant lastSeenAt,
    @NotNull @PositiveOrZero Long version
) {
}
