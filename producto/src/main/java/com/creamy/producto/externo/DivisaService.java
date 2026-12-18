package com.creamy.producto.externo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Consume la API pública de mindicador.cl (indicadores económicos del Banco Central de Chile)
 * para mostrar el precio de los productos en dólares, euros y UF.
 * Guarda el resultado en memoria una hora para no consultar la API en cada visita.
 */
@Service
public class DivisaService {

    private static final Logger log = LoggerFactory.getLogger(DivisaService.class);
    private static final Duration VIGENCIA = Duration.ofHours(1);

    private final RestClient http;
    private volatile Divisas cache;

    public DivisaService(@Value("${mindicador.url:https://mindicador.cl/api}") String url) {
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(4));
        tiempos.setReadTimeout(Duration.ofSeconds(6));
        this.http = RestClient.builder().baseUrl(url).requestFactory(tiempos).build();
    }

    public Divisas obtener() {
        Divisas actual = cache;
        if (actual != null && actual.consultado().plus(VIGENCIA).isAfter(Instant.now())) {
            return actual;
        }
        try {
            Divisas nuevas = consultar();
            cache = nuevas;
            return nuevas;
        } catch (Exception e) {
            log.warn("mindicador.cl no respondió: {}", e.getMessage());
            if (actual != null) return actual.comoRespaldo();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo obtener el valor de las monedas. Intenta más tarde.");
        }
    }

    @SuppressWarnings("unchecked")
    private Divisas consultar() {
        Map<String, Object> datos = http.get().retrieve().body(Map.class);
        if (datos == null) throw new IllegalStateException("Respuesta vacía");
        Map<String, Object> dolar = (Map<String, Object>) datos.get("dolar");
        Map<String, Object> euro = (Map<String, Object>) datos.get("euro");
        Map<String, Object> uf = (Map<String, Object>) datos.get("uf");
        return new Divisas(
                valor(dolar),
                valor(euro),
                valor(uf),
                String.valueOf(dolar.get("fecha")),
                "mindicador.cl (Banco Central de Chile)",
                Instant.now(),
                false
        );
    }

    private double valor(Map<String, Object> indicador) {
        if (indicador == null || !(indicador.get("valor") instanceof Number n) || n.doubleValue() <= 0) {
            throw new IllegalStateException("Indicador sin valor");
        }
        return n.doubleValue();
    }
}
