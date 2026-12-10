package dtos;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.Map;

/**
 * Comando ligero enviado por el anfitrión para configurar la dificultad, el máximo
 * de jugadores y los puntajes de las acciones de la partida.
 */
public class ConfigurarPartidaDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "CONFIGURAR_PARTIDA";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private Long idAnfitrion;
    private NombreDificultad dificultad;
    private int maxJugadores;
    private Map<NombreAccion, Integer> acciones;

    public ConfigurarPartidaDTO() {
    }

    public ConfigurarPartidaDTO(String idCliente, Long idAnfitrion, NombreDificultad dificultad,
            int maxJugadores, Map<NombreAccion, Integer> acciones) {
        this(idCliente, null, idAnfitrion, dificultad, maxJugadores, acciones);
    }

    public ConfigurarPartidaDTO(String idCliente, String idClienteDestino, Long idAnfitrion,
            NombreDificultad dificultad, int maxJugadores, Map<NombreAccion, Integer> acciones) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.idAnfitrion = idAnfitrion;
        this.dificultad = dificultad;
        this.maxJugadores = maxJugadores;
        this.acciones = acciones;
    }

    @Override
    public String getTipo() {
        return tipo != null ? tipo : TIPO;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    @Override
    public String getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(String idCliente) {
        this.idCliente = idCliente;
    }

    @Override
    public String getIdClienteDestino() {
        return idClienteDestino;
    }

    public void setIdClienteDestino(String idClienteDestino) {
        this.idClienteDestino = idClienteDestino;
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
