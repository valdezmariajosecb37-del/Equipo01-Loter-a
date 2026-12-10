/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.MVCJugarTurno;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import dominio.Accion;
import dominio.Carta;
import dominio.Casilla;
import dominio.CatalogoLoteria;
import dominio.Jugador;
import dominio.Partida;
import dominio.Tarjeta;
import dtos.AccionDTO;
import dtos.CasillaDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import interfaz.ILoteria;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 *
 * @author maria
 */
public class ModeloTablero implements IModeloTablero {
    
    private final List<IObserverTablero> observadores = new ArrayList<>();
    private final ILoteria fachada;
    private final Partida partida;
    private final List<Casilla> casillas;
    private final List<Tarjeta> mazoGriton;
    private final String nombreJugadorLocal;
    private Long idJugadorLocal;

    private Tarjeta tarjetaActual;
    private String error = "";
    private Integer puntajeAcumulado = 0;
    private final List<JugadorDTO> rivales = new ArrayList<>();
    private boolean partidaTerminada = false;
    private String nombreGanador = "";
    // Mandarlo a negocio
    public static final int DURACION_TARJETA_SEGUNDOS = 10;
    private int indiceMazo = 0;
    private int segundosRestantes = DURACION_TARJETA_SEGUNDOS;
    
    public ModeloTablero(ILoteria loteria, String nombreJugadorLocal) {
        this.fachada = loteria;
        this.nombreJugadorLocal = nombreJugadorLocal;
        this.casillas = CatalogoLoteria.tablaAleatoria();
        this.mazoGriton = CatalogoLoteria.mazoBarajado();

        this.partida = new Partida(
                List.of(new Jugador(nombreJugadorLocal, "avatar_local")),
                new ArrayList<>()
        );
    }

    public void setIdJugadorLocal(Long idJugadorLocal) {
        this.idJugadorLocal = idJugadorLocal;
    }

    
    @Override
    public Tarjeta getTarjetaActual() {
        return tarjetaActual;
    }

    public void marcarCasilla(Casilla casilla) {
        if (fachada.marcarCasilla(casilla, tarjetaActual)) {
            casilla.setMarcada(true);
            error = "";
        } else {
            error = "La casilla seleccionada no coincide con la tarjeta cantada.";
        }
        notificarSubs();
    }

    public void obtenerCarta() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    public void reclamarPuntaje(Accion accion) {
        Accion real = encontrarAccion(accion.getNombre());
        if (real == null) {
            error = "La jugada seleccionada no está disponible.";
            notificarSubs();
            return;
        }
        if (fachada.reclamarPuntaje(real, getMarcadas())) {
            error = "";
            puntajeAcumulado += real.getPuntaje();
        } else {
            error = "No cumples con el patrón requerido o la jugada ya fue reclamada.";
        }
        notificarSubs();
    }

    private Accion encontrarAccion(String nombre) {
        for (Accion a : partida.getAcciones()) {
            if (a.getNombre().equalsIgnoreCase(nombre)) {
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

    public void setTarjetaActual(Tarjeta tarjeta) {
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
            String nombreTarjeta = dominioDTO.getTarjetaActual().getNombre() != null
                    ? dominioDTO.getTarjetaActual().getNombre().getEtiqueta()
                    : "";
            this.tarjetaActual = new Tarjeta(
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
                || dominioDTO.getEstado() == EstadoPartida.FINALIZADA;

        if (dominioDTO.getGanador() != null) {
            this.nombreGanador = dominioDTO.getGanador().getNombre();
        }

        if (dominioDTO.getPartida() != null) {
            if (dominioDTO.getPartida().getGanador() != null) {
                this.nombreGanador = dominioDTO.getPartida().getGanador().getNombre();
            }

            if (dominioDTO.getPartida().getAcciones() != null) {
                List<Accion> accionesActualizadas = new ArrayList<>();
                for (AccionDTO aDto : dominioDTO.getPartida().getAcciones()) {
                    if (aDto.getNombre() != null) {
                        accionesActualizadas.add(new Accion(
                                formatearNombreAccion(aDto.getNombre()),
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
            for (Casilla local : casillas) {
                if (local.getFila() == dto.getFila() && local.getColumna() == dto.getColumna()) {
                    local.setNumero(dto.getNumero());
                    if (dto.getNombre() != null) {
                        local.setNombre(dto.getNombre().getEtiqueta());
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

    public void gritarTarjeta() {
        if (indiceMazo >= mazoGriton.size()) {
            indiceMazo = 0;
        }
        tarjetaActual = mazoGriton.get(indiceMazo++);
        error = "";
        segundosRestantes = 5;
        notificarSubs();
    }

    @Override
    public List<Casilla> getCasillas() {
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
        for (Casilla c : casillas) {
            m[c.getFila()][c.getColumna()] = c.isMarcada();
        }
        return m;
    }

    @Override
    public List<Accion> getAcciones() {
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

    public void notificarSubs() {
        for (IObserverTablero obs : observadores) {
            obs.update(this);
        }
    }
}
