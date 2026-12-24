package com.example.tts_in_spring.exception;

public class EmailNotVerifiedException extends RuntimeException {
    public static final String CODE = "EMAIL_NOT_VERIFIED";

    public EmailNotVerifiedException() {
        super("Please confirm your email address before logging in.");
    }
}