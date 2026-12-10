package dtos;

import com.mycompany.loteria_comun.enums.NombreDificultad;

/**
 * Evento global ligero emitido por el Blackboard cuando el anfitrión configura
 * la partida y ésta pasa al estado DISPONIBLE.
 */
public class PartidaDisponibleDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "PARTIDA_DISPONIBLE";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private boolean disponible;
    private NombreDificultad dificultad;
    private int maxJugadores;
    private String anfitrion;

    public PartidaDisponibleDTO() {
    }

    public PartidaDisponibleDTO(boolean disponible, NombreDificultad dificultad, int maxJugadores, String anfitrion) {
        this(null, null, disponible, dificultad, maxJugadores, anfitrion);
    }

    public PartidaDisponibleDTO(String idCliente, String idClienteDestino, boolean disponible,
            NombreDificultad dificultad, int maxJugadores, String anfitrion) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.disponible = disponible;
        this.dificultad = dificultad;
        this.maxJugadores = maxJugadores;
        this.anfitrion = anfitrion;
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
