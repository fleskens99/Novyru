package org.example.novyru.Domain.Interfaces.Repositories;

import org.example.novyru.Domain.Models.SavedWeek;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface IMealPlanRepository {

    CompletableFuture<List<SavedWeek>> findWeeks(int userId);
}