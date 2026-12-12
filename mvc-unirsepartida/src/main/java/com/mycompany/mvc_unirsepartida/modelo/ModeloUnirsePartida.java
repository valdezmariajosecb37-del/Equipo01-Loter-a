package com.mycompany.mvc_unirsepartida.modelo;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.mvc_unirsepartida.interfaces.IControlModeloUnirse;
import com.mycompany.mvc_unirsepartida.interfaces.IModeloUnirsePartida;
import com.mycompany.mvc_unirsepartida.interfaces.IObserverUnirsePartida;
import dispatcher.IDispatcher;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.SolicitudIngresoDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;
import serializadora.SerializacionException;
import serializadora.SerializadoraFactory;

/**
 * Modelo del subsistema MVC Unirse a Partida.
 * Gestiona el envío de la solicitud de ingreso y la recepción de respuestas del servidor.
 */
public class ModeloUnirsePartida implements IModeloUnirsePartida, IControlModeloUnirse, IReceptorExterno {

    private static final String NOMBRE_POR_DEFECTO = "Jugador";
    private static final String AVATAR_POR_DEFECTO = "avatar_gallo";
    private static final String HOST_POR_DEFECTO = "127.0.0.1";
    private static final int PUERTO_SERVIDOR_POR_DEFECTO = 7000;
    private static final String MSG_NO_DISPONIBLE_DEFECTO = "La partida ya inició o está llena.";
    private static final String MSG_RECHAZADA_DEFECTO = "El anfitrión rechazó tu solicitud de ingreso.";

    private final IDispatcher dispatcher;
    private final ISerializadora serializadora;
    private final String ipServidor;
    private final int puertoServidor;
    private final String ipLocal;
    private volatile int puertoLocal;

    private final CopyOnWriteArrayList<IObserverUnirsePartida> observadores = new CopyOnWriteArrayList<>();

    private volatile boolean partidaDisponible = true;
    private volatile boolean solicitudAprobada = false;
    private volatile List<JugadorDTO> jugadoresEnSala = List.of();
    private volatile JugadorDTO solicitudPendiente;
    private volatile JugadorDTO jugadorLocal;
    private volatile String mensajeError;

    public ModeloUnirsePartida(IDispatcher dispatcher, ISerializadora serializadora) {
        this(dispatcher, serializadora, HOST_POR_DEFECTO, PUERTO_SERVIDOR_POR_DEFECTO, HOST_POR_DEFECTO, 0);
    }

    public ModeloUnirsePartida(
            IDispatcher dispatcher,
            ISerializadora serializadora,
            String ipServidor,
            int puertoServidor,
            String ipLocal,
            int puertoLocal) {
        this.dispatcher = dispatcher;
        this.serializadora = serializadora != null ? serializadora : SerializadoraFactory.crearSerializadora();
        this.ipServidor = (ipServidor != null && !ipServidor.isBlank()) ? ipServidor : HOST_POR_DEFECTO;
        this.puertoServidor = puertoServidor;
        this.ipLocal = (ipLocal != null && !ipLocal.isBlank()) ? ipLocal : HOST_POR_DEFECTO;
        this.puertoLocal = puertoLocal;
    }

    public void setPuertoLocal(int puertoLocal) {
        this.puertoLocal = puertoLocal;
    }

    public synchronized void setJugadorLocal(JugadorDTO jugadorLocal) {
        this.jugadorLocal = jugadorLocal;
    }

    public int getPuertoLocal() {
        return puertoLocal;
    }

    public String getIpLocal() {
        return ipLocal;
    }

    public String getIpServidor() {
        return ipServidor;
    }

