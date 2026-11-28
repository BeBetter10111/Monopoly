package com.monopoly.web.dto;

import com.monopoly.controller.ActionType;
import com.monopoly.controller.GameCommand;
import com.monopoly.model.trap.TrapType;
import jakarta.validation.constraints.NotNull;

public record ActionRequest(@NotNull ActionType type, Integer tileIndex, String targetPlayerId,
                            Boolean forward, TrapType trapType) {

    public GameCommand toCommand() {
        return new GameCommand(type, tileIndex, targetPlayerId, forward, trapType);
    }
}
