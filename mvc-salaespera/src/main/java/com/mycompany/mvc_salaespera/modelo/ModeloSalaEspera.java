package com.mycompany.mvc_salaespera.modelo;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.mvc_salaespera.interfaces.IControlModeloSala;
import com.mycompany.mvc_salaespera.interfaces.IModeloSalaEspera;
import com.mycompany.mvc_salaespera.interfaces.IObserverSalaEspera;
import dispatcher.IDispatcher;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.SolicitudIngresoDTO;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 * Modelo de la sala de espera (CU 2): mantiene los jugadores en sala, encola
 * las solicitudes entrantes de ingreso y despacha las decisiones del anfitrión.
 */
public class ModeloSalaEspera implements IModeloSalaEspera, IControlModeloSala, IReceptorExterno {

    private final IDispatcher dispatcher;
    private final ISerializadora serializadora;
    private final String ipServidor;
    private final int puertoServidor;
    private volatile String ipLocal;
    private volatile int puertoLocal;

    private final Object lockEstado = new Object();
    private volatile Long idJugadorLocal;
    private volatile List<JugadorDTO> jugadoresEnSala;
    private final Deque<JugadorDTO> colaSolicitudes = new ConcurrentLinkedDeque<>();
    private volatile JugadorDTO solicitudPendiente;
    private volatile boolean partidaIniciada;
    private final List<IObserverSalaEspera> observadores = new CopyOnWriteArrayList<>();

    public ModeloSalaEspera(IDispatcher dispatcher, ISerializadora serializadora) {
        this(dispatcher, serializadora, null, -1, (Long) null, List.of());
    }

    public ModeloSalaEspera(
            IDispatcher dispatcher,
            ISerializadora serializadora,
            String ipServidor,
            int puertoServidor,
            Long idJugadorLocal) {
        this(dispatcher, serializadora, ipServidor, puertoServidor, idJugadorLocal, List.of());
    }

    public ModeloSalaEspera(
            IDispatcher dispatcher,
            ISerializadora serializadora,
            String ipServidor,
            int puertoServidor,
            JugadorDTO jugadorLocal) {
        this(
                dispatcher,
                serializadora,
                ipServidor,
                puertoServidor,
                jugadorLocal != null ? jugadorLocal.getId() : null,
                jugadorLocal != null ? List.of(jugadorLocal) : List.of()
        );
    }

    public ModeloSalaEspera(
            IDispatcher dispatcher,
            ISerializadora serializadora,
            String ipServidor,
            int puertoServidor,
            Long idJugadorLocal,
            List<JugadorDTO> jugadoresIniciales) {
        this.dispatcher = dispatcher;
        this.serializadora = serializadora;
        this.ipServidor = ipServidor;
        this.puertoServidor = puertoServidor;
        this.idJugadorLocal = idJugadorLocal;
        this.jugadoresEnSala = copiarJugadores(jugadoresIniciales);
    }

    public void setIdJugadorLocal(Long idJugadorLocal) {
        this.idJugadorLocal = idJugadorLocal;
    }

