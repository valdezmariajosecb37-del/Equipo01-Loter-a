package dtos;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import java.util.Map;

/**
 * Comando ligero enviado por el anfitrión para configurar la dificultad, el máximo
 * de jugadores y los puntajes de las acciones de la partida.
 */
public class ConfigurarPartidaDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "CONFIGURAR_PARTIDA";

    private Long idAnfitrion;
    private NombreDificultad dificultad;
    private int maxJugadores;
    private Map<NombreAccion, Integer> acciones;

    public ConfigurarPartidaDTO() {
        super(TipoMensaje.CONFIGURAR_PARTIDA);
    }

    public ConfigurarPartidaDTO(String idCliente, Long idAnfitrion, NombreDificultad dificultad,
            int maxJugadores, Map<NombreAccion, Integer> acciones) {
        this(idCliente, null, idAnfitrion, dificultad, maxJugadores, acciones);
    }

    public ConfigurarPartidaDTO(String idCliente, String idClienteDestino, Long idAnfitrion,
            NombreDificultad dificultad, int maxJugadores, Map<NombreAccion, Integer> acciones) {
        super(TipoMensaje.CONFIGURAR_PARTIDA);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.idAnfitrion = idAnfitrion;
        this.dificultad = dificultad;
        this.maxJugadores = maxJugadores;
        this.acciones = acciones;
    }

    public Long getIdAnfitrion() {
        return idAnfitrion;
    }

    public void setIdAnfitrion(Long idAnfitrion) {
        this.idAnfitrion = idAnfitrion;
    }

    public NombreDificultad getDificultad() {
        return dificultad;
    }

    public void setDificultad(NombreDificultad dificultad) {
        this.dificultad = dificultad;
    }

    public int getMaxJugadores() {
        return maxJugadores;
    }

    public void setMaxJugadores(int maxJugadores) {
        this.maxJugadores = maxJugadores;
    }

    public Map<NombreAccion, Integer> getAcciones() {
        return acciones;
    }

    public void setAcciones(Map<NombreAccion, Integer> acciones) {
        this.acciones = acciones;
    }
}
