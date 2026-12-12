package com.mycompany.loteria_fuentes;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_interceptorared.IFuenteEntregable;
import dispatcher.IDispatcher;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.PartidaDTO;
import dtos.SolicitudIngresoDTO;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import serializadora.ISerializadora;

/**
 * Fuente de conocimiento encargada de procesar solicitudes de ingreso a la partida (CU 2),
 * responder rechazos/no disponibilidad y registrar nuevos clientes remotos al aprobarse su ingreso.
 */
public class GestorIngreso extends FuenteConocimiento implements IFuenteEntregable, IFuenteNotificable {

    private static final class SolicitudEnVuelo {
        final SolicitudIngresoDTO solicitud;
        final JugadorDTO solicitante;
        final String ip;
        final int puerto;
        final Thread hiloEmisor;
        volatile boolean invocandoDominio = true;
        volatile boolean registradaEnDominio = false;

        SolicitudEnVuelo(
                SolicitudIngresoDTO solicitud,
                JugadorDTO solicitante,
                String ip,
                int puerto,
                Thread hiloEmisor) {
            this.solicitud = solicitud;
            this.solicitante = solicitante;
            this.ip = ip;
            this.puerto = puerto;
            this.hiloEmisor = hiloEmisor;
        }
    }

    private final ISerializadora serializador;
    private IDispatcher dispatcher;
    private volatile SolicitudIngresoDTO solicitudActual;
    private volatile Consumer<ClienteRemoto> registradorCliente;
    private final Map<Long, SolicitudEnVuelo> solicitudesEnVuelo = new ConcurrentHashMap<>();
    private final AtomicLong generadorIds = new AtomicLong(10_000L);

    public GestorIngreso(IDominio dominio, ISerializadora serializador, IDispatcher dispatcher) {
        this(dominio, serializador, dispatcher, null);
    }

    public GestorIngreso(
            IDominio dominio,
            ISerializadora serializador,
            IDispatcher dispatcher,
            Consumer<ClienteRemoto> registradorCliente) {
        super(dominio);
        this.serializador = serializador;
        this.dispatcher = dispatcher;
        this.registradorCliente = registradorCliente;
    }

    public void setRegistradorCliente(Consumer<ClienteRemoto> registradorCliente) {
        this.registradorCliente = registradorCliente;
    }

