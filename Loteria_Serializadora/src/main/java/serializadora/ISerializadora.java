package serializadora;

import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;

/**
 * Contrato para convertir mensajes de red {@link IMensajeRed} hacia arreglos
 * de bytes UTF-8 y viceversa.
 */
public interface ISerializadora {

    /**
     * Serializa un mensaje de red hacia bytes JSON UTF-8.
     */
    byte[] serializar(IMensajeRed mensaje);

    /**
     * Deserializa un arreglo de bytes UTF-8 hacia la implementación concreta de {@link IMensajeRed}.
     */
    IMensajeRed deserializar(byte[] datos);

    /**
     * Envuelve un {@link DominioDTO} dentro de un evento {@link EstadoActualizadoDTO} y lo serializa.
     */
    default byte[] serializar(DominioDTO dominio) {
        if (dominio == null) {
            throw new SerializacionException("El snapshot de dominio a serializar no puede ser nulo.");
        }
        return serializar(new EstadoActualizadoDTO(dominio));
    }
}
