package dtos;

/**
 * Evento ligero que informa el intento de marcado de una casilla por parte de un jugador.
 */
public class CasillaMarcadaDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "CASILLA_MARCADA";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private Long idJugador;
    private int fila;
    private int columna;
    private boolean valida;

    public CasillaMarcadaDTO() {
    }

    public CasillaMarcadaDTO(Long idJugador, int fila, int columna, boolean valida) {
        this.idJugador = idJugador;
        this.fila = fila;
        this.columna = columna;
        this.valida = valida;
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

    public Long getIdJugador() {
        return idJugador;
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
