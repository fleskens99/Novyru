package org.example.novyru.ApiTests;

import org.example.novyru.Application.Controllers.MealPlanController;
import org.example.novyru.Application.DTOs.MealPlanDto;
import org.example.novyru.Application.Mappers.MealPlanDtoMapper;
import org.example.novyru.Application.Services.MealPlanService;
import org.example.novyru.Domain.Models.SavedWeek;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Timeout(15)
class MealPlanControllerTest {
    private static final String URL = "/api/users/{userId}/meal-plan";
    private static final String SESSION = "authenticatedUserId";
    private final MealPlanService service = mock(MealPlanService.class);
    private final MealPlanDtoMapper mapper = mock(MealPlanDtoMapper.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new MealPlanController(service, mapper))
            .setAsyncRequestTimeout(5000).build();

    @Test
    void missingSessionReturns401WithoutLoadingData() throws Exception {
        mvc.perform(get(URL, 500)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service, mapper);
    }

    @Test
    void anotherUsersSessionReturns403WithoutLoadingData() throws Exception {
        mvc.perform(get(URL, 500).sessionAttr(SESSION, 501))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service, mapper);
    }

    @Test
    void ownerReceivesMappedWeeksOnlyAfterServiceCompletes() throws Exception {
        var start = LocalDate.of(2026, 12, 21);
        var weeks = List.of(new SavedWeek(500, start, "Home", Instant.EPOCH, List.of()));
        var dtos = List.of(new MealPlanDto(start, "Home", List.of()));
        var pending = new CompletableFuture<List<SavedWeek>>();
        when(service.weeks(500)).thenReturn(pending);
        when(mapper.toDtos(weeks)).thenReturn(dtos);

        var request = mvc.perform(get(URL, 500).sessionAttr(SESSION, 500))
                .andExpect(request().asyncStarted()).andReturn();
        verifyNoInteractions(mapper);
        pending.complete(weeks);

        mvc.perform(asyncDispatch(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Home"))
                .andExpect(jsonPath("$[0].entries").isEmpty())
                .andExpect(jsonPath("$[0].userId").doesNotExist());
        verify(service).weeks(500);
        verify(mapper).toDtos(weeks);
    }

    @Test
    void ownerWithoutWeeksReceivesEmptyArray() throws Exception {
        when(service.weeks(1)).thenReturn(CompletableFuture.completedFuture(List.of()));
        when(mapper.toDtos(List.of())).thenReturn(List.of());

        var result = mvc.perform(get(URL, 1).sessionAttr(SESSION, 1))
                .andExpect(request().asyncStarted()).andReturn();

        mvc.perform(asyncDispatch(result)).andExpect(status().isOk())
                .andExpect(content().string("[]"));
        verify(mapper).toDtos(List.of());
    }

    @Test
    void synchronousValidationErrorReturns400WithoutMapping() throws Exception {
        when(service.weeks(0)).thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));

        mvc.perform(get(URL, 0).sessionAttr(SESSION, 0))
                .andExpect(status().isBadRequest());
        verify(service).weeks(0);
        verifyNoInteractions(mapper);
    }

    @Test
    void asyncServiceErrorReturns500WithoutMapping() throws Exception {
        var error = new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR);
        when(service.weeks(1)).thenReturn(CompletableFuture.failedFuture(error));

        var result = mvc.perform(get(URL, 1).sessionAttr(SESSION, 1))
                .andExpect(request().asyncStarted()).andReturn();

        mvc.perform(asyncDispatch(result)).andExpect(status().isInternalServerError());
        verify(service).weeks(1);
        verifyNoInteractions(mapper);
    }
}
