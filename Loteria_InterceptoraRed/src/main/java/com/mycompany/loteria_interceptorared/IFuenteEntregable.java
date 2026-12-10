package com.mycompany.loteria_interceptorared;

/**
 * Contrato de una fuente entregable asociada a un cliente o jugador conectado.
 *
 * @author maria
 */
public interface IFuenteEntregable {

    void notificarLlegada(byte[] mensaje);

    Long getIdJugador();

    default String getIdCliente() {
        return null;
    }
}
