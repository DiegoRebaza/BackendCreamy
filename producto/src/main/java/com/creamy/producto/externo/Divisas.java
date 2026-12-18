package com.creamy.producto.externo;

import java.time.Instant;

/**
 * Valores en pesos chilenos (CLP) de una unidad de cada moneda, según mindicador.cl.
 * desactualizado = true cuando mindicador.cl no respondió y se devuelve el último valor conocido.
 */
public record Divisas(
        double dolar,
        double euro,
        double uf,
        String fecha,
        String fuente,
        Instant consultado,
        boolean desactualizado
) {
    public Divisas comoRespaldo() {
        return new Divisas(dolar, euro, uf, fecha, fuente, consultado, true);
    }
}
