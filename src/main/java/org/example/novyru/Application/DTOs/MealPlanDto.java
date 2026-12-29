package org.example.novyru.Application.DTOs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

public record MealPlanDto(LocalDate start, String name, List<Entry> entries) {
    public record Entry(int id, DayOfWeek day, String meal, RecipeDto recipe) {}
}
