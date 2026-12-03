package org.example.novyru.RepositoryTests;

import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_repository_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class UserRepositoryIntegrationTest {

    private static final String EMAIL = "alex@example.test";

    @Autowired
    private IUserRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void deleteTestUser() {
        jdbcTemplate.update("DELETE FROM users WHERE email = ?", EMAIL);
    }

    @Test
    void savesUserAndFindsItByEmail() {
        User user = new User(0, "Alex", EMAIL, "test-password-hash");

        assertTrue(repository.save(user));

        User savedUser = repository.findByEmail(EMAIL).orElseThrow();
        assertTrue(savedUser.getId() > 0);
        assertEquals(user.getName(), savedUser.getName());
        assertEquals(user.getEmail(), savedUser.getEmail());
        assertEquals(user.getPasswordHash(), savedUser.getPasswordHash());
    }

    @Test
    void returnsEmptyForUnknownEmail() {
        assertTrue(repository.save(new User(0, "Alex", EMAIL, "test-password-hash")));

        assertTrue(repository.findByEmail("missing@example.test").isEmpty());
    }
}