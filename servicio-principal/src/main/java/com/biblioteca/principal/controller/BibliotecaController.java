package com.biblioteca.principal.controller;

import com.biblioteca.principal.dto.AutorRequestDTO;
import com.biblioteca.principal.dto.AutorResponseDTO;
import com.biblioteca.principal.dto.LibroRequestDTO;
import com.biblioteca.principal.dto.LibroResponseDTO;
import com.biblioteca.principal.service.BibliotecaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
public class BibliotecaController {

    private final BibliotecaService service;

    public BibliotecaController(BibliotecaService service) {
        this.service = service;
    }

    // ---------- GET (públicos) ----------

    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of("estado", "ok");
    }

    @GetMapping("/libros")
    public List<LibroResponseDTO> listarLibros() {
        return service.listarLibros();
    }

    @GetMapping("/libros/{id}")
    public LibroResponseDTO obtenerLibro(@PathVariable Long id) {
        return service.obtenerLibro(id);
    }

    @GetMapping("/autores")
    public List<AutorResponseDTO> listarAutores() {
        return service.listarAutores();
    }

    @GetMapping("/autores/{id}/libros")
    public List<LibroResponseDTO> librosDeAutor(@PathVariable Long id) {
        return service.librosDeAutor(id);
    }

    // ---------- POST (protegidos con Basic Auth) ----------

    @PostMapping("/libros")
    public ResponseEntity<LibroResponseDTO> crearLibro(@Valid @RequestBody LibroRequestDTO datos) {
        LibroResponseDTO creado = service.crearLibro(datos);
        return ResponseEntity.created(URI.create("/libros/" + creado.id())).body(creado);
    }

    @PostMapping("/autores")
    public ResponseEntity<AutorResponseDTO> crearAutor(@Valid @RequestBody AutorRequestDTO datos) {
        AutorResponseDTO creado = service.crearAutor(datos);
        return ResponseEntity.created(URI.create("/autores/" + creado.id())).body(creado);
    }
}
