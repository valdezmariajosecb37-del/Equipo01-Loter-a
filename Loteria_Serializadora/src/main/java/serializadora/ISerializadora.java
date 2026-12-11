package serializadora;

import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IEvento;
import dtos.MensajeDTO;

/**
 * Contrato para convertir eventos/mensajes y snapshots del dominio a arreglos de bytes UTF-8 y viceversa.
 */
public interface ISerializadora {

    /**
     * Serializa un mensaje de protocolo hacia bytes UTF-8.
     */
    byte[] serializar(MensajeDTO mensaje);

    /**
     * Serializa un evento hacia bytes UTF-8 cuando implementa {@link MensajeDTO}.
     */
    default byte[] serializar(IEvento evento) {
        if (evento instanceof MensajeDTO mensaje) {
            return serializar(mensaje);
        }
        if (evento == null) {
            throw new SerializacionException("El evento a serializar no puede ser nulo.");
        }
        throw new SerializacionException("Tipo de evento no soportado para serialización: " + evento.getClass().getName());
    }

    /**
     * Deserializa un arreglo de bytes UTF-8 hacia un {@link MensajeDTO} concreto del evento.
     */
    MensajeDTO deserializar(byte[] mensaje);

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
