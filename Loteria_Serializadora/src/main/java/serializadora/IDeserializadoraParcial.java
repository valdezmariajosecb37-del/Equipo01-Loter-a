package serializadora;

import dtos.IMensajeRed;
import dtos.JugadorDTO;

/**
 * Contrato de deserialización parcial para extraer metadatos de origen o destinatario
 * de un paquete de red sin acoplar la interceptora a las reglas de negocio.
 *
 * @author maria
 */
public interface IDeserializadoraParcial {

    /**
     * Extrae el jugador asociado al mensaje, lanzando excepción si no existe.
     */
    JugadorDTO extraerJugador(byte[] mensaje);

    /**
     * Extrae el jugador asociado al mensaje si está presente, o {@code null} cuando
     * el evento corresponde a una solicitud previa al registro.
     */
    default JugadorDTO extraerJugadorOpcional(byte[] mensaje) {
        try {
            return extraerJugador(mensaje);
        } catch (SerializacionException ex) {
            return null;
        }
    }

    /**
     * Extrae el contrato ligero {@link IMensajeRed} para inspección de {@code idCliente}
     * o datos de retorno en la capa interceptora de red.
     */
    default IMensajeRed extraerMensajeParcial(byte[] mensaje) {
        return null;
    }
}
