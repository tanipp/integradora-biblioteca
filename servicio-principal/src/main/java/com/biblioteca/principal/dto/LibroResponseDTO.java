package com.biblioteca.principal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Libro con la multa por día que calculó el servicio auxiliar.
 * Si el auxiliar no responde, multaPorDia es null y el campo no aparece en el JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LibroResponseDTO(
        Long id,
        String titulo,
        String seccion,
        Integer anio,
        Long autorId,
        String autorNombre,
        Integer multaPorDia) {
}
