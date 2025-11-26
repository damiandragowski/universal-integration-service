package com.fcp.universal.api.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record SearchRequestDto(
        @NotBlank String query,
        List<String> topics,
        @Min(1) @Max(500) Integer limit
) {
    public int resolveLimit() {
        return (limit == null) ? 50 : limit;
    }
}

