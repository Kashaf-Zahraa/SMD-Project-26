package com.example.skynie.models;

public class ChatMessage {
    public enum MessageType {
        USER, AI
    }

    public String message;
    public MessageType type;

    public ChatMessage(String message, MessageType type) {
        this.message = message;
        this.type = type;
    }
}