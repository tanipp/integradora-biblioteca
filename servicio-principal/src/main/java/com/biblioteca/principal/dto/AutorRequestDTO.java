package com.biblioteca.principal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AutorRequestDTO(
        @NotBlank(message = "El nombre del autor es obligatorio")
        @Size(max = 150, message = "El nombre no puede pasar de 150 caracteres")
        String nombre,

        @Size(max = 100, message = "La nacionalidad no puede pasar de 100 caracteres")
        String nacionalidad) {
}
