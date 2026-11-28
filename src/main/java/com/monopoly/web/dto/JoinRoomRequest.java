package com.monopoly.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JoinRoomRequest(
        @NotBlank @Size(max = 16) String playerName,
        @Min(0) @Max(4) int tokenIndex) {
}
