package dtos;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import java.util.List;

/**
 * Evento de acción reclamada en la partida.
 *
 * @author maria
 */
public class AccionReclamadaDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "ACCION_RECLAMADA";

    private JugadorDTO jugador;
    private Long idJugador;
    private NombreAccion accion;
    private int puntaje;
    private boolean valida;
    private List<AccionDTO> acciones;

    public AccionReclamadaDTO() {
        super(TipoMensaje.ACCION_RECLAMADA);
    }

    public AccionReclamadaDTO(NombreAccion a, JugadorDTO j) {
        super(TipoMensaje.ACCION_RECLAMADA);
        this.accion = a;
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
    }

    public AccionReclamadaDTO(TipoMensaje tipoMensaje, String detalleMensaje, NombreAccion a,
            JugadorDTO j, List<AccionDTO> acciones) {
        super(tipoMensaje, detalleMensaje);
        this.accion = a;
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
        this.acciones = acciones;
    }

    public AccionReclamadaDTO(Long idJugador, NombreAccion accion, int puntaje, boolean valida) {
        super(TipoMensaje.ACCION_RECLAMADA);
        this.idJugador = idJugador;
        this.accion = accion;
        this.puntaje = puntaje;
        this.valida = valida;
    }

    public JugadorDTO getJugador() {
        return jugador;
    }

    public void setJugador(JugadorDTO j) {
        this.jugador = j;
    }

    public Long getIdJugador() {
        return idJugador != null ? idJugador : (jugador != null ? jugador.getId() : null);
    }

    public void setIdJugador(Long idJugador) {
        this.idJugador = idJugador;
    }

    public NombreAccion getAccion() {
        return accion;
    }

    public void setAccion(NombreAccion a) {
        this.accion = a;
    }

    public int getPuntaje() {
        return puntaje;
    }

    public void setPuntaje(int puntaje) {
        this.puntaje = puntaje;
    }

    public boolean isValida() {
        return valida;
    }

    public void setValida(boolean valida) {
        this.valida = valida;
    }

    public List<AccionDTO> getAcciones() {
        return acciones;
    }

    public void setAcciones(List<AccionDTO> acciones) {
        this.acciones = acciones;
    }
}
