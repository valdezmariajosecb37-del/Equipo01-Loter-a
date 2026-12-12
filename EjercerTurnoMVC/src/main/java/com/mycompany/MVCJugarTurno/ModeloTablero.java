/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.MVCJugarTurno;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreTarjeta;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dispatcher.IDispatcher;
import dtos.AccionDTO;
import dtos.AccionReclamadaDTO;
import dtos.CartaDTO;
import dtos.CasillaDTO;
import dtos.CasillaMarcadaDTO;
import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.JugadorDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.PartidaDTO;
import dtos.PartidaTerminadaDTO;
import dtos.ReclamarAccionDTO;
import dtos.TarjetaDTO;
import dtos.TarjetaTiradaDTO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 *
 * @author maria
 */
public class ModeloTablero implements IModeloTablero, IReceptorExterno {
    
    private final List<IObserverTablero> observadores = new CopyOnWriteArrayList<>();
    private final PartidaDTO partida;
    private final List<CasillaDTO> casillas;
    private ISerializadora serializadora;
    private IDispatcher dispatcher;
    private final String nombreJugadorLocal;
    private Long idJugadorLocal;
    private TarjetaDTO tarjetaActual;
    private String error = "";
    private final JugadorDTO jugador;
    private Integer puntajeAcumulado = 0;
    private final List<JugadorDTO> rivales = new ArrayList<>();
    private boolean partidaTerminada = false;
    private String nombreGanador = "";
    private String ip;
    private int puerto;
    private String ipLocal;
    private int puertoLocal;
    private TipoMensaje tipo;
    // Mandarlo a negocio
    public static final int DURACION_TARJETA_SEGUNDOS = 10;
    private int indiceMazo = 0;
    private int segundosRestantes = DURACION_TARJETA_SEGUNDOS;
    
    public ModeloTablero(String nombreJugadorLocal, JugadorDTO j, PartidaDTO p) {
        this.jugador = j;
        this.idJugadorLocal = j.getId();
        this.nombreJugadorLocal = nombreJugadorLocal;
        this.casillas = jugador.getDetalle().getCarta().getCasillas();
        this.partida = p;
    }

    public void setIdJugadorLocal(Long idJugadorLocal) {
        this.idJugadorLocal = idJugadorLocal;
    }
    
    public void setDispatcher(IDispatcher d){
        this.dispatcher = d;
    }
    
    public void setDestino(String ip, int puerto){
        this.ip = ip;
        this.puerto = puerto;
    }

    public void setDireccionLocal(String ipLocal, int puertoLocal) {
        this.ipLocal = ipLocal;
        this.puertoLocal = puertoLocal;
    }

    public String getIpLocal() {
        return ipLocal;
    }

    public int getPuertoLocal() {
        return puertoLocal;
    }

    public void setSerializadora(ISerializadora s){
        this.serializadora = s;
    }
    
    @Override
    public TarjetaDTO getTarjetaActual() {
        return tarjetaActual;
    }

    public void marcarCasilla(CasillaDTO casilla) {
        MarcarCasillaDTO dto = new MarcarCasillaDTO(casilla, jugador, "Marcar casilla");
        aplicarOrigenCliente(dto);
        dispatcher.enviar(serializadora.serializar(dto), ip, puerto);
        notificarSubs();
    }

    public void obtenerCarta() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    public void reclamarPuntaje(AccionDTO accion) {
        AccionDTO real = encontrarAccion(accion.getNombre());
        if (real == null) {
            error = "La jugada seleccionada no está disponible.";
            notificarSubs();
            return;
        }
        ReclamarAccionDTO dto = new ReclamarAccionDTO(accion.getNombre(), jugador, "Reclamar la acción.");
        aplicarOrigenCliente(dto);
        dispatcher.enviar(serializadora.serializar(dto), ip, puerto);
        notificarSubs();
    }

    private void aplicarOrigenCliente(MensajeDTO dto) {
        if (dto != null && ipLocal != null && !ipLocal.isBlank() && puertoLocal > 0) {
            dto.setIdCliente(ipLocal + ":" + puertoLocal);
        }
    }

    private AccionDTO encontrarAccion(NombreAccion nombre) {
        for (AccionDTO a : partida.getAcciones()) {
            if (a.getNombre().equals(nombre)) {
                return a;
            }
        }
        return null;
    }

    @Override
    public Integer consultarPuntaje() {
        return puntajeAcumulado;
    }
    
    @Override
    public void suscribir(IObserverTablero observador) {
        observadores.add(observador);
    }

    public void setTarjetaActual(TarjetaDTO tarjeta) {
        this.tarjetaActual = tarjeta;
        this.error = "";
        notificarSubs();
    }

