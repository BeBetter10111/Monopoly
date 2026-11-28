package com.monopoly.web.dto;

import com.monopoly.model.GameDifficulty;
import com.monopoly.room.BotMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRoomRequest(
        @NotBlank @Size(max = 24) String roomName,
        @NotNull GameDifficulty difficulty,
        @Min(1) @Max(4) int humanPlayers,
        @NotNull BotMode botMode,
        @NotBlank @Size(max = 16) String playerName,
        @Min(0) @Max(4) int tokenIndex) {
}
