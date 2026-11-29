package com.monopoly.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request / response bodies of /api/auth. */
public final class AuthRequests {

    private AuthRequests() {}

    public record SignUp(@NotBlank @Size(max = 20) String username,
                         @NotBlank @Size(max = 100) String password,
                         @Size(max = 16) String displayName) {
    }

    public record LogIn(@NotBlank @Size(max = 20) String username,
                        @NotBlank @Size(max = 100) String password) {
    }

    public record UserView(long id, String username, String displayName, int gamesPlayed, int wins) {
    }

    /** Keep {@code token} private: send it as "Authorization: Bearer &lt;token&gt;". */
    public record AuthResponse(String token, UserView user) {
    }
}
