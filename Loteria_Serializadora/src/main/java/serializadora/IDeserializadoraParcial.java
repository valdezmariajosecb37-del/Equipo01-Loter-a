package serializadora;

import dtos.JugadorDTO;
import dtos.MensajeDTO;

/**
 * Contrato para extraer información de enrutamiento desde mensajes serializados.
 *
 * @author maria
 */
public interface IDeserializadoraParcial {

    JugadorDTO extraerJugador(byte[] mensaje);

    default JugadorDTO extraerJugadorOpcional(byte[] mensaje) {
        try {
            return extraerJugador(mensaje);
        } catch (SerializacionException ex) {
            return null;
        }
    }

    default MensajeDTO extraerMensajeParcial(byte[] mensaje) {
        return null;
    }
}
