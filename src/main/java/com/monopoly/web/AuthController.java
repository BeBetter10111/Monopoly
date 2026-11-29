package com.monopoly.web;

import com.monopoly.account.AuthService;
import com.monopoly.account.UserAccount;
import com.monopoly.web.dto.AuthRequests;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthRequests.AuthResponse signUp(@Valid @RequestBody AuthRequests.SignUp request) {
        AuthService.Session s = auth.signUp(request.username(), request.password(), request.displayName());
        return new AuthRequests.AuthResponse(s.token(), toView(s.user()));
    }

    @PostMapping("/login")
    public AuthRequests.AuthResponse logIn(@Valid @RequestBody AuthRequests.LogIn request) {
        AuthService.Session s = auth.logIn(request.username(), request.password());
        return new AuthRequests.AuthResponse(s.token(), toView(s.user()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logOut(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        auth.logOut(AuthService.tokenFromHeader(authorization));
    }

    @GetMapping("/me")
    public AuthRequests.UserView me(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return toView(auth.requireUser(AuthService.tokenFromHeader(authorization)));
    }

    static AuthRequests.UserView toView(UserAccount u) {
        return new AuthRequests.UserView(u.getId(), u.getUsername(), u.getDisplayName(), u.getGamesPlayed(), u.getWins());
    }
}
