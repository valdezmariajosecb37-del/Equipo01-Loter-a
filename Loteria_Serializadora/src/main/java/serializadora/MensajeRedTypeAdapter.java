package serializadora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dtos.AccionReclamadaDTO;
import dtos.AvataresDisponiblesDTO;
import dtos.CartaSeleccionadaDTO;
import dtos.CasillaMarcadaDTO;
import dtos.CatalogoDevueltoDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.GetCatalogoDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaArrancadaDTO;
import dtos.PartidaDisponibleDTO;
import dtos.PartidaTerminadaDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import dtos.SolicitudIngresoDTO;
import dtos.TarjetaCantadaDTO;
import dtos.TarjetaTiradaDTO;
import java.io.IOException;
import java.util.Map;

/**
 * TypeAdapter de Gson que serializa y deserializa polimórficamente subclases
 * de {@link MensajeDTO} unificando los discriminadores {@code tipoEvento} y {@code tipo}.
 */
public class MensajeRedTypeAdapter extends TypeAdapter<MensajeDTO> {

    private static final String CAMPO_TIPO = "tipo";
    private static final String CAMPO_TIPO_EVENTO = "tipoEvento";
    private static final String CAMPO_TIPO_MENSAJE = "tipoMensaje";

    private static final Map<String, Class<? extends MensajeDTO>> REGISTRO_POR_DEFECTO = Map.ofEntries(
            // Por código de tipo
            Map.entry(ObtenerAvataresDTO.TIPO, ObtenerAvataresDTO.class),
            Map.entry(AvataresDisponiblesDTO.TIPO, AvataresDisponiblesDTO.class),
            Map.entry(RegistrarJugadorDTO.TIPO, RegistrarJugadorDTO.class),
            Map.entry(JugadorRegistradoDTO.TIPO, JugadorRegistradoDTO.class),
            Map.entry(ConfigurarPartidaDTO.TIPO, ConfigurarPartidaDTO.class),
            Map.entry(PartidaDisponibleDTO.TIPO, PartidaDisponibleDTO.class),
            Map.entry(ErrorJugadorDTO.TIPO, ErrorJugadorDTO.class),
            Map.entry(TarjetaCantadaDTO.TIPO, TarjetaCantadaDTO.class),
            Map.entry("TARJETA_TIRADA", TarjetaTiradaDTO.class),
            Map.entry("CASILLA_MARCADA", CasillaMarcadaDTO.class),
            Map.entry("ACCION_RECLAMADA", AccionReclamadaDTO.class),
            Map.entry("MARCAR_CASILLA", MarcarCasillaDTO.class),
            Map.entry("RECLAMAR_ACCION", ReclamarAccionDTO.class),
            Map.entry("SOLICITAR_CATALOGO", GetCatalogoDTO.class),
            Map.entry("CATALOGO_DEVUELTO", CatalogoDevueltoDTO.class),
            Map.entry("SELECCIONAR_CARTA", SeleccionarCartaDTO.class),
            Map.entry("CARTA_ASIGNADA", CartaSeleccionadaDTO.class),
            Map.entry("PARTIDA_ARRANCADA", PartidaArrancadaDTO.class),
            Map.entry("PARTIDA_TERMINADA", PartidaTerminadaDTO.class),
            Map.entry("ESTADO", EstadoActualizadoDTO.class),
            Map.entry("ERROR", MensajeDTO.class),
            Map.entry("SOLICITAR_UNIRSE", SolicitudIngresoDTO.class),
            Map.entry("APROBAR_INGRESO", SolicitudIngresoDTO.class),
            Map.entry("RECHAZAR_INGRESO", SolicitudIngresoDTO.class),
            Map.entry("NO_DISPONIBLE", SolicitudIngresoDTO.class),
            Map.entry("SOLICITUD_RECHAZADA", SolicitudIngresoDTO.class),
            Map.entry("SALA_ACTUALIZADA", SolicitudIngresoDTO.class),
            Map.entry("INICIAR_PARTIDA", SolicitudIngresoDTO.class),
            // Por nombre simple de clase (tipoEvento)
            Map.entry(ObtenerAvataresDTO.class.getSimpleName(), ObtenerAvataresDTO.class),
            Map.entry(AvataresDisponiblesDTO.class.getSimpleName(), AvataresDisponiblesDTO.class),
            Map.entry(RegistrarJugadorDTO.class.getSimpleName(), RegistrarJugadorDTO.class),
            Map.entry(JugadorRegistradoDTO.class.getSimpleName(), JugadorRegistradoDTO.class),
            Map.entry(ConfigurarPartidaDTO.class.getSimpleName(), ConfigurarPartidaDTO.class),
            Map.entry(PartidaDisponibleDTO.class.getSimpleName(), PartidaDisponibleDTO.class),
            Map.entry(ErrorJugadorDTO.class.getSimpleName(), ErrorJugadorDTO.class),
            Map.entry(TarjetaCantadaDTO.class.getSimpleName(), TarjetaCantadaDTO.class),
            Map.entry(TarjetaTiradaDTO.class.getSimpleName(), TarjetaTiradaDTO.class),
            Map.entry(CasillaMarcadaDTO.class.getSimpleName(), CasillaMarcadaDTO.class),
            Map.entry(AccionReclamadaDTO.class.getSimpleName(), AccionReclamadaDTO.class),
            Map.entry(MarcarCasillaDTO.class.getSimpleName(), MarcarCasillaDTO.class),
            Map.entry(ReclamarAccionDTO.class.getSimpleName(), ReclamarAccionDTO.class),
            Map.entry(GetCatalogoDTO.class.getSimpleName(), GetCatalogoDTO.class),
            Map.entry(CatalogoDevueltoDTO.class.getSimpleName(), CatalogoDevueltoDTO.class),
            Map.entry(SeleccionarCartaDTO.class.getSimpleName(), SeleccionarCartaDTO.class),
            Map.entry(CartaSeleccionadaDTO.class.getSimpleName(), CartaSeleccionadaDTO.class),
            Map.entry(PartidaArrancadaDTO.class.getSimpleName(), PartidaArrancadaDTO.class),
            Map.entry(PartidaTerminadaDTO.class.getSimpleName(), PartidaTerminadaDTO.class),
            Map.entry(EstadoActualizadoDTO.class.getSimpleName(), EstadoActualizadoDTO.class),
            Map.entry(SolicitudIngresoDTO.class.getSimpleName(), SolicitudIngresoDTO.class),
            Map.entry(MensajeDTO.class.getSimpleName(), MensajeDTO.class)
    );

