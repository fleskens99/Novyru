package org.example.novyru.Application.DTOs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RecipeResponseDto {

    private List<RecipeDto> data;

    private PaginationMeta meta;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PaginationMeta {

        @JsonProperty("current_page")
        private Integer currentPage;

        @JsonProperty("last_page")
        private Integer lastPage;

        @JsonProperty("per_page")
        private Integer perPage;

        private Long total;
    }
}