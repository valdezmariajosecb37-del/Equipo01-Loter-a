package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import java.util.List;

/**
 * Evento utilizado en el flujo de solicitud, evaluación y actualización de ingreso a partida (CU 2).
 */
public class SolicitudIngresoDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;

    private JugadorDTO solicitante;
    private List<JugadorDTO> jugadoresEnSala;
    private String ip;
    private int puerto;

    public SolicitudIngresoDTO() {
    }

    public SolicitudIngresoDTO(TipoMensaje tipoMensaje) {
        super(tipoMensaje);
    }

    public SolicitudIngresoDTO(TipoMensaje tipoMensaje, String detalleMensaje) {
        super(tipoMensaje, detalleMensaje);
    }

    public SolicitudIngresoDTO(TipoMensaje tipoMensaje, JugadorDTO solicitante, String ip, int puerto) {
        this(tipoMensaje, null, null, solicitante, null, ip, puerto);
    }

    public SolicitudIngresoDTO(
            TipoMensaje tipoMensaje,
            JugadorDTO solicitante,
            List<JugadorDTO> jugadoresEnSala,
            String ip,
            int puerto) {
        this(tipoMensaje, null, null, solicitante, jugadoresEnSala, ip, puerto);
    }

    public SolicitudIngresoDTO(
            TipoMensaje tipoMensaje,
            String detalleMensaje,
            JugadorDTO solicitante,
            List<JugadorDTO> jugadoresEnSala,
            String ip,
            int puerto) {
        this(tipoMensaje, detalleMensaje, null, solicitante, jugadoresEnSala, ip, puerto);
    }

    public SolicitudIngresoDTO(
            TipoMensaje tipoMensaje,
            String detalleMensaje,
            Long idEmisor,
            JugadorDTO solicitante,
            List<JugadorDTO> jugadoresEnSala,
            String ip,
            int puerto) {
        super(tipoMensaje, detalleMensaje, idEmisor);
        this.solicitante = solicitante;
        this.jugadoresEnSala = jugadoresEnSala;
        this.ip = ip;
        this.puerto = puerto;
    }

    public JugadorDTO getSolicitante() {
        return solicitante;
    }

    public void setSolicitante(JugadorDTO solicitante) {
        this.solicitante = solicitante;
    }

    public List<JugadorDTO> getJugadoresEnSala() {
        return jugadoresEnSala;
    }

    public void setJugadoresEnSala(List<JugadorDTO> jugadoresEnSala) {
        this.jugadoresEnSala = jugadoresEnSala;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public int getPuerto() {
        return puerto;
    }

    public void setPuerto(int puerto) {
        this.puerto = puerto;
    }
}
