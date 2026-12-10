package serializadora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dtos.ConfigurarPartidaDTO;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.MarcarCasillaDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import java.nio.charset.StandardCharsets;

/**
 * Implementación JSON (UTF-8) de {@link ISerializadora} usando Gson y {@link MensajeRedTypeAdapter}
 * para serializar polimórficamente los contratos ligeros {@link IMensajeRed}.
 */
class Serializadora implements ISerializadora, IDeserializadoraParcial {

    private final MensajeRedTypeAdapter typeAdapter;
    private final Gson gson;

    Serializadora() {
        this.typeAdapter = new MensajeRedTypeAdapter();
        this.gson = new GsonBuilder()
                .registerTypeHierarchyAdapter(IMensajeRed.class, typeAdapter)
                .create();
    }

    @Override
    public byte[] serializar(IMensajeRed mensaje) {
        if (mensaje == null) {
            throw new SerializacionException("El mensaje a serializar no puede ser nulo.");
        }
        if (mensaje.getTipo() == null || mensaje.getTipo().isBlank()) {
            throw new SerializacionException("El mensaje debe especificar un tipo válido.");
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
    public IMensajeRed deserializar(byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw new SerializacionException("Los bytes a deserializar no pueden ser nulos ni vacíos.");
        }
        String json = new String(datos, StandardCharsets.UTF_8);
        try {
            IMensajeRed mensaje = typeAdapter.fromJson(json);
            if (mensaje == null || mensaje.getTipo() == null || mensaje.getTipo().isBlank()) {
                throw new SerializacionException("El mensaje deserializado no contiene un tipo válido.");
            }
            return mensaje;
        } catch (JsonParseException | IllegalStateException | java.io.IOException ex) {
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
        IMensajeRed evento = deserializar(mensaje);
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
            case SeleccionarCartaDTO s -> s.getJugador();
            default -> null;
        };
    }

    @Override
    public IMensajeRed extraerMensajeParcial(byte[] mensaje) {
        return deserializar(mensaje);
    }
}
