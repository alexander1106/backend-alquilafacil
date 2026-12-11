package com.gaslac.arrendamientos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private boolean success;

    private int status;

    private String message;

    private T data;

    private LocalDateTime timestamp;

    /** Solo en los listados paginados. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private PaginaInfo pagina;

}