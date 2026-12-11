package com.biblioteca.principal.dto;

import java.util.List;

public record AutorResponseDTO(
        Long id,
        String nombre,
        String nacionalidad,
        List<LibroResponseDTO> libros) {
}
