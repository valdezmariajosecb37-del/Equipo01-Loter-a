package dtos;

import java.io.Serializable;

/**
 * Interfaz común para eventos y comandos ligeros intercambiados por red
 * entre clientes MVC y servidor Blackboard.
 */
public interface IMensajeRed extends Serializable {

    /**
     * Identificador discriminador ligero del tipo de mensaje para serialización polimórfica.
     */
    String getTipoRed();

    /**
     * Identificador del cliente origen del mensaje.
     */
    String getIdCliente();

    /**
     * Identificador del cliente destinatario cuando la respuesta es puntual (opcional en difusión).
     */
    String getIdClienteDestino();
}
