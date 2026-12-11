package dtos;

import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Evento global ligero emitido por el Blackboard cuando el anfitrión configura
 * la partida y ésta pasa al estado DISPONIBLE.
 */
public class PartidaDisponibleDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "PARTIDA_DISPONIBLE";

    private boolean disponible;
    private NombreDificultad dificultad;
    private int maxJugadores;
    private String anfitrion;

    public PartidaDisponibleDTO() {
        super(TipoMensaje.PARTIDA_DISPONIBLE);
    }

    public PartidaDisponibleDTO(boolean disponible, NombreDificultad dificultad, int maxJugadores, String anfitrion) {
        this(null, null, disponible, dificultad, maxJugadores, anfitrion);
    }

    public PartidaDisponibleDTO(String idCliente, String idClienteDestino, boolean disponible,
            NombreDificultad dificultad, int maxJugadores, String anfitrion) {
        super(TipoMensaje.PARTIDA_DISPONIBLE);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.disponible = disponible;
        this.dificultad = dificultad;
        this.maxJugadores = maxJugadores;
        this.anfitrion = anfitrion;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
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

    public String getAnfitrion() {
        return anfitrion;
    }

    public void setAnfitrion(String anfitrion) {
        this.anfitrion = anfitrion;
    }
}
