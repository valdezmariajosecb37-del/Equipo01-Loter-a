package dtos;

import com.mycompany.loteria_comun.enums.NombreAccion;

/**
 * Evento ligero que informa el resultado de un reclamo de jugada en la partida.
 */
public class AccionReclamadaDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "ACCION_RECLAMADA";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private Long idJugador;
    private NombreAccion accion;
    private int puntaje;
    private boolean valida;

    public AccionReclamadaDTO() {
    }

    public AccionReclamadaDTO(Long idJugador, NombreAccion accion, int puntaje, boolean valida) {
        this.idJugador = idJugador;
        this.accion = accion;
        this.puntaje = puntaje;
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

    public NombreAccion getAccion() {
        return accion;
    }

    public void setAccion(NombreAccion accion) {
        this.accion = accion;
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
}
