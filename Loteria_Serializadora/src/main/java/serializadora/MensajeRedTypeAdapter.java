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
import dtos.ConfigurarPartidaDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaArrancadaDTO;
import dtos.PartidaDisponibleDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import dtos.TarjetaCantadaDTO;
import java.io.IOException;
import java.util.Map;

/**
 * TypeAdapter de Gson que serializa y deserializa polimórficamente subclases
 * de {@link IMensajeRed} utilizando el campo discriminador ligero {@code tipo}.
 */
public class MensajeRedTypeAdapter extends TypeAdapter<IMensajeRed> {

    private static final String CAMPO_TIPO = "tipo";
    private static final String CAMPO_TIPO_MENSAJE_LEGADO = "tipoMensaje";
    private static final String CAMPO_TIPO_EVENTO_LEGADO = "tipoEvento";

    private static final Map<String, Class<? extends IMensajeRed>> REGISTRO_POR_DEFECTO = Map.ofEntries(
            Map.entry(ObtenerAvataresDTO.TIPO, ObtenerAvataresDTO.class),
            Map.entry(AvataresDisponiblesDTO.TIPO, AvataresDisponiblesDTO.class),
            Map.entry(RegistrarJugadorDTO.TIPO, RegistrarJugadorDTO.class),
            Map.entry(JugadorRegistradoDTO.TIPO, JugadorRegistradoDTO.class),
            Map.entry(ConfigurarPartidaDTO.TIPO, ConfigurarPartidaDTO.class),
            Map.entry(PartidaDisponibleDTO.TIPO, PartidaDisponibleDTO.class),
            Map.entry(ErrorJugadorDTO.TIPO, ErrorJugadorDTO.class),
            Map.entry(TarjetaCantadaDTO.TIPO, TarjetaCantadaDTO.class),
            Map.entry(CasillaMarcadaDTO.TIPO, CasillaMarcadaDTO.class),
            Map.entry(AccionReclamadaDTO.TIPO, AccionReclamadaDTO.class),
            Map.entry("MARCAR_CASILLA", MarcarCasillaDTO.class),
            Map.entry("RECLAMAR_ACCION", ReclamarAccionDTO.class),
            Map.entry("ESTADO", EstadoActualizadoDTO.class),
            Map.entry(SeleccionarCartaDTO.class.getSimpleName(), SeleccionarCartaDTO.class),
            Map.entry(CartaSeleccionadaDTO.class.getSimpleName(), CartaSeleccionadaDTO.class),
            Map.entry(PartidaArrancadaDTO.class.getSimpleName(), PartidaArrancadaDTO.class),
            Map.entry(MensajeDTO.class.getSimpleName(), MensajeDTO.class)
    );

    private final Map<String, Class<? extends IMensajeRed>> registroTipos;
    private final Gson gsonPlano = new GsonBuilder().create();

    public MensajeRedTypeAdapter() {
        this.registroTipos = REGISTRO_POR_DEFECTO;
    }

    @Override
    public void write(JsonWriter out, IMensajeRed value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        String tipo = value.getTipo();
        if (tipo == null || tipo.isBlank()) {
            throw new SerializacionException("El mensaje a serializar debe especificar su campo tipo.");
        }
        JsonObject objeto = gsonPlano.toJsonTree(value, value.getClass()).getAsJsonObject();
        objeto.addProperty(CAMPO_TIPO, tipo);
        Class<? extends IMensajeRed> clasePorTipo = registroTipos.get(tipo);
        if (clasePorTipo != value.getClass() && registroTipos.containsKey(value.getClass().getSimpleName())) {
            objeto.addProperty(CAMPO_TIPO_EVENTO_LEGADO, value.getClass().getSimpleName());
        }
        gsonPlano.toJson(objeto, out);
    }

    @Override
    public IMensajeRed read(JsonReader in) throws IOException {
        JsonElement elemento = JsonParser.parseReader(in);
        if (elemento == null || !elemento.isJsonObject()) {
            throw new JsonParseException("El JSON recibido no representa un objeto IMensajeRed válido.");
        }
        JsonObject objeto = elemento.getAsJsonObject();
        Class<? extends IMensajeRed> claseDestino = resolverClase(objeto);
        if (claseDestino == null) {
            throw new JsonParseException("El mensaje deserializado no contiene un campo 'tipo' reconocido.");
        }
        IMensajeRed resultado = gsonPlano.fromJson(objeto, claseDestino);
        if (resultado == null || resultado.getTipo() == null || resultado.getTipo().isBlank()) {
            throw new JsonParseException("El mensaje deserializado no contiene un tipo válido.");
        }
        return resultado;
    }

    private Class<? extends IMensajeRed> resolverClase(JsonObject objeto) {
        if (objeto.has(CAMPO_TIPO_EVENTO_LEGADO) && objeto.get(CAMPO_TIPO_EVENTO_LEGADO).isJsonPrimitive()) {
            String nombreClase = objeto.get(CAMPO_TIPO_EVENTO_LEGADO).getAsString();
            Class<? extends IMensajeRed> porNombre = registroTipos.get(nombreClase);
            if (porNombre != null) {
                return porNombre;
            }
        }
        if (objeto.has(CAMPO_TIPO) && objeto.get(CAMPO_TIPO).isJsonPrimitive()) {
            Class<? extends IMensajeRed> porTipo = registroTipos.get(objeto.get(CAMPO_TIPO).getAsString());
            if (porTipo != null) {
                return porTipo;
            }
        }
        if (objeto.has(CAMPO_TIPO_MENSAJE_LEGADO) && objeto.get(CAMPO_TIPO_MENSAJE_LEGADO).isJsonPrimitive()) {
            return registroTipos.get(objeto.get(CAMPO_TIPO_MENSAJE_LEGADO).getAsString());
        }
        return null;
    }
}
