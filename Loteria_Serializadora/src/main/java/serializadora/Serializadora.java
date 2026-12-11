package serializadora;

import com.google.gson.JsonParseException;
import dtos.ConfigurarPartidaDTO;
import dtos.GetCatalogoDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Implementación JSON (UTF-8) de {@link ISerializadora} e {@link IDeserializadoraParcial}.
 */
class Serializadora implements ISerializadora, IDeserializadoraParcial {

    private final MensajeRedTypeAdapter typeAdapter = new MensajeRedTypeAdapter();

    @Override
    public byte[] serializar(MensajeDTO mensaje) {
        if (mensaje == null) {
            throw new SerializacionException("El mensaje a serializar no puede ser nulo.");
        }
        if (mensaje.getTipoMensaje() == null) {
            throw new SerializacionException("El mensaje debe especificar un TipoMensaje.");
        }
        try {
            return typeAdapter.toJson(mensaje).getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException ex) {
            if (ex instanceof SerializacionException s) {
                throw s;
            }
            throw new SerializacionException("Error al serializar el mensaje de red.", ex);
        }
    }

    @Override
    public MensajeDTO deserializar(byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw new SerializacionException("Los bytes a deserializar no pueden ser nulos ni vacíos.");
        }
        String json = new String(datos, StandardCharsets.UTF_8);
        try {
            MensajeDTO mensaje = typeAdapter.fromJson(json);
            if (mensaje == null || mensaje.getTipoMensaje() == null) {
                throw new SerializacionException("El mensaje deserializado no contiene un TipoMensaje válido.");
            }
            return mensaje;
        } catch (JsonParseException | IllegalStateException | IOException ex) {
            throw new SerializacionException("Error al deserializar el JSON del mensaje.", ex);
        }
    }

    @Override
    public JugadorDTO extraerJugador(byte[] mensaje) {
        JugadorDTO jugador = extraerJugadorOpcional(mensaje);
        if (jugador == null) {
            throw new SerializacionException("El mensaje deserializado no contiene destinatario.");
        }
        return jugador;
    }

    @Override
    public JugadorDTO extraerJugadorOpcional(byte[] mensaje) {
        MensajeDTO evento = deserializar(mensaje);
        return switch (evento) {
            case RegistrarJugadorDTO r -> {
                if (r.getJugador() != null) {
                    yield r.getJugador();
                }
                if (r.getNombre() != null || r.getImagen() != null) {
                    yield new JugadorDTO(null, r.getNombre(), r.getImagen());
                }
                yield null;
            }
            case ConfigurarPartidaDTO c -> new JugadorDTO(c.getIdAnfitrion(), null, null);
            case MarcarCasillaDTO m -> m.getJugador();
            case ReclamarAccionDTO r -> r.getJugador();
            case JugadorRegistradoDTO j -> j.getJugador();
            case SeleccionarCartaDTO s -> s.getJugador();
            case GetCatalogoDTO g -> g.getJugador();
            default -> null;
        };
    }

    @Override
    public MensajeDTO extraerMensajeParcial(byte[] mensaje) {
        return deserializar(mensaje);
    }
}