    private final Gson gsonPlano = new GsonBuilder().create();

    @Override
    public void write(JsonWriter out, MensajeDTO value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        String tipo = value.getTipoRed();
        if (tipo == null || tipo.isBlank()) {
            throw new SerializacionException("El mensaje debe especificar un TipoMensaje válido.");
        }
        JsonObject objeto = gsonPlano.toJsonTree(value, value.getClass()).getAsJsonObject();
        objeto.addProperty(CAMPO_TIPO, tipo);
        objeto.addProperty(CAMPO_TIPO_EVENTO, value.getClass().getSimpleName());
        gsonPlano.toJson(objeto, out);
    }

    @Override
    public MensajeDTO read(JsonReader in) throws IOException {
        JsonElement elemento = JsonParser.parseReader(in);
        if (elemento == null || !elemento.isJsonObject()) {
            throw new JsonParseException("El JSON recibido no representa un objeto MensajeDTO válido.");
        }
        JsonObject objeto = elemento.getAsJsonObject();
        Class<? extends MensajeDTO> claseDestino = resolverClase(objeto);
        if (claseDestino == null) {
            throw new JsonParseException("El mensaje deserializado no contiene un TipoMensaje válido.");
        }
        MensajeDTO resultado = gsonPlano.fromJson(objeto, claseDestino);
        if (resultado == null || resultado.getTipoMensaje() == null) {
            throw new JsonParseException("El mensaje deserializado no contiene un TipoMensaje válido.");
        }
        return resultado;
    }

    private Class<? extends MensajeDTO> resolverClase(JsonObject objeto) {
        if (objeto.has(CAMPO_TIPO_EVENTO) && objeto.get(CAMPO_TIPO_EVENTO).isJsonPrimitive()) {
            Class<? extends MensajeDTO> porNombre = REGISTRO_POR_DEFECTO.get(objeto.get(CAMPO_TIPO_EVENTO).getAsString());
            if (porNombre != null) {
                return porNombre;
            }
        }
        if (objeto.has(CAMPO_TIPO) && objeto.get(CAMPO_TIPO).isJsonPrimitive()) {
            Class<? extends MensajeDTO> porTipo = REGISTRO_POR_DEFECTO.get(objeto.get(CAMPO_TIPO).getAsString());
            if (porTipo != null) {
                return porTipo;
            }
        }
        if (objeto.has(CAMPO_TIPO_MENSAJE) && objeto.get(CAMPO_TIPO_MENSAJE).isJsonPrimitive()) {
            return REGISTRO_POR_DEFECTO.get(objeto.get(CAMPO_TIPO_MENSAJE).getAsString());
        }
        return null;
    }
}
