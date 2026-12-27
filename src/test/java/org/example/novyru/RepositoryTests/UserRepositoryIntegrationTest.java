package org.example.novyru.RepositoryTests;

import jakarta.persistence.EntityManager;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.User;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.example.novyru.Infrastructure.Mappers.UserMapper;
import org.example.novyru.Infrastructure.Repositories.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_repository_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserRepositoryIntegrationTest {

    private static final String EMAIL = "alex@example.test";
    private final User user = new User(0, "Alex", EMAIL, "test-password-hash");

    @Autowired
    private IUserRepository repository;

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private UserMapper userMapper;

    // Keep each save in its own transaction so a duplicate can roll back independently.
    @AfterEach
    void deleteTestUser() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var cb = em.getCriteriaBuilder();
            var delete = cb.createCriteriaDelete(UserEntity.class);
            var root = delete.from(UserEntity.class);
            delete.where(cb.equal(root.get("email"), EMAIL));
            em.createQuery(delete).executeUpdate();
        });
    }

    @Test
    @Order(1)
    void savesUserAndFindsItByEmail() {
        assertTrue(repository.save(user));

        User saved = repository.findByEmail(EMAIL).orElseThrow();

        assertTrue(saved.getId() > 0);
        assertEquals(user.getName(), saved.getName());
        assertEquals(user.getEmail(), saved.getEmail());
        assertEquals(user.getPasswordHash(), saved.getPasswordHash());
    }

    @Test
    @Order(2)
    void findsExistingUserById() {
        assertTrue(repository.save(user));
        int id = repository.findByEmail(EMAIL).orElseThrow().getId();

        User saved = repository.findById(id).orElseThrow();

        assertEquals(id, saved.getId());
        assertEquals(user.getName(), saved.getName());
        assertEquals(EMAIL, saved.getEmail());
        assertEquals(user.getPasswordHash(), saved.getPasswordHash());
    }

    @Test
    @Order(3)
    void returnsEmptyForUnknownEmail() {
        assertTrue(repository.save(user));

        assertTrue(repository.findByEmail("missing@example.test").isEmpty());
    }

    @Test
    @Order(4)
    void returnsEmptyForUnknownId() {
        assertTrue(repository.save(user));

        assertTrue(repository.findById(-1).isEmpty());
    }

    @Test
    @Order(5)
    void duplicateEmailReturnsFalseAndKeepsOriginalUser() {
        assertTrue(repository.save(user));
        int originalId = repository.findByEmail(EMAIL).orElseThrow().getId();
        User duplicate = new User(0, "Sam", EMAIL, "different-hash");

        assertFalse(repository.save(duplicate));

        User original = repository.findByEmail(EMAIL).orElseThrow();
        assertEquals(originalId, original.getId());
        assertEquals(user.getName(), original.getName());
        assertEquals(user.getPasswordHash(), original.getPasswordHash());
    }

    // Exercise exception branches through save() without depending on a specific driver.
    @Test
    @Order(6)
    void returnsFalseForMySqlDuplicateCode1062() {
        var sql = new SQLException("Duplicate entry", "23000", 1062);
        var failing = repositoryWithFailure(new RuntimeException(sql));

        assertFalse(failing.save(user));
    }

    @Test
    @Order(7)
    void returnsFalseForNestedDuplicateSqlState23505() {
        var sql = new SQLException("Unique constraint violation", "23505", 0);
        var failure = new RuntimeException("Save failed", new IllegalStateException(sql));

        assertFalse(repositoryWithFailure(failure).save(user));
    }

    @Test
    @Order(8)
    void rethrowsOriginalFailureForUnrelatedSqlError() {
        var sql = new SQLException("Connection failed", "08001", 0);
        var failure = new RuntimeException(sql);
        var failing = repositoryWithFailure(failure);

        var thrown = assertThrows(RuntimeException.class, () -> failing.save(user));

        assertSame(failure, thrown);
    }

    @Test
    @Order(9)
    void rethrowsOriginalFailureWhenThereIsNoSqlCause() {
        var failure = new IllegalStateException("Transaction unavailable");
        var failing = repositoryWithFailure(failure);

        var thrown = assertThrows(IllegalStateException.class, () -> failing.save(user));

        assertSame(failure, thrown);
    }

    private UserRepository repositoryWithFailure(RuntimeException failure) {
        var manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenThrow(failure);
        return new UserRepository(userMapper, manager);
    }
}
