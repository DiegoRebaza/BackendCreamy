package com.creamy.compra.client;

import com.creamy.compra.exception.BadRequestException;
import com.creamy.compra.model.PedidoItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Llama directo al microservicio de productos (sin pasar por el gateway) para mover el stock. */
@Component
public class ProductoClient {

    private final RestClient http;

    public ProductoClient(@Value("${producto.url:http://localhost:9081}") String productoUrl) {
        // Con tiempos límite: si producto no responde (caído o bloqueado por un grupo de seguridad)
        // la compra falla en segundos con un mensaje claro, en vez de quedar esperando minutos
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(3));
        tiempos.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(productoUrl).requestFactory(tiempos).build();
    }

    public void descontar(List<PedidoItem> items) {
        enviar("/productos/stock/descontar", items);
    }

    public void reponer(List<PedidoItem> items) {
        enviar("/productos/stock/reponer", items);
    }

    private void enviar(String ruta, List<PedidoItem> items) {
        List<Map<String, Object>> cuerpo = items.stream()
                .filter(i -> i.getProductoId() != null)
                .map(i -> Map.<String, Object>of("productoId", i.getProductoId(), "cantidad", i.getCantidad()))
                .toList();
        if (cuerpo.isEmpty()) return;
        try {
            http.post().uri(ruta).contentType(MediaType.APPLICATION_JSON).body(cuerpo).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            String mensaje = "No se pudo actualizar el stock";
            try {
                Map<?, ?> error = e.getResponseBodyAs(Map.class);
                if (error != null && error.get("message") != null) mensaje = error.get("message").toString();
            } catch (Exception ignorado) {
                // Cuerpo no JSON: se usa el mensaje genérico
            }
            throw new BadRequestException(mensaje);
        } catch (Exception e) {
            throw new BadRequestException("El servicio de productos no está disponible. Intenta de nuevo en un momento.");
        }
    }
}