    public int getPuertoServidor() {
        return puertoServidor;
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
    public JugadorDTO getJugadorLocal() {
        return jugadorLocal;
    }

    @Override
    public String getMensajeError() {
        return mensajeError;
    }

    @Override
    public boolean isPartidaDisponible() {
        return partidaDisponible;
    }

    @Override
    public boolean isSolicitudAprobada() {
        return solicitudAprobada;
    }

    @Override
    public void suscribir(IObserverUnirsePartida o) {
        if (o != null) {
            observadores.addIfAbsent(o);
        }
    }

    public void notificarSubs() {
        for (IObserverUnirsePartida observador : observadores) {
            observador.update(this);
        }
    }

    @Override
    public void solicitarUnirse(String nombre, String imagen) {
        String nombreFinal = (nombre == null || nombre.isBlank()) ? NOMBRE_POR_DEFECTO : nombre.trim();
        String imagenFinal = (imagen == null || imagen.isBlank()) ? AVATAR_POR_DEFECTO : imagen.trim();

        SolicitudIngresoDTO dto;
        synchronized (this) {
            this.partidaDisponible = true;
            this.solicitudAprobada = false;
            this.mensajeError = null;

            Long idExistente = this.jugadorLocal != null ? this.jugadorLocal.getId() : null;
            JugadorDTO solicitante = new JugadorDTO(idExistente, nombreFinal, imagenFinal, false);
            this.jugadorLocal = solicitante;
            this.solicitudPendiente = solicitante;

            dto = new SolicitudIngresoDTO(
                    TipoMensaje.SOLICITAR_UNIRSE,
                    null,
                    solicitante.getId(),
                    solicitante,
                    null,
                    ipLocal,
                    puertoLocal
            );
        }

        if (dispatcher != null && serializadora != null) {
            byte[] datos = serializadora.serializar(dto);
            dispatcher.enviar(datos, ipServidor, puertoServidor);
        }
    }

    @Override
    public void update(byte[] mensaje) {
        if (mensaje == null || mensaje.length == 0 || serializadora == null) {
            return;
        }
        final MensajeDTO msg;
        try {
            msg = serializadora.deserializar(mensaje);
        } catch (SerializacionException ex) {
            return;
        }
        if (!(msg instanceof SolicitudIngresoDTO dto) || dto.getTipoMensaje() == null) {
            return;
        }

        boolean notificar = false;
        synchronized (this) {
            switch (dto.getTipoMensaje()) {
                case NO_DISPONIBLE -> {
                    this.partidaDisponible = false;
                    this.solicitudAprobada = false;
                    this.solicitudPendiente = null;
                    this.mensajeError = resolverMensaje(dto.getDetalleMensaje(), MSG_NO_DISPONIBLE_DEFECTO);
                    if (dto.getJugadoresEnSala() != null) {
                        this.jugadoresEnSala = copiarInmutable(dto.getJugadoresEnSala());
                    }
                    notificar = true;
                }
                case SOLICITUD_RECHAZADA -> {
                    this.partidaDisponible = true;
                    this.solicitudAprobada = false;
                    this.solicitudPendiente = null;
                    this.mensajeError = resolverMensaje(dto.getDetalleMensaje(), MSG_RECHAZADA_DEFECTO);
                    if (dto.getJugadoresEnSala() != null) {
                        this.jugadoresEnSala = copiarInmutable(dto.getJugadoresEnSala());
                    }
                    notificar = true;
                }
                case SALA_ACTUALIZADA -> {
                    if (dto.getJugadoresEnSala() != null) {
                        this.jugadoresEnSala = copiarInmutable(dto.getJugadoresEnSala());
                    }
                    sincronizarJugadorLocal(dto);
                    this.partidaDisponible = true;
                    this.solicitudAprobada = true;
                    this.solicitudPendiente = null;
                    this.mensajeError = null;
                    notificar = true;
                }
                default -> {
                }
            }
        }

        if (notificar) {
            notificarSubs();
        }
    }

    private void sincronizarJugadorLocal(SolicitudIngresoDTO dto) {
        JugadorDTO solicitanteDto = dto.getSolicitante();
        if (solicitanteDto != null && solicitanteDto.getId() != null) {
            this.jugadorLocal = solicitanteDto;
            return;
        }
        JugadorDTO referencia = this.jugadorLocal != null ? this.jugadorLocal : solicitanteDto;
        JugadorDTO coincidencia = buscarCoincidencia(this.jugadoresEnSala, referencia);
        if (coincidencia != null) {
            this.jugadorLocal = coincidencia;
        }
    }

    private static JugadorDTO buscarCoincidencia(List<JugadorDTO> jugadores, JugadorDTO referencia) {
        if (jugadores == null || jugadores.isEmpty() || referencia == null) {
            return null;
        }
        if (referencia.getId() != null) {
            for (JugadorDTO j : jugadores) {
                if (j != null && referencia.getId().equals(j.getId())) {
                    return j;
                }
            }
        }
        String nombreRef = referencia.getNombre();
        if (nombreRef != null && !nombreRef.isBlank()) {
            for (JugadorDTO j : jugadores) {
                if (j != null && nombreRef.equals(j.getNombre())) {
                    return j;
                }
            }
            for (JugadorDTO j : jugadores) {
                if (j != null && nombreRef.equalsIgnoreCase(j.getNombre())) {
                    return j;
                }
            }
        }
        return null;
    }

    private static List<JugadorDTO> copiarInmutable(List<JugadorDTO> origen) {
        List<JugadorDTO> limpia = new ArrayList<>(origen.size());
        for (JugadorDTO j : origen) {
            if (j != null) {
                limpia.add(j);
            }
        }
        return List.copyOf(limpia);
    }

    private static String resolverMensaje(String detalle, String porDefecto) {
        return (detalle != null && !detalle.isBlank()) ? detalle : porDefecto;
    }
}
