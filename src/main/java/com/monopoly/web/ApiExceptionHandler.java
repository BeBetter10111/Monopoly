package com.monopoly.web;

import com.monopoly.account.UnauthorizedException;
import com.monopoly.controller.GameRuleException;
import com.monopoly.room.ForbiddenActionException;
import com.monopoly.room.RoomNotFoundException;
import com.monopoly.web.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(GameRuleException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse rule(GameRuleException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse unauthorized(UnauthorizedException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(RoomNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse notFound(RoomNotFoundException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler({ForbiddenActionException.class, MissingRequestHeaderException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse forbidden(Exception e) {
        String msg = e instanceof ForbiddenActionException ? e.getMessage() : "You are not a player in this room.";
        return new ErrorResponse(msg);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse badRequest(Exception e) {
        if (e instanceof MethodArgumentNotValidException m && m.getBindingResult().getFieldError() != null) {
            var fe = m.getBindingResult().getFieldError();
            return new ErrorResponse("Invalid " + fe.getField() + ": " + fe.getDefaultMessage());
        }
        return new ErrorResponse("Invalid request.");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse unexpected(Exception e) {
        log.error("Unexpected error", e);
        return new ErrorResponse("Something went wrong on the server.");
    }
}
