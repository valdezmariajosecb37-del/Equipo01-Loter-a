package com.mycompany.loteria_fuentes;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_interceptorared.IFuenteEntregable;
import dispatcher.IDispatcher;
import dtos.AccionReclamadaDTO;
import dtos.AvataresDisponiblesDTO;
import dtos.CartaDTO;
import dtos.CartaSeleccionadaDTO;
import dtos.CasillaMarcadaDTO;
import dtos.CatalogoDevueltoDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.DificultadDTO;
import dtos.DominioDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.GetCatalogoDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import dtos.MarcarCasillaDTO;
import dtos.MensajeDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaArrancadaDTO;
import dtos.PartidaDTO;
import dtos.PartidaDisponibleDTO;
import dtos.PartidaTerminadaDTO;
import dtos.ReclamarAccionDTO;
import dtos.RegistrarJugadorDTO;
import dtos.SeleccionarCartaDTO;
import dtos.SolicitudIngresoDTO;
import dtos.TarjetaTiradaDTO;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 * Fuente de conocimiento representante de un cliente remoto conectado al servidor Blackboard.
 * Procesa los mensajes de Registrar Jugador (CU 1), Solicitar Unirse (CU 2),
 * Iniciar Partida (CU 3) y Jugar Turno (CU 4) sobre {@link IDominio}.
 *
 * @author maria
 */
