package org.example.novyru.Infrastructure.Repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.example.novyru.Domain.Interfaces.Repositories.IMealPlanRepository;
import org.example.novyru.Domain.Models.SavedWeek;
import org.example.novyru.Infrastructure.Entities.MealPlanEntity;
import org.example.novyru.Infrastructure.Entities.SavedWeekEntity;
import org.example.novyru.Infrastructure.Mappers.SavedWeekMapper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MealPlanRepository implements IMealPlanRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final SavedWeekMapper savedWeekMapper;

    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<SavedWeek>> findWeeks(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(SavedWeekEntity.class);
        var week = query.from(SavedWeekEntity.class);

        query.select(week)
                .where(cb.equal(week.get("id").get("userId"), userId))
                .orderBy(cb.desc(week.get("id").get("weekStart")));

        List<SavedWeekEntity> weeks = entityManager.createQuery(query).getResultList();
        if (weeks.isEmpty()) {
            return CompletableFuture.completedFuture(List.of());
        }

        Map<LocalDate, List<MealPlanEntity>> mealsByWeek = findMeals(userId).stream()
                .collect(Collectors.groupingBy(meal -> meal.getMealDate().with(DayOfWeek.MONDAY)));

        List<SavedWeek> result = weeks.stream()
                .map(savedWeek -> savedWeekMapper.toModel(savedWeek,
                        mealsByWeek.getOrDefault(savedWeek.getId().weekStart(), List.of())))
                .toList();

        return CompletableFuture.completedFuture(result);
    }

    private List<MealPlanEntity> findMeals(int userId) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(MealPlanEntity.class);
        var meal = query.from(MealPlanEntity.class);

        // Load ingredients separately in batches because several meals can share a recipe.
        meal.fetch("recipe", JoinType.INNER);

        query.select(meal)
                .where(cb.equal(meal.get("userId"), userId))
                .orderBy(cb.asc(meal.get("id")));

        return entityManager.createQuery(query).getResultList();
    }
}
