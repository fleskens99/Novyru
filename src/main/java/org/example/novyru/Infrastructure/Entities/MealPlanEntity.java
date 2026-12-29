package org.example.novyru.Infrastructure.Entities;

import jakarta.persistence.*;
import lombok.Getter;
import org.example.novyru.Domain.Models.MealPlan.MealType;

import java.time.LocalDate;

@Entity
@Table(name = "meal_plan")
@Getter
public class MealPlanEntity {
    public MealPlanEntity() {}

    public MealPlanEntity(org.example.novyru.Domain.Models.MealPlan meal, RecipeEntity recipe) {
        this.userId = meal.userId();
        this.recipe = recipe;
        this.mealDate = meal.mealDate();
        this.mealType = meal.mealType();
        this.servings = meal.servings();
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "user_id", nullable = false)
    private int userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private RecipeEntity recipe;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_type", nullable = false)
    private MealType mealType;

    @Column(nullable = false)
    private int servings;
}