    public void setDispatcher(IDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void iniciar() {
        // Punto de extensión para inicialización del gestor de ingreso.
    }

    @Override
    public void notificarLlegada(byte[] mensaje) {
        if (mensaje == null || mensaje.length == 0 || serializador == null) {
            return;
        }
        MensajeDTO msg = serializador.deserializar(mensaje);
        if (!(msg instanceof SolicitudIngresoDTO dto) || dto.getTipoMensaje() != TipoMensaje.SOLICITAR_UNIRSE) {
            return;
        }
        JugadorDTO solicitante = dto.getSolicitante() != null ? dto.getSolicitante() : new JugadorDTO();
        if (solicitante.getId() == null) {
            solicitante.setId(generadorIds.incrementAndGet());
        }
        dto.setSolicitante(solicitante);
        this.solicitudActual = dto;
        ejecutar();
    }

    public void update(byte[] mensaje) {
        notificarLlegada(mensaje);
    }

    @Override
    protected void ejecutar() {
        SolicitudIngresoDTO dto = this.solicitudActual;
        if (dto == null || dto.getSolicitante() == null || dto.getSolicitante().getId() == null) {
            return;
        }
        JugadorDTO solicitante = dto.getSolicitante();
        SolicitudEnVuelo entrada = new SolicitudEnVuelo(
                dto,
                solicitante,
                dto.getIp(),
                dto.getPuerto(),
                Thread.currentThread()
        );
        solicitudesEnVuelo.put(solicitante.getId(), entrada);
        try {
            dominio.solicitarUnirse(solicitante);
        } finally {
            entrada.invocandoDominio = false;
        }
    }

    @Override
    public void notificarCambio(DominioDTO dominioDto) {
        if (dominioDto == null || dominioDto.getPartida() == null) {
            return;
        }
        PartidaDTO partida = dominioDto.getPartida();
        List<JugadorDTO> pendientes = partida.getSolicitudesPendientes() != null
                ? partida.getSolicitudesPendientes()
                : List.of();
        List<JugadorDTO> jugadores = partida.getJugadores() != null
                ? partida.getJugadores()
                : List.of();

        for (Map.Entry<Long, SolicitudEnVuelo> item : solicitudesEnVuelo.entrySet()) {
            Long id = item.getKey();
            SolicitudEnVuelo entrada = item.getValue();
            JugadorDTO jugadorEnSala = buscarPorId(jugadores, id);
            boolean estaPendiente = buscarPorId(pendientes, id) != null;

            if (jugadorEnSala != null) {
                if (solicitudesEnVuelo.remove(id, entrada)) {
                    registrarNuevoCliente(jugadorEnSala, entrada.ip, entrada.puerto, jugadores);
                    enviarRespuesta(
                            TipoMensaje.SALA_ACTUALIZADA,
                            "Ingreso aprobado",
                            jugadorEnSala,
                            jugadores,
                            entrada.ip,
                            entrada.puerto
                    );
                }
            } else if (estaPendiente) {
                entrada.registradaEnDominio = true;
            } else if (entrada.registradaEnDominio) {
                if (solicitudesEnVuelo.remove(id, entrada)) {
                    enviarRechazo(entrada.solicitante, "El anfitrión rechazó tu solicitud de ingreso.",
                            entrada.ip, entrada.puerto, jugadores);
                }
            } else if (!entrada.invocandoDominio || Thread.currentThread() == entrada.hiloEmisor) {
                if (solicitudesEnVuelo.remove(id, entrada)) {
                    enviarRespuesta(
                            TipoMensaje.NO_DISPONIBLE,
                            "La partida ya inició o está llena.",
                            entrada.solicitante,
                            jugadores,
                            entrada.ip,
                            entrada.puerto
                    );
                }
            }
        }
    }

    private void enviarRechazo(
            JugadorDTO solicitante,
            String motivo,
            String ip,
            int puerto,
            List<JugadorDTO> jugadores) {
        enviarRespuesta(TipoMensaje.SOLICITUD_RECHAZADA, motivo, solicitante, jugadores, ip, puerto);
    }

    private void registrarNuevoCliente(
            JugadorDTO jugador,
            String ip,
            int puerto,
            List<JugadorDTO> jugadoresActuales) {
        ClienteRemoto nuevo = new ClienteRemoto(jugador, serializador, dominio, dispatcher, ip, puerto);
        nuevo.inicializarJugadoresEnSala(jugadoresActuales);
        Consumer<ClienteRemoto> callback = this.registradorCliente;
        if (callback != null) {
            callback.accept(nuevo);
        }
    }

    private void enviarRespuesta(
            TipoMensaje tipo,
            String motivo,
            JugadorDTO solicitante,
            List<JugadorDTO> jugadoresEnSala,
            String ip,
            int puerto) {
        if (dispatcher == null || serializador == null || ip == null || ip.isBlank() || puerto <= 0) {
            return;
        }
        SolicitudIngresoDTO respuesta = new SolicitudIngresoDTO(
                tipo,
                motivo,
                solicitante != null ? solicitante.getId() : null,
                solicitante,
                jugadoresEnSala,
                ip,
                puerto
        );
        dispatcher.enviar(serializador.serializar(respuesta), ip, puerto);
    }

    private static JugadorDTO buscarPorId(List<JugadorDTO> lista, Long id) {
        if (lista == null || id == null) {
            return null;
        }
        for (JugadorDTO j : lista) {
            if (j != null && id.equals(j.getId())) {
                return j;
            }
        }
        return null;
    }

    @Override
    public Long getIdJugador() {
        return null;
    }
}
