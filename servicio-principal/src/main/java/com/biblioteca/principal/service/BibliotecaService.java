package com.biblioteca.principal.service;

import com.biblioteca.principal.client.MultaClient;
import com.biblioteca.principal.dto.AutorRequestDTO;
import com.biblioteca.principal.dto.AutorResponseDTO;
import com.biblioteca.principal.dto.LibroRequestDTO;
import com.biblioteca.principal.dto.LibroResponseDTO;
import com.biblioteca.principal.exception.RecursoNoEncontradoException;
import com.biblioteca.principal.exception.SolicitudInvalidaException;
import com.biblioteca.principal.model.Autor;
import com.biblioteca.principal.model.Libro;
import com.biblioteca.principal.repository.AutorRepository;
import com.biblioteca.principal.repository.LibroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BibliotecaService {

    private final AutorRepository autorRepository;
    private final LibroRepository libroRepository;
    private final MultaClient multaClient;

    public BibliotecaService(AutorRepository autorRepository,
                             LibroRepository libroRepository,
                             MultaClient multaClient) {
        this.autorRepository = autorRepository;
        this.libroRepository = libroRepository;
        this.multaClient = multaClient;
    }

    // ---------------- LECTURAS ----------------

    @Transactional(readOnly = true)
    public List<LibroResponseDTO> listarLibros() {
        Map<String, Integer> multas = new HashMap<>();
        return libroRepository.findAllByOrderByIdAsc().stream()
                .map(libro -> aDto(libro, multas))
                .toList();
    }

    @Transactional(readOnly = true)
    public LibroResponseDTO obtenerLibro(Long id) {
        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un libro con id " + id));
        return aDto(libro, new HashMap<>());
    }

    @Transactional(readOnly = true)
    public List<LibroResponseDTO> librosDeAutor(Long autorId) {
        if (!autorRepository.existsById(autorId)) {
            throw new RecursoNoEncontradoException("No existe un autor con id " + autorId);
        }
        Map<String, Integer> multas = new HashMap<>();
        return libroRepository.findByAutorIdOrderByIdAsc(autorId).stream()
                .map(libro -> aDto(libro, multas))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AutorResponseDTO> listarAutores() {
        Map<String, Integer> multas = new HashMap<>();
        return autorRepository.findAllByOrderByIdAsc().stream()
                .map(autor -> aDto(autor, multas))
                .toList();
    }

    // ---------------- ESCRITURAS ----------------

    @Transactional
    public LibroResponseDTO crearLibro(LibroRequestDTO datos) {
        Autor autor = autorRepository.findById(datos.autorId())
                .orElseThrow(() -> new SolicitudInvalidaException(
                        "El autor con id " + datos.autorId() + " no existe"));
        Libro libro = new Libro(datos.titulo().trim(), datos.seccion().trim(), datos.anio());
        libro.setAutor(autor);
        Libro guardado = libroRepository.save(libro);
        return aDto(guardado, new HashMap<>());
    }

    @Transactional
    public AutorResponseDTO crearAutor(AutorRequestDTO datos) {
        String nacionalidad = datos.nacionalidad() == null ? null : datos.nacionalidad().trim();
        Autor guardado = autorRepository.save(new Autor(datos.nombre().trim(), nacionalidad));
        return aDto(guardado, new HashMap<>());
    }

    // ---------------- CONVERSIONES ----------------

    private AutorResponseDTO aDto(Autor autor, Map<String, Integer> multas) {
        List<LibroResponseDTO> libros = autor.getLibros().stream()
                .sorted(Comparator.comparing(Libro::getId))
                .map(libro -> aDto(libro, multas))
                .toList();
        return new AutorResponseDTO(autor.getId(), autor.getNombre(), autor.getNacionalidad(), libros);
    }

    private LibroResponseDTO aDto(Libro libro, Map<String, Integer> multas) {
        Autor autor = libro.getAutor();
        return new LibroResponseDTO(
                libro.getId(),
                libro.getTitulo(),
                libro.getSeccion(),
                libro.getAnio(),
                autor.getId(),
                autor.getNombre(),
                multaPorDia(libro.getSeccion(), multas));
    }

    /**
     * Pregunta la multa al auxiliar una sola vez por sección dentro de cada petición
     * (así una lista de 50 libros no genera 50 llamadas HTTP).
     */
    private Integer multaPorDia(String seccion, Map<String, Integer> multas) {
        String clave = seccion.trim().toLowerCase();
        if (!multas.containsKey(clave)) {
            multas.put(clave, multaClient.obtenerMultaPorDia(seccion));
        }
        return multas.get(clave);
    }
}
