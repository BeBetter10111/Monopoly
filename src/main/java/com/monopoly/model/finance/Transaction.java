package com.monopoly.model.finance;

/**
 * One money movement. {@code from}/{@code to} are player names, or "Bank".
 */
public record Transaction(String from, String to, int amount, String reason) {
}
