package org.example.novyru.Infrastructure.Repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.example.novyru.Domain.Interfaces.Repositories.IFavoriteRecipeRepository;
import org.example.novyru.Infrastructure.Entities.FavoriteEntity;
import org.example.novyru.Infrastructure.Entities.FavoriteIdEntity;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional
public class FavoriteRecipeRepository implements IFavoriteRecipeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public boolean addFavorite(int userId, int recipeId, String recipeJson) {
        FavoriteEntity favorite = findFavorite(userId, recipeId);

        if (favorite == null) {
            entityManager.persist(new FavoriteEntity(userId, recipeId, recipeJson));
        } else {
            favorite.setRecipeJson(recipeJson);
        }

        return true;
    }

    @Override
    public boolean removeFavorite(int userId, int recipeId) {
        FavoriteEntity favorite = findFavorite(userId, recipeId);

        if (favorite == null) {
            return false;
        }

        entityManager.remove(favorite);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavorite(int userId, int recipeId) {
        return findFavorite(userId, recipeId) != null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Integer> findFavoriteRecipeIdsByUserId(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(Integer.class);
        var favorite = query.from(FavoriteEntity.class);
        var id = favorite.get("id");

        query.select(id.get("recipeId"))
                .where(cb.equal(id.get("userId"), userId))
                .orderBy(cb.asc(id.get("recipeId")));

        return entityManager.createQuery(query).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findFavoriteRecipeJsonByUserId(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(String.class);
        var favorite = query.from(FavoriteEntity.class);
        var id = favorite.get("id");

        query.select(favorite.get("recipeJson"))
                .where(
                        cb.equal(id.get("userId"), userId),
                        cb.isNotNull(favorite.get("recipeJson"))
                )
                .orderBy(cb.asc(id.get("recipeId")));

        return entityManager.createQuery(query).getResultList();
    }

    private FavoriteEntity findFavorite(int userId, int recipeId) {
        return entityManager.find(FavoriteEntity.class, new FavoriteIdEntity(userId, recipeId));
    }
}
