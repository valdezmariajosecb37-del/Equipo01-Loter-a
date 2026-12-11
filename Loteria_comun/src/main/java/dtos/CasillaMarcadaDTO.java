package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Evento de casilla marcada en la partida.
 *
 * @author maria
 */
public class CasillaMarcadaDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "CASILLA_MARCADA";

    private JugadorDTO jugador;
    private Long idJugador;
    private int fila;
    private int columna;
    private boolean valida;

    public CasillaMarcadaDTO() {
        super(TipoMensaje.CASILLA_MARCADA);
    }

    public CasillaMarcadaDTO(JugadorDTO j) {
        super(TipoMensaje.CASILLA_MARCADA);
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
    }

    public CasillaMarcadaDTO(TipoMensaje tipoMensaje, String detalleMensaje, JugadorDTO j) {
        super(tipoMensaje, detalleMensaje);
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
    }

    public CasillaMarcadaDTO(Long idJugador, int fila, int columna, boolean valida) {
        super(TipoMensaje.CASILLA_MARCADA);
        this.idJugador = idJugador;
        this.fila = fila;
        this.columna = columna;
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

    public int getFila() {
        return fila;
    }

    public void setFila(int fila) {
        this.fila = fila;
    }

    public int getColumna() {
        return columna;
    }

    public void setColumna(int columna) {
        this.columna = columna;
    }

    public boolean isValida() {
        return valida;
    }

    public void setValida(boolean valida) {
        this.valida = valida;
    }
}
