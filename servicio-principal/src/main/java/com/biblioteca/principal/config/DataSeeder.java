package com.biblioteca.principal.config;

import com.biblioteca.principal.model.Autor;
import com.biblioteca.principal.model.Libro;
import com.biblioteca.principal.repository.AutorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Carga datos de ejemplo la primera vez que arranca con la base de datos vacía. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final AutorRepository autorRepository;

    public DataSeeder(AutorRepository autorRepository) {
        this.autorRepository = autorRepository;
    }

    @Override
    public void run(String... args) {
        if (autorRepository.count() > 0) {
            return;
        }

       Autor rulfo = new Autor("Juan Rulfo", "Mexicana");
        rulfo.addLibro(new Libro("Pedro Páramo", "General", 1955));
        rulfo.addLibro(new Libro("El Llano en llamas", "General", 1953));

        Autor saintExupery = new Autor("Antoine de Saint-Exupéry", "Francesa");
        saintExupery.addLibro(new Libro("El principito", "Infantil", 1943));

        Autor rowling = new Autor("J.K. Rowling", "Británica");
        rowling.addLibro(new Libro("Harry Potter y la piedra filosofal", "Juvenil", 1997));

        Autor moliner = new Autor("María Moliner", "Española");
        moliner.addLibro(new Libro("Diccionario de uso del español", "Referencia", 1966));

        autorRepository.saveAll(List.of(rulfo, saintExupery, rowling, moliner));
    }
}
