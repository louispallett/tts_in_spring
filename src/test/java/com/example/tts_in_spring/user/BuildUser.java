package com.example.tts_in_spring.user;

public class BuildUser {
    public static User buildUser() {
        User user = new User();
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john.doe@example.com");
        user.setPassword("secret");
        user.setReceivesEmails(false);
        return user;
    }
}
