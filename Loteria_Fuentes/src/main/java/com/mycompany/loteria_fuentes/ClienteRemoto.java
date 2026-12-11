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
import dtos.TarjetaTiradaDTO;
import java.util.List;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 * Fuente de conocimiento representante de un cliente remoto conectado al servidor Blackboard.
 * Procesa los mensajes de Registrar Jugador, Iniciar Partida y Jugar Turno sobre {@link IDominio}
 * y despacha respuestas hacia {@code (ip, puerto)} usando {@link IDispatcher} de Integración.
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
    private int puerto;
    private NombreAccion accionReclamando;
    private boolean sesionRegistro;

    public ClienteRemoto(JugadorDTO j, ISerializadora s, IDominio dominio) {
        super(dominio);
        this.jugador = j;
        this.idJugador = j != null ? j.getId() : null;
        this.idCliente = (j != null && j.getId() != null) ? "jugador-" + j.getId() : null;
        this.serializador = s;
    }

    public ClienteRemoto(Long idJugador, String idCliente, ISerializadora serializador, IDominio dominio) {
        super(dominio);
        this.idJugador = idJugador;
        this.idCliente = idCliente;
        this.serializador = serializador;
        this.sesionRegistro = (idJugador == null);
    }

    public void setDispatcher(IDispatcher d) {
        this.dispatcher = d;
    }

    public void setDestino(String ip, int puerto) {
        this.ip = ip;
        this.puerto = puerto;
    }

    public String getIp() {
        return ip;
    }

    public int getPuerto() {
        return puerto;
    }

    public void setIdCliente(String idCliente) {
        this.idCliente = idCliente;
    }

    public void iniciar() {
        // Fuente reactiva a eventos de red; no requiere hilos propios.
    }

    @Override
    protected void ejecutar() {
        switch (mensajeActual) {
            case ObtenerAvataresDTO ignored -> {
                this.sesionRegistro = true;
                atenderObtenerAvatares();
            }
            case RegistrarJugadorDTO reg -> atenderRegistrarJugador(reg);
            case ConfigurarPartidaDTO cfg -> atenderConfigurarPartida(cfg);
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
            if (!sesionRegistro) {
                return;
            }
            PartidaDTO p = dominio.getPartida();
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
