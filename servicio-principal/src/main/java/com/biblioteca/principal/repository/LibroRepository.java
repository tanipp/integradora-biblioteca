package com.biblioteca.principal.repository;

import com.biblioteca.principal.model.Libro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LibroRepository extends JpaRepository<Libro, Long> {

    @EntityGraph(attributePaths = "autor")
    List<Libro> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "autor")
    List<Libro> findByAutorIdOrderByIdAsc(Long autorId);
}
