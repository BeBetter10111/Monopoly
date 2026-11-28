package com.monopoly.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(@NotBlank @Size(max = ChatRequest.MAX_LENGTH) String text) {
    public static final int MAX_LENGTH = 200;
}
