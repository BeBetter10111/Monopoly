package com.monopoly.room;

public class RoomNotFoundException extends RuntimeException {
    public RoomNotFoundException(String roomId) {
        super("Room " + roomId + " does not exist (it may have expired).");
    }
}
