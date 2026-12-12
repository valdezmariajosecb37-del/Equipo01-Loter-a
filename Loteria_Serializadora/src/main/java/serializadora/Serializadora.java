package serializadora;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.ConfigurarPartidaDTO;
import dtos.GetCatalogoDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import dtos.SolicitudIngresoDTO;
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
    public TipoMensaje extraerTipo(byte[] mensaje) {
        return leerTipo(parsearObjeto(mensaje));
    }

    @Override
    public Long extraerJugador(byte[] mensaje) {
        JsonObject objeto = parsearObjeto(mensaje);
        TipoMensaje tipo = leerTipo(objeto);

        Long idEmisor = extraerLong(objeto.get("idEmisor"));
        if (idEmisor != null) {
            return idEmisor;
        }
        Long idDesdeJugador = extraerIdDeObjeto(objeto, "jugador");
        if (idDesdeJugador != null) {
            return idDesdeJugador;
        }
        Long idJugador = extraerLong(objeto.get("idJugador"));
        if (idJugador != null) {
            return idJugador;
        }
        Long idAnfitrion = extraerLong(objeto.get("idAnfitrion"));
        if (idAnfitrion != null) {
            return idAnfitrion;
        }
        if (tipo == TipoMensaje.APROBAR_INGRESO
                || tipo == TipoMensaje.RECHAZAR_INGRESO
                || tipo == TipoMensaje.INICIAR_PARTIDA) {
            // En aprobación/rechazo/inicio, "solicitante" es el candidato evaluado, no el anfitrión emisor.
            return extraerIdPrimerElementoLista(objeto, "jugadoresEnSala");
        }
        return extraerIdDeObjeto(objeto, "solicitante");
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
            case SolicitudIngresoDTO s -> {
                if (s.getIdEmisor() != null) {
                    yield new JugadorDTO(s.getIdEmisor(), null, null);
                }
                yield s.getSolicitante();
            }
            default -> null;
        };
    }

    @Override
    public MensajeDTO extraerMensajeParcial(byte[] mensaje) {
        return deserializar(mensaje);
    }

    private JsonObject parsearObjeto(byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw new SerializacionException("Los bytes a deserializar no pueden ser nulos ni vacíos.");
        }
        String json = new String(datos, StandardCharsets.UTF_8);
        try {
            JsonElement elemento = JsonParser.parseString(json);
            if (elemento == null || !elemento.isJsonObject()) {
                throw new SerializacionException("El mensaje deserializado no contiene un TipoMensaje válido.");
            }
            return elemento.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException ex) {
            throw new SerializacionException("Error al deserializar el JSON del mensaje.", ex);
        }
    }

    private TipoMensaje leerTipo(JsonObject objeto) {
        JsonElement tipoEl = objeto.get("tipoMensaje");
        if (tipoEl == null || !tipoEl.isJsonPrimitive()) {
            tipoEl = objeto.get("tipo");
        }
        if (tipoEl == null || !tipoEl.isJsonPrimitive()) {
            throw new SerializacionException("El mensaje deserializado no contiene un TipoMensaje válido.");
        }
        try {
            return TipoMensaje.valueOf(tipoEl.getAsString());
        } catch (IllegalArgumentException ex) {
            throw new SerializacionException("El mensaje deserializado no contiene un TipoMensaje válido.", ex);
        }
    }

    private static Long extraerIdDeObjeto(JsonObject objeto, String campo) {
        if (objeto == null || !objeto.has(campo)) {
            return null;
        }
        JsonElement elem = objeto.get(campo);
        if (elem == null || !elem.isJsonObject()) {
            return null;
        }
        return extraerLong(elem.getAsJsonObject().get("id"));
    }

    private static Long extraerIdPrimerElementoLista(JsonObject objeto, String campoLista) {
        if (objeto == null || !objeto.has(campoLista)) {
            return null;
        }
        JsonElement elem = objeto.get(campoLista);
        if (elem == null || !elem.isJsonArray()) {
            return null;
        }
        JsonArray lista = elem.getAsJsonArray();
        if (lista.isEmpty() || !lista.get(0).isJsonObject()) {
            return null;
        }
        return extraerLong(lista.get(0).getAsJsonObject().get("id"));
    }

    private static Long extraerLong(JsonElement elemento) {
        if (elemento == null || !elemento.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive prim = elemento.getAsJsonPrimitive();
        if (prim.isNumber()) {
            return prim.getAsLong();
        }
        if (prim.isString()) {
            try {
                return Long.parseLong(prim.getAsString().trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
