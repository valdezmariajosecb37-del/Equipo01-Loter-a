package serializadora;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.JugadorDTO;
import dtos.MensajeDTO;

/**
 * Contrato para extraer información de enrutamiento desde mensajes serializados.
 *
 * @author maria
 */
public interface IDeserializadoraParcial {

    Long extraerJugador(byte[] mensaje);

    TipoMensaje extraerTipo(byte[] mensaje);

    default JugadorDTO extraerJugadorOpcional(byte[] mensaje) {
        return null;
    }

    default MensajeDTO extraerMensajeParcial(byte[] mensaje) {
        return null;
    }
}
