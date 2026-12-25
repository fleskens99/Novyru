package org.example.novyru.Infrastructure.Repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.example.novyru.Domain.Interfaces.Repositories.IUserRepository;
import org.example.novyru.Domain.Models.User;
import org.example.novyru.Infrastructure.Entities.UserEntity;
import org.example.novyru.Infrastructure.Mappers.UserMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.Optional;

@Repository
public class UserRepository implements IUserRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final UserMapper userMapper;
    private final TransactionTemplate transactionTemplate;

    public UserRepository(UserMapper userMapper, PlatformTransactionManager transactionManager) {
        this.userMapper = userMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(UserEntity.class);
        var user = query.from(UserEntity.class);

        query.select(user)
                .where(cb.equal(user.get("email"), email));

        return entityManager.createQuery(query)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .map(userMapper::toModel);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(int userId) {
        UserEntity entity = entityManager.find(UserEntity.class, (long) userId);
        return Optional.ofNullable(entity).map(userMapper::toModel);
    }

    @Override
    public boolean save(User user) {
        UserEntity entity = userMapper.toEntity(user);

        try {
            transactionTemplate.executeWithoutResult(status -> {
                entityManager.persist(entity);
                entityManager.flush();
            });

            return true;
        } catch (RuntimeException e) {
            if (isDuplicateKey(e)) {
                return false;
            }

            throw e;
        }
    }

    private boolean isDuplicateKey(Throwable error) {
        while (error != null) {
            if (error instanceof SQLException sqlException
                    && (sqlException.getErrorCode() == 1062
                    || "23505".equals(sqlException.getSQLState()))) {
                return true;
            }

            error = error.getCause();
        }

        return false;
    }
}
