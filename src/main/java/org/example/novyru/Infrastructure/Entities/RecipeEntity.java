package org.example.novyru.Infrastructure.Entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Table(name = "recipe")
@Getter
@Setter
public class RecipeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private String description;

    @OneToMany(cascade = CascadeType.PERSIST, orphanRemoval = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "recipe_id", nullable = false)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<IngredientEntity> ingredients;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "instructions")
    private List<String> instructions;

    private String difficulty;

    @Column(name = "meal_type")
    private String mealType;

    @Column(name = "image_url")
    private String imageUrl;

    private int servings;

    @Column(name = "prep_time")
    private int prepTime;

    @Column(name = "cook_time")
    private int cookTime;

    private String source;

    @Column(name = "external_id")
    private String externalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;
}