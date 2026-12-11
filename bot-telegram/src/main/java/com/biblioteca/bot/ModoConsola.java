package com.biblioteca.bot;

import java.util.Scanner;

/** Permite probar los comandos desde la terminal, sin Telegram. Escribe "salir" para terminar. */
public class ModoConsola {

    private final LogicaBot logica;

    public ModoConsola(LogicaBot logica) {
        this.logica = logica;
    }

    public void iniciar() {
        System.out.println("Modo consola. Escribe un comando (listar, buscar 1, autores, agregar...) o 'salir'.");
        Scanner entrada = new Scanner(System.in, "UTF-8");
        while (true) {
            System.out.print("\n> ");
            if (!entrada.hasNextLine()) {
                break;
            }
            String linea = entrada.nextLine().trim();
            if (linea.equalsIgnoreCase("salir")) {
                break;
            }
            System.out.println(logica.responder(linea));
        }
    }
}
