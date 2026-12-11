package com.biblioteca.principal.repository;

import com.biblioteca.principal.model.Autor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AutorRepository extends JpaRepository<Autor, Long> {

    // Trae los autores junto con sus libros en una sola consulta.
    @EntityGraph(attributePaths = "libros")
    List<Autor> findAllByOrderByIdAsc();
}