public class ClienteRemoto extends FuenteConocimiento
        implements IFuenteNotificable, IFuenteEntregable, IReceptorExterno {

    private JugadorDTO jugador;
    private Long idJugador;
    private String idCliente;
    private final ISerializadora serializador;
    private IDispatcher dispatcher;
    private MensajeDTO mensajeActual;
    private String ip;
    private int puerto = -1;
    private NombreAccion accionReclamando;
    private boolean sesionRegistro;
    private final Set<Long> solicitudesNotificadas = ConcurrentHashMap.newKeySet();
    private volatile List<Long> ultimosJugadoresSala;

    public ClienteRemoto(JugadorDTO j, ISerializadora s, IDominio dominio) {
        this(j, s, dominio, null, null, -1);
    }

    public ClienteRemoto(Long idJugador, String idCliente, ISerializadora serializador, IDominio dominio) {
        super(dominio);
        this.idJugador = idJugador;
        this.idCliente = idCliente;
        this.serializador = serializador;
        this.sesionRegistro = (idJugador == null);
        this.ultimosJugadoresSala = List.of();
    }

    public ClienteRemoto(
            JugadorDTO j,
            ISerializadora s,
            IDominio dominio,
            IDispatcher dispatcher,
            String ip,
            int puerto) {
        super(dominio);
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
        this.idCliente = (j != null && j.getId() != null) ? "jugador-" + j.getId() : null;
        this.serializador = s;
        this.dispatcher = dispatcher;
        this.ip = ip;
        this.puerto = puerto;
        this.ultimosJugadoresSala = (j != null && j.getId() != null)
                ? List.of(j.getId())
                : List.of();
        this.sesionRegistro = false;
    }

    public void setDispatcher(IDispatcher d) {
        this.dispatcher = d;
    }

    public void setDestino(String ip, int puerto) {
        this.ip = ip;
        this.puerto = puerto;
    }

    public void setDestinoRed(String ip, int puerto) {
        setDestino(ip, puerto);
    }

    public String getIp() {
        return ip;
    }

    public int getPuerto() {
        return puerto;
    }

    public JugadorDTO getJugador() {
        return jugador;
    }

    public void setIdCliente(String idCliente) {
        this.idCliente = idCliente;
    }

    public void iniciar() {
        // Fuente reactiva a eventos de red; no requiere hilos propios.
    }

    public void inicializarJugadoresEnSala(List<JugadorDTO> jugadoresActuales) {
        this.ultimosJugadoresSala = extraerIds(jugadoresActuales);
    }

    /**
     * Reasocia un cliente proveniente de CU 1 cuando es aprobado en la sala de CU 2,
     * preservando su idJugador y evitando registrar una segunda fuente duplicada.
     */
    public synchronized void vincularJugadorSala(
            JugadorDTO jugadorAprobado,
            String ipNueva,
            int puertoNuevo,
            List<JugadorDTO> jugadoresActuales) {
        if (jugadorAprobado != null) {
            this.jugador = jugadorAprobado;
            if (jugadorAprobado.getId() != null) {
                this.idJugador = jugadorAprobado.getId();
            }
        }
        if (ipNueva != null && !ipNueva.isBlank() && puertoNuevo > 0) {
            this.ip = ipNueva;
            this.puerto = puertoNuevo;
        }
        this.sesionRegistro = false;
        inicializarJugadoresEnSala(jugadoresActuales);
    }

    @Override
    protected void ejecutar() {
        switch (mensajeActual) {
            case ObtenerAvataresDTO sol -> {
                if (sol.getIpCliente() != null && !sol.getIpCliente().isBlank()
                        && sol.getPuertoCliente() != null && sol.getPuertoCliente() > 0) {
                    setDestino(sol.getIpCliente(), sol.getPuertoCliente());
                }
                this.sesionRegistro = true;
                atenderObtenerAvatares();
            }
            case RegistrarJugadorDTO reg -> {
                if (reg.getIp() != null && !reg.getIp().isBlank()
                        && reg.getPuerto() != null && reg.getPuerto() > 0) {
                    setDestino(reg.getIp(), reg.getPuerto());
                }
                atenderRegistrarJugador(reg);
            }
            case ConfigurarPartidaDTO cfg -> atenderConfigurarPartida(cfg);
            case SolicitudIngresoDTO solicitud -> procesarSolicitudCu2(solicitud);
            case MarcarCasillaDTO marcar -> {
                JugadorDTO jObj = resolverJugador(marcar.getJugador());
                if (jObj != null) {
                    dominio.marcarCasilla(marcar.getCasilla(), jObj);
                } else {
                    dominio.marcarCasilla(marcar.getCasilla(), this.idJugador);
                }
            }
            case ReclamarAccionDTO reclamar -> {
                accionReclamando = reclamar.getAccion();
                JugadorDTO jObj = resolverJugador(reclamar.getJugador());
                if (jObj != null) {
                    dominio.reclamarAccion(accionReclamando, jObj);
                } else {
                    dominio.reclamarAccion(accionReclamando, this.idJugador);
                }
            }
            case SeleccionarCartaDTO sc ->
                dominio.seleccionarCarta(sc.getCarta(), resolverJugador(sc.getJugador()));
            case GetCatalogoDTO gc ->
                dominio.getCatalogoCartas(resolverJugador(gc.getJugador()));
            case null, default -> {
            }
        }
    }

    private void procesarSolicitudCu2(SolicitudIngresoDTO solicitud) {
        if (solicitud == null || solicitud.getTipoMensaje() == null) {
            return;
        }
        if (solicitud.getTipoMensaje() == TipoMensaje.INICIAR_PARTIDA) {
            dominio.iniciarSeleccionCartas();
            return;
        }
        Long idEvaluado = solicitud.getSolicitante() != null ? solicitud.getSolicitante().getId() : null;
        if (idEvaluado == null) {
            return;
        }
        if (solicitud.getTipoMensaje() == TipoMensaje.APROBAR_INGRESO) {
            dominio.aprobarIngreso(idEvaluado);
        } else if (solicitud.getTipoMensaje() == TipoMensaje.RECHAZAR_INGRESO) {
            dominio.rechazarIngreso(idEvaluado);
        }
    }

    private void atenderObtenerAvatares() {
        List<String> avatares = dominio.obtenerAvatares();
        enviarDirecto(new AvataresDisponiblesDTO(idCliente, idCliente, avatares));
    }

    private void atenderRegistrarJugador(RegistrarJugadorDTO reg) {
        if (reg.getJugador() != null && (reg.getIdCliente() == null || reg.getIdCliente().isBlank())) {
            this.jugador = reg.getJugador();
            this.idJugador = this.jugador.getId();
            dominio.registrarJugador(this.jugador);
            return;
        }
        this.sesionRegistro = true;
        JugadorRegistradoDTO registrado = dominio.registrarJugador(reg.getNombre(), reg.getImagen());
        if (registrado == null || registrado.getIdJugador() == null) {
            enviarDirecto(new ErrorJugadorDTO(
                    idCliente, idCliente, null,
                    "NOMBRE_INVALIDO",
                    "El nombre del jugador es obligatorio."
            ));
            return;
        }
        this.idJugador = registrado.getIdJugador();
        this.jugador = new JugadorDTO(this.idJugador, reg.getNombre(), reg.getImagen());
        registrado.setIdClienteDestino(idCliente);
        enviarDirecto(registrado);
    }

    private void atenderConfigurarPartida(ConfigurarPartidaDTO cfg) {
        Long idAnf = cfg.getIdAnfitrion() != null ? cfg.getIdAnfitrion() : this.idJugador;
        dominio.configurarPartida(idAnf, cfg.getDificultad(), cfg.getMaxJugadores(), cfg.getAcciones());
    }

    private void enviarDirecto(MensajeDTO mensaje) {
        if (dispatcher == null || mensaje == null || ip == null || ip.isBlank() || puerto <= 0) {
            return;
        }
        dispatcher.enviar(serializador.serializar(mensaje), ip, puerto);
    }

    private JugadorDTO resolverJugador(JugadorDTO jugadorEvento) {
        return jugadorEvento != null ? jugadorEvento : jugador;
    }

    private JugadorDTO obtenerJugadorActualizado(DominioDTO dominio) {
        if (jugador == null || jugador.getId() == null) {
            return jugador;
        }
        if (dominio.getJugadorNotificado() != null && jugador.getId().equals(dominio.getJugadorNotificado().getId())) {
            return dominio.getJugadorNotificado();
        }
        if (dominio.getJugadores() != null) {
            for (JugadorDTO j : dominio.getJugadores()) {
                if (jugador.getId().equals(j.getId())) {
                    return j;
                }
            }
        }
        return jugador;
    }

    @Override
    public void notificarCambio(DominioDTO dominio) {
        if (dispatcher == null || dominio == null || ip == null || ip.isBlank() || puerto <= 0) {
            return;
        }
        TipoMensaje tipoEvento = dominio.getTipoEvento();

        if (tipoEvento == TipoMensaje.ERROR_JUGADOR) {
            Long idDest = dominio.getIdJugadorError();
            if (idDest != null && !idDest.equals(this.idJugador)) {
                return;
            }
            if (this.sesionRegistro || idDest != null) {
                ErrorJugadorDTO err = new ErrorJugadorDTO(
                        idCliente, idCliente, idDest, dominio.getCodigoError(), dominio.getMensajeError());
                enviarDirecto(err);
            }
            return;
        }

        if (tipoEvento == TipoMensaje.PARTIDA_DISPONIBLE) {
            PartidaDTO p = dominio.getPartida();
            if (p != null && p.getJugadores() != null) {
                this.ultimosJugadoresSala = extraerIds(p.getJugadores());
            }
            if (!sesionRegistro) {
                return;
            }
            DificultadDTO dif = p != null ? p.getDificultad() : null;
            String anfitrion = (p != null && p.getAnfitrion() != null) ? p.getAnfitrion().getNombre() : null;
            int max = p != null ? p.getMaxJugadores() : 4;
            PartidaDisponibleDTO disp = new PartidaDisponibleDTO(
                    null, idCliente, true, dif != null ? dif.getNombre() : null, max, anfitrion);
            enviarDirecto(disp);
            return;
        }

        if (jugador == null) {
            return;
        }

        PartidaDTO p = dominio.getPartida();
        if (tipoEvento == TipoMensaje.INICIAR_PARTIDA) {
            Long idLocal = getIdJugador();
            boolean enSala = p != null && contieneJugador(p.getJugadores(), idLocal);
            boolean esAnfitrion = p != null
                    && p.getAnfitrion() != null
                    && Objects.equals(p.getAnfitrion().getId(), idLocal);
            if (enSala && !esAnfitrion) {
                enviarDirecto(new SolicitudIngresoDTO(
                        TipoMensaje.INICIAR_PARTIDA,
                        "Iniciando selección de cartas",
                        idLocal,
                        jugador,
                        p.getJugadores(),
                        ip,
                        puerto
                ));
            }
            return;
        }

        if (p != null) {
            notificarSolicitudesAlAnfitrion(p);
            notificarActualizacionSala(p);
        }

        if (tipoEvento == TipoMensaje.SOLICITAR_UNIRSE
                || tipoEvento == TipoMensaje.SALA_ACTUALIZADA
                || tipoEvento == TipoMensaje.SOLICITUD_RECHAZADA
                || tipoEvento == TipoMensaje.NO_DISPONIBLE) {
            return;
        }

        JugadorDTO j = dominio.getJugadorNotificado();

        boolean esPrivado = (tipoEvento == TipoMensaje.CARTA_ASIGNADA
                || tipoEvento == TipoMensaje.ERROR
                || tipoEvento == TipoMensaje.CATALOGO_DEVUELTO);
        if (esPrivado && j != null && !j.getId().equals(jugador.getId())) {
            return;
        }

        JugadorDTO jugadorActual = obtenerJugadorActualizado(dominio);
        if (jugadorActual != null) {
            this.jugador = jugadorActual;
        }

        CartaDTO cartaJugador = (this.jugador != null && this.jugador.getDetalle() != null)
                ? this.jugador.getDetalle().getCarta()
                : null;

        MensajeDTO respuesta = switch (tipoEvento) {
            case CARTA_ASIGNADA -> new CartaSeleccionadaDTO(
                    TipoMensaje.CARTA_ASIGNADA, "Carta asignada correctamente", cartaJugador, this.jugador.getId());
            case ERROR -> new MensajeDTO(TipoMensaje.ERROR, dominio.getMensajeError());
            case CASILLA_MARCADA -> new CasillaMarcadaDTO(
                    TipoMensaje.CASILLA_MARCADA, "Casilla marcada!", dominio.getJugadorNotificado());
            case PARTIDA_ARRANCADA -> new PartidaArrancadaDTO(
                    TipoMensaje.PARTIDA_ARRANCADA, "La partida ya comenzó.", p);
            case ACCION_RECLAMADA -> new AccionReclamadaDTO(
                    TipoMensaje.ACCION_RECLAMADA, "Acción reclamada correctamente.",
                    accionReclamando, dominio.getJugadorNotificado(), p != null ? p.getAcciones() : null);
            case PARTIDA_TERMINADA -> new PartidaTerminadaDTO(
                    TipoMensaje.PARTIDA_TERMINADA, "La partida terminó!", dominio.getJugadores());
            case CATALOGO_DEVUELTO -> new CatalogoDevueltoDTO(
                    TipoMensaje.CATALOGO_DEVUELTO, "Se regresó el catálogo con las cartas del juego.",
                    dominio.getCatalogoCartas());
            case TARJETA_TIRADA -> new TarjetaTiradaDTO(
                    TipoMensaje.TARJETA_TIRADA, "Tarjeta gritada", dominio.getTarjetaActual());
            case null, default -> new EstadoActualizadoDTO(dominio);
        };
        enviarDirecto(respuesta);
    }

    private void notificarSolicitudesAlAnfitrion(PartidaDTO partida) {
        Long idLocal = getIdJugador();
        if (idLocal == null || partida.getAnfitrion() == null || !idLocal.equals(partida.getAnfitrion().getId())) {
            return;
        }
        List<JugadorDTO> pendientes = partida.getSolicitudesPendientes();
        Set<Long> idsPendientesActuales = new HashSet<>();
        if (pendientes != null) {
            for (JugadorDTO p : pendientes) {
                if (p != null && p.getId() != null) {
                    idsPendientesActuales.add(p.getId());
                }
            }
        }
        solicitudesNotificadas.retainAll(idsPendientesActuales);
        if (pendientes == null) {
            return;
        }
        for (JugadorDTO pendiente : pendientes) {
            if (pendiente == null || pendiente.getId() == null) {
                continue;
            }
            if (solicitudesNotificadas.add(pendiente.getId())) {
                SolicitudIngresoDTO notificacion = new SolicitudIngresoDTO(
                        TipoMensaje.SOLICITAR_UNIRSE,
                        "Solicitud de ingreso pendiente",
                        idLocal,
                        pendiente,
                        partida.getJugadores(),
                        ip,
                        puerto
                );
                enviarDirecto(notificacion);
            }
        }
    }

    private void notificarActualizacionSala(PartidaDTO partida) {
        if (partida.getJugadores() == null || !contieneJugador(partida.getJugadores(), getIdJugador())) {
            return;
        }
        List<Long> idsActuales = extraerIds(partida.getJugadores());
        if (!idsActuales.equals(ultimosJugadoresSala)) {
            ultimosJugadoresSala = idsActuales;
            SolicitudIngresoDTO actualizacion = new SolicitudIngresoDTO(
                    TipoMensaje.SALA_ACTUALIZADA,
                    "Sala de espera actualizada",
                    getIdJugador(),
                    jugador,
                    partida.getJugadores(),
                    ip,
                    puerto
            );
            enviarDirecto(actualizacion);
        }
    }

    private static boolean contieneJugador(List<JugadorDTO> lista, Long idJugador) {
        if (lista == null || idJugador == null) {
            return false;
        }
        for (JugadorDTO j : lista) {
            if (j != null && idJugador.equals(j.getId())) {
                return true;
            }
        }
        return false;
    }

    private static List<Long> extraerIds(List<JugadorDTO> lista) {
        if (lista == null || lista.isEmpty()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>(lista.size());
        for (JugadorDTO j : lista) {
            if (j != null && j.getId() != null) {
                ids.add(j.getId());
            }
        }
        return ids;
    }

    @Override
    public void update(byte[] mensaje) {
        notificarLlegada(mensaje);
    }

    @Override
    public synchronized void notificarLlegada(byte[] mensaje) {
        this.mensajeActual = serializador.deserializar(mensaje);
        if (this.idCliente == null && this.mensajeActual != null && this.mensajeActual.getIdCliente() != null) {
            this.idCliente = this.mensajeActual.getIdCliente();
        }
        ejecutar();
    }

    @Override
    public Long getIdJugador() {
        return idJugador != null ? idJugador : (jugador != null ? jugador.getId() : null);
    }

    @Override
    public String getIdCliente() {
        return idCliente;
    }
}
