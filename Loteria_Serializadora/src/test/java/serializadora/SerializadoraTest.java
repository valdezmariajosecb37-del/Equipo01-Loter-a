package serializadora;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import com.mycompany.loteria_comun.enums.NombreTarjeta;
import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.AccionReclamadaDTO;
import dtos.AvataresDisponiblesDTO;
import dtos.CartaDTO;
import dtos.CartaSeleccionadaDTO;
import dtos.CasillaDTO;
import dtos.CasillaMarcadaDTO;
import dtos.CatalogoCartasDTO;
import dtos.CatalogoDevueltoDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.DetalleJugadorDTO;
import dtos.DominioDTO;
import dtos.ErrorJugadorDTO;
import dtos.EstadoActualizadoDTO;
import dtos.GetCatalogoDTO;
import dtos.IEvento;
import dtos.IMensajeRed;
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
import dtos.TarjetaCantadaDTO;
import dtos.TarjetaDTO;
import dtos.TarjetaTiradaDTO;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerializadoraTest {

    private ISerializadora serializadora;

    @BeforeEach
    void setUp() {
        serializadora = SerializadoraFactory.crearSerializadora();
    }

    @Test
    void factoryCreaInstanciaYOcultaImplementacion() {
        assertNotNull(serializadora);
        assertNotNull(SerializadoraFactory.crear());
        assertFalse(Modifier.isPublic(Serializadora.class.getModifiers()));
        assertFalse(Modifier.isPublic(serializadora.getClass().getModifiers()));
    }

    @Test
    void roundTripDtosRegistrarJugadorYCatalogoInicio() {
        ObtenerAvataresDTO sol = new ObtenerAvataresDTO("cli-1", "127.0.0.1", 7001);
        byte[] bytesSol = serializadora.serializar(sol);
        String jsonSol = new String(bytesSol, StandardCharsets.UTF_8);
        assertTrue(jsonSol.contains("\"tipo\":\"OBTENER_AVATARES\""));
        ObtenerAvataresDTO solLeido = assertInstanceOf(ObtenerAvataresDTO.class, serializadora.deserializar(bytesSol));
        assertEquals("cli-1", solLeido.getIdCliente());
        assertEquals(7001, solLeido.getPuertoCliente());

        AvataresDisponiblesDTO avatares = new AvataresDisponiblesDTO(
                "srv", "cli-1", List.of("https://api.dicebear.com/9.x/adventurer/png?seed=ElGallo&size=128"));
        AvataresDisponiblesDTO avataresLeido = assertInstanceOf(
                AvataresDisponiblesDTO.class, serializadora.deserializar(serializadora.serializar(avatares)));
        assertEquals("cli-1", avataresLeido.getIdClienteDestino());
        assertEquals(1, avataresLeido.getAvatares().size());

        RegistrarJugadorDTO reg = new RegistrarJugadorDTO(
                "cli-1", "Nahomi", "https://api.dicebear.com/9.x/adventurer/png?seed=LaSirena&size=128",
                "127.0.0.1", 7001);
        RegistrarJugadorDTO regLeido = assertInstanceOf(
                RegistrarJugadorDTO.class, serializadora.deserializar(serializadora.serializar(reg)));
        assertEquals("Nahomi", regLeido.getNombre());
        assertEquals("cli-1", regLeido.getIdCliente());

        JugadorRegistradoDTO confirmado = new JugadorRegistradoDTO("srv", "cli-1", 1L, false, true);
        JugadorRegistradoDTO confLeido = assertInstanceOf(
                JugadorRegistradoDTO.class, serializadora.deserializar(serializadora.serializar(confirmado)));
        assertEquals(1L, confLeido.getIdJugador());
        assertFalse(confLeido.isPartidaDisponible());
        assertTrue(confLeido.isEsAnfitrion());

        ConfigurarPartidaDTO cfg = new ConfigurarPartidaDTO(
                "cli-1", 1L, NombreDificultad.AVANZADO, 3,
                Map.of(NombreAccion.LLENA, 1000, NombreAccion.CRUZ, 500));
        ConfigurarPartidaDTO cfgLeido = assertInstanceOf(
                ConfigurarPartidaDTO.class, serializadora.deserializar(serializadora.serializar(cfg)));
        assertEquals(1L, cfgLeido.getIdAnfitrion());
        assertEquals(NombreDificultad.AVANZADO, cfgLeido.getDificultad());
        assertEquals(3, cfgLeido.getMaxJugadores());
        assertEquals(500, cfgLeido.getAcciones().get(NombreAccion.CRUZ));

        PartidaDisponibleDTO disp = new PartidaDisponibleDTO(true, NombreDificultad.AVANZADO, 3, "Nahomi");
        PartidaDisponibleDTO dispLeido = assertInstanceOf(
                PartidaDisponibleDTO.class, serializadora.deserializar(serializadora.serializar(disp)));
        assertTrue(dispLeido.isDisponible());
        assertEquals("Nahomi", dispLeido.getAnfitrion());

        ErrorJugadorDTO err = new ErrorJugadorDTO(1L, "NO_ES_ANFITRION", "Solo el anfitrión puede configurar.");
        ErrorJugadorDTO errLeido = assertInstanceOf(
                ErrorJugadorDTO.class, serializadora.deserializar(serializadora.serializar(err)));
        assertEquals("NO_ES_ANFITRION", errLeido.getCodigo());
    }

    @Test
    void roundTripDtosIntegracionIniciarPartidaYJugarTurno() {
        TarjetaCantadaDTO tarjeta = new TarjetaCantadaDTO(1, NombreTarjeta.EL_GALLO, "img/tarjetas/01.png");
        TarjetaCantadaDTO tarjetaLeida = assertInstanceOf(
                TarjetaCantadaDTO.class, serializadora.deserializar(serializadora.serializar(tarjeta)));
        assertEquals(NombreTarjeta.EL_GALLO, tarjetaLeida.getNombre());

        TarjetaTiradaDTO tirada = new TarjetaTiradaDTO(
                TipoMensaje.TARJETA_TIRADA, "Tarjeta gritada", new TarjetaDTO(1, NombreTarjeta.EL_GALLO, "01.png"));
        assertInstanceOf(TarjetaTiradaDTO.class, serializadora.deserializar(serializadora.serializar(tirada)));

        GetCatalogoDTO getCat = new GetCatalogoDTO(
                TipoMensaje.SOLICITAR_CATALOGO, "Solicitando", new JugadorDTO(1L, "Maria", "av"));
        assertInstanceOf(GetCatalogoDTO.class, serializadora.deserializar(serializadora.serializar(getCat)));

        CatalogoDevueltoDTO catDev = new CatalogoDevueltoDTO(
                TipoMensaje.CATALOGO_DEVUELTO, "Catálogo", new CatalogoCartasDTO());
        assertInstanceOf(CatalogoDevueltoDTO.class, serializadora.deserializar(serializadora.serializar(catDev)));

        CasillaMarcadaDTO casilla = new CasillaMarcadaDTO(2L, 1, 2, true);
        CasillaMarcadaDTO casillaLeida = assertInstanceOf(
                CasillaMarcadaDTO.class, serializadora.deserializar(serializadora.serializar(casilla)));
        assertTrue(casillaLeida.isValida());

        AccionReclamadaDTO accion = new AccionReclamadaDTO(2L, NombreAccion.CRUZ, 500, true);
        AccionReclamadaDTO accionLeida = assertInstanceOf(
                AccionReclamadaDTO.class, serializadora.deserializar(serializadora.serializar(accion)));
        assertEquals(NombreAccion.CRUZ, accionLeida.getAccion());

        PartidaTerminadaDTO fin = new PartidaTerminadaDTO(TipoMensaje.PARTIDA_TERMINADA, "Fin", List.of());
        assertInstanceOf(PartidaTerminadaDTO.class, serializadora.deserializar(serializadora.serializar(fin)));

        MarcarCasillaDTO marcar = new MarcarCasillaDTO(crearCasilla(33L, NombreTarjeta.LA_ARANA, false, 2, 1));
        MarcarCasillaDTO marcarLeido = assertInstanceOf(
                MarcarCasillaDTO.class, serializadora.deserializar(serializadora.serializar(marcar)));
        assertEquals(33L, marcarLeido.getCasilla().getId());

        ReclamarAccionDTO reclamar = new ReclamarAccionDTO(NombreAccion.CUATRO_ESQUINAS);
        ReclamarAccionDTO reclamarLeido = assertInstanceOf(
                ReclamarAccionDTO.class, serializadora.deserializar(serializadora.serializar(reclamar)));
        assertEquals(NombreAccion.CUATRO_ESQUINAS, reclamarLeido.getAccion());
    }

    @Test
    void roundTripEstadoConGrafosAnidadosYCaracteresUtf8() {
        JugadorDTO ganador = new JugadorDTO(7L, "Íñigo Castañeda", "avatar7.png");
        ganador.setActivo(true);
        ganador.setGanador(true);
        ganador.setDetalle(new DetalleJugadorDTO(1300, new CartaDTO(4, "img/tableros/04.png", List.of(
                crearCasilla(33L, NombreTarjeta.LA_ARANA, true, 0, 0),
                crearCasilla(27L, NombreTarjeta.EL_CORAZON, true, 0, 1)
        ))));

        DominioDTO dominio = new DominioDTO();
        dominio.setGanador(ganador);
        dominio.setEstado(EstadoPartida.TERMINADA);
        dominio.setPartidaTerminada(true);

        EstadoActualizadoDTO original = new EstadoActualizadoDTO(
                dominio,
                "¡Lotería! Ganó con La araña y El corazón"
        );

        byte[] bytes = serializadora.serializar(original);
        String json = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(json.contains("Íñigo Castañeda"));

        EstadoActualizadoDTO resultado = assertInstanceOf(
                EstadoActualizadoDTO.class, serializadora.deserializar(bytes));

        assertEquals(EstadoPartida.TERMINADA, resultado.getDominio().getEstado());
        assertEquals("Íñigo Castañeda", resultado.getDominio().getGanador().getNombre());
    }

    @Test
    void sobrecargaSerializarDominioYDeserializacionParcial() {
        byte[] bytes = serializadora.serializar(new DominioDTO());
        EstadoActualizadoDTO resultado = assertInstanceOf(
                EstadoActualizadoDTO.class, serializadora.deserializar(bytes));
        assertNotNull(resultado.getDominio());

        IEvento evento = new ReclamarAccionDTO(NombreAccion.CENTRO);
        IMensajeRed leido = serializadora.deserializar(serializadora.serializar(evento));
        assertInstanceOf(ReclamarAccionDTO.class, leido);

        IDeserializadoraParcial parcial = SerializadoraFactory.crearDeserializadoraParcial();
        byte[] bytesSol = serializadora.serializar(new ObtenerAvataresDTO("cli-9"));
        assertNull(parcial.extraerJugadorOpcional(bytesSol));
        assertEquals("cli-9", parcial.extraerMensajeParcial(bytesSol).getIdCliente());

        CartaDTO carta = new CartaDTO(10L, 10, "img/tableros/10.png", List.of());
        SeleccionarCartaDTO sel = new SeleccionarCartaDTO(
                TipoMensaje.SELECCIONAR_CARTA, "carta", carta, new JugadorDTO(99L, "Sofía", "avatar"));
        assertInstanceOf(SeleccionarCartaDTO.class, serializadora.deserializar(serializadora.serializar(sel)));

        CartaSeleccionadaDTO seleccionada = new CartaSeleccionadaDTO(
                TipoMensaje.CARTA_ASIGNADA, "ok", carta, 99L);
        assertInstanceOf(CartaSeleccionadaDTO.class,
                serializadora.deserializar(serializadora.serializar(seleccionada)));

        PartidaArrancadaDTO arrancada = new PartidaArrancadaDTO(
                TipoMensaje.PARTIDA_ARRANCADA, "inicio", new PartidaDTO());
        assertInstanceOf(PartidaArrancadaDTO.class,
                serializadora.deserializar(serializadora.serializar(arrancada)));
    }

    @Test
    void erroresAlSerializarODeserializarLanzanSerializacionException() {
        assertThrows(SerializacionException.class, () -> serializadora.serializar((MensajeDTO) null));
        assertThrows(SerializacionException.class, () -> serializadora.serializar((DominioDTO) null));
        assertThrows(SerializacionException.class, () -> serializadora.serializar(new MensajeDTO()));
        assertThrows(SerializacionException.class, () -> serializadora.deserializar(null));
        assertThrows(SerializacionException.class, () -> serializadora.deserializar(new byte[0]));
        assertThrows(SerializacionException.class,
                () -> serializadora.deserializar("{json-corrupto".getBytes(StandardCharsets.UTF_8)));
        assertThrows(SerializacionException.class,
                () -> serializadora.deserializar("{}".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void roundTripSolicitudIngresoYPartidaDtoConUtf8() {
        JugadorDTO anfitrion = crearJugador(101L, "Ash Lynx", "avatar_1.png");
        anfitrion.setActivo(true);
        JugadorDTO solicitante = new JugadorDTO(202L, "Eji Ñoño", "avatar_2.png", false);

        SolicitudIngresoDTO original = new SolicitudIngresoDTO(
                TipoMensaje.SOLICITAR_UNIRSE,
                "Solicitud de Ñoño para unirse",
                202L,
                solicitante,
                List.of(anfitrion),
                "127.0.0.1",
                7002
        );

        byte[] bytes = serializadora.serializar(original);
        String json = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(json.contains("Eji Ñoño"));
        assertTrue(json.contains("Solicitud de Ñoño para unirse"));

        SolicitudIngresoDTO leido = assertInstanceOf(
                SolicitudIngresoDTO.class, serializadora.deserializar(bytes));
        assertEquals(TipoMensaje.SOLICITAR_UNIRSE, leido.getTipoMensaje());
        assertEquals("Solicitud de Ñoño para unirse", leido.getDetalleMensaje());
        assertEquals(202L, leido.getIdEmisor());
        assertNotNull(leido.getSolicitante());
        assertEquals(202L, leido.getSolicitante().getId());
        assertEquals("Eji Ñoño", leido.getSolicitante().getNombre());
        assertFalse(leido.getSolicitante().isActivo());
        assertEquals(1, leido.getJugadoresEnSala().size());
        assertEquals(101L, leido.getJugadoresEnSala().get(0).getId());
        assertTrue(leido.getJugadoresEnSala().get(0).isActivo());
        assertEquals("127.0.0.1", leido.getIp());
        assertEquals(7002, leido.getPuerto());

        for (TipoMensaje tipoCu2 : List.of(
                TipoMensaje.SOLICITAR_UNIRSE,
                TipoMensaje.APROBAR_INGRESO,
                TipoMensaje.RECHAZAR_INGRESO,
                TipoMensaje.NO_DISPONIBLE,
                TipoMensaje.SOLICITUD_RECHAZADA,
                TipoMensaje.SALA_ACTUALIZADA)) {
            String jsonSinDiscriminador = "{\"tipoMensaje\":\"" + tipoCu2.name() + "\",\"puerto\":7005}";
            SolicitudIngresoDTO sinDisc = assertInstanceOf(
                    SolicitudIngresoDTO.class,
                    serializadora.deserializar(jsonSinDiscriminador.getBytes(StandardCharsets.UTF_8)));
            assertEquals(tipoCu2, sinDisc.getTipoMensaje());
            assertEquals(7005, sinDisc.getPuerto());
        }

        PartidaDTO partidaDto = new PartidaDTO(
                List.of(),
                List.of(anfitrion),
                null,
                List.of(solicitante),
                anfitrion
        );
        DominioDTO dominio = new DominioDTO();
        dominio.setPartida(partidaDto);
        EstadoActualizadoDTO estadoLeido = assertInstanceOf(
                EstadoActualizadoDTO.class,
                serializadora.deserializar(serializadora.serializar(dominio)));
        PartidaDTO partidaLeida = estadoLeido.getDominio().getPartida();
        assertNotNull(partidaLeida.getAnfitrion());
        assertEquals(101L, partidaLeida.getAnfitrion().getId());
        assertEquals(1, partidaLeida.getSolicitudesPendientes().size());
        assertEquals(202L, partidaLeida.getSolicitudesPendientes().get(0).getId());
    }

    @Test
    void deserializadoraParcialExtraeTipoYDistinguirEmisorDeSolicitante() {
        IDeserializadoraParcial parcial = SerializadoraFactory.crearDeserializadoraParcial();

        JugadorDTO anfitrion = new JugadorDTO(101L, "Anfitrión", "avatar_1.png", true);
        JugadorDTO candidato = new JugadorDTO(202L, "Solicitante", "avatar_2.png", false);

        byte[] solicitudBytes = serializadora.serializar(new SolicitudIngresoDTO(
                TipoMensaje.SOLICITAR_UNIRSE,
                candidato,
                "127.0.0.1",
                7002
        ));
        assertEquals(TipoMensaje.SOLICITAR_UNIRSE, parcial.extraerTipo(solicitudBytes));
        assertEquals(202L, parcial.extraerJugador(solicitudBytes));

        SolicitudIngresoDTO aprobacion = new SolicitudIngresoDTO(
                TipoMensaje.APROBAR_INGRESO,
                null,
                101L,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        );
        byte[] aprobacionBytes = serializadora.serializar(aprobacion);
        assertEquals(TipoMensaje.APROBAR_INGRESO, parcial.extraerTipo(aprobacionBytes));
        assertEquals(101L, parcial.extraerJugador(aprobacionBytes));
        SolicitudIngresoDTO aprobacionLeida = assertInstanceOf(
                SolicitudIngresoDTO.class, serializadora.deserializar(aprobacionBytes));
        assertEquals(202L, aprobacionLeida.getSolicitante().getId());

        SolicitudIngresoDTO rechazo = new SolicitudIngresoDTO(
                TipoMensaje.RECHAZAR_INGRESO,
                "Rechazado por anfitrión",
                101L,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        );
        byte[] rechazoBytes = serializadora.serializar(rechazo);
        assertEquals(TipoMensaje.RECHAZAR_INGRESO, parcial.extraerTipo(rechazoBytes));
        assertEquals(101L, parcial.extraerJugador(rechazoBytes));

        SolicitudIngresoDTO aprobacionSinEmisorNiSala = new SolicitudIngresoDTO(
                TipoMensaje.APROBAR_INGRESO,
                candidato,
                List.of(),
                "127.0.0.1",
                7001
        );
        assertNull(parcial.extraerJugador(serializadora.serializar(aprobacionSinEmisorNiSala)));

        SolicitudIngresoDTO aprobacionFallbackSala = new SolicitudIngresoDTO(
                TipoMensaje.APROBAR_INGRESO,
                candidato,
                List.of(anfitrion),
                "127.0.0.1",
                7001
        );
        assertEquals(101L, parcial.extraerJugador(serializadora.serializar(aprobacionFallbackSala)));

        assertNull(parcial.extraerJugador(serializadora.serializar(new DominioDTO())));
        assertEquals(TipoMensaje.ESTADO, parcial.extraerTipo(serializadora.serializar(new DominioDTO())));

        assertThrows(SerializacionException.class, () -> parcial.extraerTipo(null));
        assertThrows(SerializacionException.class, () -> parcial.extraerTipo(new byte[0]));
        assertThrows(SerializacionException.class,
                () -> parcial.extraerTipo("{\"tipoMensaje\":\"NO_EXISTE\"}".getBytes(StandardCharsets.UTF_8)));
        assertThrows(SerializacionException.class,
                () -> parcial.extraerJugador("{corrupto".getBytes(StandardCharsets.UTF_8)));
    }

    private static JugadorDTO crearJugador(Long id, String nombre, String imagen) {
        return new JugadorDTO(id, nombre, imagen);
    }

    private static CasillaDTO crearCasilla(Long id, NombreTarjeta tarjeta, boolean marcada, int fila, int columna) {
        CasillaDTO casilla = new CasillaDTO();
        casilla.setId(id);
        casilla.setNumero(tarjeta.getNumero());
        casilla.setNombre(tarjeta);
        casilla.setImagen(String.format("img/tarjetas/%02d.png", tarjeta.getNumero()));
        casilla.setMarcada(marcada);
        casilla.setFila(fila);
        casilla.setColumna(columna);
        return casilla;
    }
}
