package com.biblioteca.principal.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP del servicio auxiliar de multas.
 * Regla 7: si el auxiliar falla (caído, lento, error), NO se propaga la excepción:
 * se devuelve null y el libro sale sin el dato de la multa.
 */
@Component
public class MultaClient {

    private static final Logger log = LoggerFactory.getLogger(MultaClient.class);

    private final RestClient restClient;

    public MultaClient(@Value("${auxiliar.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /** @return la multa por día de la sección, o null si el auxiliar no pudo responder. */
    public Integer obtenerMultaPorDia(String seccion) {
        try {
            MultaResponse respuesta = restClient.get()
                    .uri(uri -> uri.path("/multa")
                            .queryParam("seccion", "{seccion}")
                            .queryParam("diasAtraso", "{dias}")
                            .build(seccion, 0))
                    .retrieve()
                    .body(MultaResponse.class);
            return respuesta == null ? null : respuesta.multaPorDia();
        } catch (Exception e) {
            log.warn("No se pudo consultar el servicio auxiliar para la sección '{}': {}", seccion, e.getMessage());
            return null;
        }
    }
}