    public void setError(String error) {
        this.error = error != null ? error : "";
        notificarSubs();
    }

    /**
     * Sincroniza el estado local del modelo MVC con el estado global recibido desde el Blackboard.
     *
     * @param dominioDTO estado global serializado desde el servidor
     */
    public void sincronizarDesdeBlackboard(DominioDTO dominioDTO) {
        if (dominioDTO == null) {
            return;
        }
        if (dominioDTO.getTarjetaActual() != null) {
            int nuevoNumero = dominioDTO.getTarjetaActual().getNumero();
            boolean cambioTarjeta = this.tarjetaActual == null || this.tarjetaActual.getNumero() != nuevoNumero;
            NombreTarjeta nombreTarjeta = dominioDTO.getTarjetaActual().getNombre() != null
                    ? dominioDTO.getTarjetaActual().getNombre() : NombreTarjeta.UNKNOWN;
            this.tarjetaActual = new TarjetaDTO(
                    nuevoNumero,
                    nombreTarjeta,
                    dominioDTO.getTarjetaActual().getImagen()
            );
            if (cambioTarjeta) {
                this.segundosRestantes = DURACION_TARJETA_SEGUNDOS;
            }
        }

        Long idDestino = dominioDTO.getIdJugadorError();
        if (idDestino == null || (idJugadorLocal != null && idDestino.equals(idJugadorLocal))) {
            this.error = dominioDTO.getMensajeError() != null ? dominioDTO.getMensajeError() : "";
        } else {
            this.error = "";
        }
        this.partidaTerminada = dominioDTO.isPartidaTerminada()
                || dominioDTO.getEstado() == EstadoPartida.TERMINADA
                || dominioDTO.getEstado() == EstadoPartida.FINALIZADA;

        if (dominioDTO.getGanador() != null) {
            this.nombreGanador = dominioDTO.getGanador().getNombre();
        }

        if (dominioDTO.getPartida() != null) {
            if (dominioDTO.getPartida().getGanador() != null) {
                this.nombreGanador = dominioDTO.getPartida().getGanador().getNombre();
            }

            if (dominioDTO.getPartida().getAcciones() != null) {
                List<AccionDTO> accionesActualizadas = new ArrayList<>();
                for (AccionDTO aDto : dominioDTO.getPartida().getAcciones()) {
                    if (aDto.getNombre() != null) {
                        accionesActualizadas.add(new AccionDTO(
                                aDto.getNombre(),
                                aDto.getPuntaje(),
                                aDto.isRealizada()
                        ));
                    }
                }
                partida.getAcciones().clear();
                partida.getAcciones().addAll(accionesActualizadas);
            }

            if (dominioDTO.getPartida().getJugadores() != null) {
                this.rivales.clear();
                for (JugadorDTO jDto : dominioDTO.getPartida().getJugadores()) {
                    if (esJugadorLocal(jDto)) {
                        if (jDto.getDetalle() != null) {
                            this.puntajeAcumulado = jDto.getDetalle().getPuntaje();
                            if (jDto.getDetalle().getCarta() != null
                                    && jDto.getDetalle().getCarta().getCasillas() != null) {
                                sincronizarCasillasLocales(jDto.getDetalle().getCarta().getCasillas());
                            }
                        }
                    } else {
                        this.rivales.add(jDto);
                    }
                }
            }
        }
        notificarSubs();
    }

    private void sincronizarCasillasLocales(List<CasillaDTO> casillasServidor) {
        for (CasillaDTO dto : casillasServidor) {
            for (CasillaDTO local : casillas) {
                if (local.getFila() == dto.getFila() && local.getColumna() == dto.getColumna()) {
                    local.setNumero(dto.getNumero());
                    if (dto.getNombre() != null) {
                        local.setNombre(dto.getNombre());
                    }
                    if (dto.getImagen() != null) {
                        local.setImagen(dto.getImagen());
                    }
                    local.setMarcada(dto.isMarcada());
                    break;
                }
            }
        }
    }

    private boolean esJugadorLocal(JugadorDTO jDto) {
        if (jDto == null) {
            return false;
        }
        if (idJugadorLocal != null && jDto.getId() != null) {
            return idJugadorLocal.equals(jDto.getId());
        }
        return jDto.getNombre() != null && jDto.getNombre().equalsIgnoreCase(nombreJugadorLocal);
    }

    private String formatearNombreAccion(com.mycompany.loteria_comun.enums.NombreAccion accion) {
        return accion != null ? accion.getEtiqueta() : "";
    }

    @Override
    public List<CasillaDTO> getCasillas() {
        return casillas;
    }

    @Override
    public String getError() {
        return error;
    }