    public Long getIdJugadorLocal() {
        return idJugadorLocal;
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

    public void setJugadoresEnSala(List<JugadorDTO> jugadoresEnSala) {
        synchronized (lockEstado) {
            this.jugadoresEnSala = copiarJugadores(jugadoresEnSala);
            removerYaIngresadosDeCola();
            this.solicitudPendiente = colaSolicitudes.peekFirst();
        }
        notificarSubs();
    }

    @Override
    public List<JugadorDTO> getJugadoresEnSala() {
        return jugadoresEnSala;
    }

    @Override
    public JugadorDTO getSolicitudPendiente() {
        return solicitudPendiente;
    }

    @Override
    public boolean isPartidaIniciada() {
        return partidaIniciada;
    }

    @Override
    public void suscribir(IObserverSalaEspera o) {
        if (o != null && !observadores.contains(o)) {
            observadores.add(o);
        }
    }

    public void notificarSubs() {
        for (IObserverSalaEspera observador : observadores) {
            observador.update(this);
        }
    }

    @Override
    public void aprobarSolicitud(Long idJugador) {
        procesarDecisionSolicitud(idJugador, TipoMensaje.APROBAR_INGRESO);
    }

    @Override
    public void rechazarSolicitud(Long idJugador) {
        procesarDecisionSolicitud(idJugador, TipoMensaje.RECHAZAR_INGRESO);
    }

    private static final int MIN_JUGADORES_INICIO = 2;

    @Override
    public void iniciarPartida() {
        List<JugadorDTO> salaActual;
        Long idEmisor;
        synchronized (lockEstado) {
            if (this.jugadoresEnSala == null || this.jugadoresEnSala.size() < MIN_JUGADORES_INICIO) {
                return;
            }
            this.partidaIniciada = true;
            salaActual = this.jugadoresEnSala;
            idEmisor = resolverIdEmisor();
        }
        SolicitudIngresoDTO dto = new SolicitudIngresoDTO(TipoMensaje.INICIAR_PARTIDA);
        dto.setIdEmisor(idEmisor);
        dto.setJugadoresEnSala(salaActual);
        aplicarOrigenSolicitud(dto);
        despachar(dto);
    }

    @Override
    public void update(byte[] mensaje) {
        if (mensaje == null || mensaje.length == 0 || serializadora == null) {
            return;
        }
        MensajeDTO evento;
        try {
            evento = serializadora.deserializar(mensaje);
        } catch (RuntimeException ex) {
            return;
        }
        if (!(evento instanceof SolicitudIngresoDTO dto) || dto.getTipoMensaje() == null) {
            return;
        }
        switch (dto.getTipoMensaje()) {
            case SOLICITAR_UNIRSE -> {
                procesarSolicitudEntrante(dto);
                notificarSubs();
            }
            case SALA_ACTUALIZADA -> {
                procesarSalaActualizada(dto);
                notificarSubs();
            }
            case INICIAR_PARTIDA -> {
                synchronized (lockEstado) {
                    this.partidaIniciada = true;
                    if (dto.getJugadoresEnSala() != null && !dto.getJugadoresEnSala().isEmpty()) {
                        this.jugadoresEnSala = copiarJugadores(dto.getJugadoresEnSala());
                        removerYaIngresadosDeCola();
                        this.solicitudPendiente = colaSolicitudes.peekFirst();
                    }
                }
                notificarSubs();
            }
            default -> {
            }
        }
    }

    private void procesarDecisionSolicitud(Long idJugador, TipoMensaje tipo) {
        if (idJugador == null) {
            return;
        }
        JugadorDTO solicitante;
        List<JugadorDTO> salaActual;
        Long idEmisor;
        synchronized (lockEstado) {
            JugadorDTO encontrado = buscarSolicitantePorId(idJugador);
            solicitante = encontrado != null ? encontrado : new JugadorDTO(idJugador, null, null, false);
            colaSolicitudes.removeIf(candidato -> candidato != null && idJugador.equals(candidato.getId()));
            this.solicitudPendiente = colaSolicitudes.peekFirst();
            salaActual = this.jugadoresEnSala;
            idEmisor = resolverIdEmisor();
        }
        SolicitudIngresoDTO dto = new SolicitudIngresoDTO(tipo);
        dto.setIdEmisor(idEmisor);
        dto.setSolicitante(solicitante);
        dto.setJugadoresEnSala(salaActual);
        aplicarOrigenSolicitud(dto);
        despachar(dto);
        notificarSubs();
    }

    private void aplicarOrigenSolicitud(SolicitudIngresoDTO dto) {
        String ipOrigen = this.ipLocal;
        int puertoOrigen = this.puertoLocal;
        if (ipOrigen != null && !ipOrigen.isBlank() && puertoOrigen > 0) {
            dto.setIp(ipOrigen);
            dto.setPuerto(puertoOrigen);
            dto.setIdCliente(ipOrigen + ":" + puertoOrigen);
        } else {
            dto.setIp(ipServidor);
            dto.setPuerto(puertoServidor);
        }
    }

    private void procesarSolicitudEntrante(SolicitudIngresoDTO dto) {
        synchronized (lockEstado) {
            if (dto.getJugadoresEnSala() != null && !dto.getJugadoresEnSala().isEmpty()) {
                this.jugadoresEnSala = copiarJugadores(dto.getJugadoresEnSala());
            }
            JugadorDTO solicitante = dto.getSolicitante();
            if (solicitante != null && !existeEnCola(solicitante.getId())) {
                colaSolicitudes.addLast(solicitante);
            }
            this.solicitudPendiente = colaSolicitudes.peekFirst();
        }
    }

    private void procesarSalaActualizada(SolicitudIngresoDTO dto) {
        synchronized (lockEstado) {
            this.jugadoresEnSala = copiarJugadores(dto.getJugadoresEnSala());
            removerYaIngresadosDeCola();
            this.solicitudPendiente = colaSolicitudes.peekFirst();
        }
    }

    private void despachar(SolicitudIngresoDTO dto) {
        if (serializadora == null || dispatcher == null) {
            return;
        }
        byte[] datos = serializadora.serializar(dto);
        if (ipServidor != null && !ipServidor.isBlank() && puertoServidor > 0) {
            dispatcher.enviar(datos, ipServidor, puertoServidor);
        } else {
            dispatcher.enviar(datos);
        }
    }

    private Long resolverIdEmisor() {
        Long idLocal = this.idJugadorLocal;
        if (idLocal != null) {
            return idLocal;
        }
        List<JugadorDTO> sala = this.jugadoresEnSala;
        if (sala != null) {
            for (JugadorDTO jugador : sala) {
                if (jugador != null && jugador.getId() != null) {
                    return jugador.getId();
                }
            }
        }
        return null;
    }

    private JugadorDTO buscarSolicitantePorId(Long idJugador) {
        if (idJugador == null) {
            return null;
        }
        for (JugadorDTO candidato : colaSolicitudes) {
            if (candidato != null && idJugador.equals(candidato.getId())) {
                return candidato;
            }
        }
        return null;
    }

    private boolean existeEnCola(Long idJugador) {
        return idJugador != null && buscarSolicitantePorId(idJugador) != null;
    }

    private void removerYaIngresadosDeCola() {
        List<JugadorDTO> sala = this.jugadoresEnSala;
        if (sala == null || sala.isEmpty() || colaSolicitudes.isEmpty()) {
            return;
        }
        Set<Long> idsEnSala = new HashSet<>();
        for (JugadorDTO jugador : sala) {
            if (jugador != null && jugador.getId() != null) {
                idsEnSala.add(jugador.getId());
            }
        }
        if (!idsEnSala.isEmpty()) {
            colaSolicitudes.removeIf(candidato -> candidato != null
                    && candidato.getId() != null
                    && idsEnSala.contains(candidato.getId()));
        }
    }

    private static List<JugadorDTO> copiarJugadores(List<JugadorDTO> origen) {
        if (origen == null || origen.isEmpty()) {
            return List.of();
        }
        List<JugadorDTO> limpia = new ArrayList<>(origen.size());
        for (JugadorDTO jugador : origen) {
            if (jugador != null) {
                limpia.add(jugador);
            }
        }
        return List.copyOf(limpia);
    }
}
