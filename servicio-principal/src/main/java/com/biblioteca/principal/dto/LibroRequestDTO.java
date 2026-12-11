package com.biblioteca.principal.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LibroRequestDTO(
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 200, message = "El título no puede pasar de 200 caracteres")
        String titulo,

        @NotBlank(message = "La sección es obligatoria")
        @Size(max = 50, message = "La sección no puede pasar de 50 caracteres")
        String seccion,

        @NotNull(message = "El autorId es obligatorio")
        Long autorId,

        @Min(value = 0, message = "El año no puede ser negativo")
        Integer anio) {
}
