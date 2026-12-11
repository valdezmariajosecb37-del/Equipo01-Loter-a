package dtos;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import java.io.Serializable;
import java.util.List;

/**
 * Instantánea del estado compartido del Blackboard (Dominio) enviada a las vistas.
 *
 * @author maria
 */
public class DominioDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private JugadorDTO ganador;
    private JugadorDTO jugadorNotificado;
    private PartidaDTO partida;
    private TarjetaDTO tarjetaActual;
    private String mensajeError;
    private String codigoError;
    private Long idJugadorError;
    private boolean partidaTerminada;
    private EstadoPartida estado;
    private TipoMensaje tipoEvento;
    private List<JugadorDTO> jugadores;
    private CatalogoCartasDTO catalogo;

    public DominioDTO() {
    }

    public DominioDTO(PartidaDTO partida, TarjetaDTO tarjetaActual, String mensajeError, boolean partidaTerminada) {
        this(null, partida, tarjetaActual, mensajeError, partidaTerminada,
                partidaTerminada ? EstadoPartida.TERMINADA : EstadoPartida.EN_CURSO);
    }

    public DominioDTO(JugadorDTO ganador, PartidaDTO partida, TarjetaDTO tarjetaActual,
            String mensajeError, boolean partidaTerminada, EstadoPartida estado) {
        this.ganador = ganador;
        this.partida = partida;
        this.tarjetaActual = tarjetaActual;
        this.mensajeError = mensajeError;
        this.partidaTerminada = partidaTerminada;
        this.estado = estado;
    }

    public JugadorDTO getGanador() {
        return ganador;
    }

    public void setGanador(JugadorDTO ganador) {
        this.ganador = ganador;
    }

    public PartidaDTO getPartida() {
        return partida;
    }

    public void setPartida(PartidaDTO partida) {
        this.partida = partida;
    }

    public TarjetaDTO getTarjetaActual() {
        return tarjetaActual;
    }

    public void setTarjetaActual(TarjetaDTO tarjetaActual) {
        this.tarjetaActual = tarjetaActual;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public String getCodigoError() {
        return codigoError;
    }

    public void setCodigoError(String codigoError) {
        this.codigoError = codigoError;
    }

    public Long getIdJugadorError() {
        return idJugadorError;
    }

    public void setIdJugadorError(Long idJugadorError) {
        this.idJugadorError = idJugadorError;
    }

    public boolean isPartidaTerminada() {
        return partidaTerminada;
    }

    public void setPartidaTerminada(boolean partidaTerminada) {
        this.partidaTerminada = partidaTerminada;
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    public void setEstado(EstadoPartida estado) {
        this.estado = estado;
    }
    
    public JugadorDTO getJugadorNotificado(){
        return jugadorNotificado;
    }
    
    public void setJugadorNotificado(JugadorDTO j){
        this.jugadorNotificado = j;
    }
    
    public TipoMensaje getTipoEvento(){
        return tipoEvento;
    }
    
    public void setTipoEvento(TipoMensaje t){
        this.tipoEvento = t;
    }
    
    public List<JugadorDTO> getJugadores(){
        return jugadores;
    }
    
    public void setJugadores(List<JugadorDTO> jugadores){
        this.jugadores = jugadores;
    }
    
    public CatalogoCartasDTO getCatalogoCartas(){
        return this.catalogo;
    }
    
    public void setCatalogo(CatalogoCartasDTO c){
        this.catalogo = c;
    }
}
