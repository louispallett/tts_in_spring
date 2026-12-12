package com.example.tts_in_spring.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class UserTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void defaultConstructor_initializesTournamentsList() {
        User user = new User();

        assertThat(user.getTournaments()).isNotNull();
        assertThat(user.getTournaments()).isEmpty();
    }

    @Test
    void defaultConstructor_setsSafeDefaults() {
        User user = new User();

        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.isReceivesEmails()).isTrue();
        assertThat(user.getTokenVersion()).isZero();
        assertThat(user.getDeletedAt()).isNull();
    }

    @Test
    void password_isWriteOnlyInJson() throws Exception {
        User user = new User();
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john@example.com");
        user.setPassword("secret");

        String json = objectMapper.writeValueAsString(user);

        assertThat(json).doesNotContain("password");

        String jsonWithPassword = """
                {
                  "firstName": "John",
                  "lastName": "Doe",
                  "email": "john@example.com",
                  "password": "secret"
                }
                """;

        User deserialized = objectMapper.readValue(jsonWithPassword, User.class);
        assertThat(deserialized.getPassword()).isEqualTo("secret");
    }
}
