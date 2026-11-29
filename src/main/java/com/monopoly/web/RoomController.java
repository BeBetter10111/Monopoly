package com.monopoly.web;

import com.monopoly.account.AuthService;
import com.monopoly.account.UserAccount;
import com.monopoly.room.RoomService;
import com.monopoly.web.dto.ActionRequest;
import com.monopoly.web.dto.ChatRequest;
import com.monopoly.web.dto.CreateRoomRequest;
import com.monopoly.web.dto.JoinResponse;
import com.monopoly.web.dto.JoinRoomRequest;
import com.monopoly.web.dto.RoomView;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API. Requests that act as a player must send the X-Player-Secret header
 * received when creating / joining the room. Live updates are pushed over STOMP on /topic/rooms/{id}.
 */
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    static final String SECRET_HEADER = "X-Player-Secret";

    private final RoomService rooms;
    private final AuthService auth;

    public RoomController(RoomService rooms, AuthService auth) {
        this.rooms = rooms;
        this.auth = auth;
    }

    /** Logged-in players are linked to their seat (statistics, rejoin from another device); guests are welcome too. */
    private UserAccount optionalUser(String authorization) {
        return auth.findUser(AuthService.tokenFromHeader(authorization)).orElse(null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JoinResponse create(@Valid @RequestBody CreateRoomRequest request,
                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return rooms.createRoom(request, optionalUser(authorization));
    }

    @GetMapping("/{roomId}")
    public RoomView get(@PathVariable String roomId) {
        return rooms.view(roomId);
    }

    @PostMapping("/{roomId}/join")
    public JoinResponse join(@PathVariable String roomId, @Valid @RequestBody JoinRoomRequest request,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return rooms.joinRoom(roomId, request, optionalUser(authorization));
    }

    @PostMapping("/{roomId}/rejoin")
    public JoinResponse rejoin(@PathVariable String roomId,
                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return rooms.rejoin(roomId, auth.requireUser(AuthService.tokenFromHeader(authorization)));
    }

    @PostMapping("/{roomId}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable String roomId, @RequestHeader(SECRET_HEADER) String secret) {
        rooms.leaveRoom(roomId, secret);
    }

    @PostMapping("/{roomId}/start")
    public RoomView start(@PathVariable String roomId, @RequestHeader(SECRET_HEADER) String secret) {
        return rooms.startGame(roomId, secret);
    }

    @PostMapping("/{roomId}/chat")
    public RoomView chat(@PathVariable String roomId,
                         @RequestHeader(SECRET_HEADER) String secret,
                         @Valid @RequestBody ChatRequest request) {
        return rooms.chat(roomId, secret, request.text());
    }

    @PostMapping("/{roomId}/actions")
    public RoomView act(@PathVariable String roomId,
                        @RequestHeader(SECRET_HEADER) String secret,
                        @Valid @RequestBody ActionRequest request) {
        return rooms.act(roomId, secret, request.toCommand());
    }
}