    @Override
    public String getNombreJugadorLocal() {
        return nombreJugadorLocal;
    }

    @Override
    public boolean[][] getMarcadas() {
        boolean[][] m = new boolean[4][4];
        for (CasillaDTO c : casillas) {
            m[c.getFila()][c.getColumna()] = c.isMarcada();
        }
        return m;
    }

    @Override
    public List<AccionDTO> getAcciones() {
        return partida.getAcciones();
    }

    @Override
    public int getSegundosRestantes() {
        return segundosRestantes;
    }

    @Override
    public List<JugadorDTO> getRivales() {
        return Collections.unmodifiableList(rivales);
    }

    @Override
    public boolean isPartidaTerminada() {
        return partidaTerminada;
    }

    @Override
    public String getNombreGanador() {
        return nombreGanador;
    }

    public void setSegundosRestantes(int segundos) {
        this.segundosRestantes = segundos;
        notificarSubs();
    }

    @Override
    public void notificarSubs() {
        for (IObserverTablero obs : observadores) {
            obs.update(this);
        }
    }
    
    public void iniciarPartida(){
        partida.setEstado(EstadoPartida.EN_CURSO);
    }
    
    @Override
    public EstadoPartida getEstadoPartida(){
        return partida.getEstado();
    }

    @Override
    public void update(byte[] mensaje) {
        MensajeDTO m = serializadora.deserializar(mensaje);
        if(m == null) return;
        switch(m){
            case CasillaMarcadaDTO cm -> {
            JugadorDTO jActualizado = cm.getJugador();
            if (jActualizado != null) {
                if (esJugadorLocal(jActualizado)) {
                    if (jActualizado.getDetalle() != null && jActualizado.getDetalle().getCarta() != null) {
                        sincronizarCasillasLocales(jActualizado.getDetalle().getCarta().getCasillas());
                    }
                } else {
                    for (int i = 0; i < rivales.size(); i++) {
                        JugadorDTO r = rivales.get(i);
                        boolean mismoId = r.getId() != null && r.getId().equals(jActualizado.getId());
                        boolean mismoNombre = r.getNombre() != null && r.getNombre().equalsIgnoreCase(jActualizado.getNombre());
                            if (mismoId || mismoNombre) {
                            rivales.set(i, jActualizado);
                            break;
                        }
                    }
                }
                error = "";
            }
        }
        case AccionReclamadaDTO ar -> {
            JugadorDTO jActualizado = ar.getJugador();
            if (jActualizado != null && jActualizado.getDetalle() != null) {
                if (esJugadorLocal(jActualizado)) {
                    this.puntajeAcumulado = jActualizado.getDetalle().getPuntaje();
                } else {
                    for (int i = 0; i < rivales.size(); i++) {
                        if (rivales.get(i).getId().equals(jActualizado.getId())) {
                            rivales.set(i, jActualizado);
                            break;
                        }
                    }
                }
            }
            if (ar.getAcciones() != null) {
                partida.getAcciones().clear();
                partida.getAcciones().addAll(ar.getAcciones());
            }
            error = "El jugador " + ar.getJugador().getNombre() + " realizó " + formatearNombreAccion(ar.getAccion()); 
        }
        case PartidaTerminadaDTO pt -> {
            this.partidaTerminada = true;
            if (pt.getJugadores() != null) {
                JugadorDTO ganador = new JugadorDTO();
                int maxPuntaje = 0;
                for(JugadorDTO j : pt.getJugadores()){
                    if(j.getDetalle().getPuntaje() > maxPuntaje){
                        maxPuntaje = j.getDetalle().getPuntaje();
                        ganador = j;
                        }
                    }
                this.nombreGanador = ganador.getNombre();
                }
            }
            case TarjetaTiradaDTO tt -> { 
                tarjetaActual = tt.getTarjeta(); 
                segundosRestantes = DURACION_TARJETA_SEGUNDOS;
                error = "";
            }
            case EstadoActualizadoDTO eu -> {
                SwingUtilities.invokeLater(() -> sincronizarDesdeBlackboard(eu.getDominio()));
                return;
            }
            default -> {
                error = m.getDetalleMensaje();
                tipo = m.getTipo();
                notificarSubs();
            }
        }
        SwingUtilities.invokeLater(this::notificarSubs);
    }
    
    public void cargarRivalesDesdePartida() {
        if (partida != null && partida.getJugadores() != null) {
            this.rivales.clear();
            for (JugadorDTO jDto : partida.getJugadores()) {
                if (!esJugadorLocal(jDto)) {
                    this.rivales.add(jDto);
                }
            }
        }
    }
    
    @Override
    public CartaDTO getCartaJugador(){
        return jugador.getDetalle().getCarta();
    }
}
