package com.mycompany.mvc_salaespera.vista;

import com.mycompany.mvc_salaespera.control.ControlSalaEspera;
import com.mycompany.mvc_salaespera.interfaces.IModeloSalaEspera;
import com.mycompany.mvc_salaespera.interfaces.IObserverSalaEspera;
import dtos.JugadorDTO;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.geom.AffineTransform;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.OverlayLayout;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Vista Swing de la sala de espera (CU 2) alineada al storyboard de Lotería Mexicana.
 */
public class VistaSalaEspera extends JFrame implements IObserverSalaEspera {

    private static final Color COLOR_FONDO = new Color(0xD4, 0x9B, 0x42);
    private static final Color COLOR_PANEL_SALA = new Color(0xBE, 0x7F, 0x1C);
    private static final Color COLOR_SCROLL_THUMB = new Color(0x9C, 0x67, 0x18);
    private static final Color COLOR_BOTON_OSCURO = new Color(0x2B, 0x2B, 0x2B);
    private static final Color COLOR_BOTON_HOVER = new Color(0x3F, 0x3F, 0x3F);
    private static final Color COLOR_BOTON_PRESSED = new Color(0x1C, 0x1C, 0x1C);
    private static final Color COLOR_BOTON_DESHABILITADO = new Color(0x6E, 0x65, 0x5B);
    private static final Color COLOR_BOTON_APROBAR_HOVER = new Color(0x2E, 0x6B, 0x42);
    private static final Color COLOR_BOTON_RECHAZAR_HOVER = new Color(0x94, 0x30, 0x28);
    private static final Color COLOR_TEXTO_OSCURO = new Color(0x11, 0x11, 0x11);
    private static final Color COLOR_TEXTO_MODAL = new Color(0x22, 0x22, 0x22);
    private static final Color COLOR_BLANCO = Color.WHITE;
    private static final Color COLOR_BORDE_MODAL = new Color(0x7A, 0x6A, 0x52);
    private static final Color COLOR_ESPERA_FONDO = new Color(0xFF, 0xF7, 0xE8);
    private static final Color COLOR_ESPERA_BORDE = new Color(0x8C, 0x62, 0x23);
    private static final Color COLOR_TEXTO_VACIO = new Color(0x52, 0x34, 0x09);

    private final IModeloSalaEspera modelo;
    private final ControlSalaEspera control;
    private final boolean esAnfitrion;

    private Runnable alIniciarPartida;
    private final AtomicBoolean transicionInicioEjecutada = new AtomicBoolean(false);

    private JPanel panelListaJugadores;
    private JButton btnIniciarPartida;
    private JLabel lblEstadoInvitado;
    private PanelModalSolicitud panelModalSolicitud;
    private JugadorDTO solicitudMostrada;

    public VistaSalaEspera(IModeloSalaEspera modelo, ControlSalaEspera control) {
        this(modelo, control, true);
    }

    public VistaSalaEspera(IModeloSalaEspera modelo, ControlSalaEspera control, boolean esAnfitrion) {
        this.modelo = Objects.requireNonNull(modelo, "El modelo de sala de espera no puede ser nulo.");
        this.control = Objects.requireNonNull(control, "El control de sala de espera no puede ser nulo.");
        this.esAnfitrion = esAnfitrion;

        inicializarComponentes();
        actualizarJugadoresEnSala(this.modelo.getJugadoresEnSala());
        this.modelo.suscribir(this);
    }

    private static final int MIN_JUGADORES_INICIO = 2;

    public void setAlIniciarPartida(Runnable alIniciarPartida) {
        this.alIniciarPartida = alIniciarPartida;
        actualizarEstadoBotonIniciar(this.modelo.getJugadoresEnSala());
    }

    private void actualizarEstadoBotonIniciar(List<JugadorDTO> jugadores) {
        if (btnIniciarPartida == null || !esAnfitrion) {
            return;
        }
        int cantidad = jugadores != null ? jugadores.size() : 0;
        boolean habilitado = alIniciarPartida != null && cantidad >= MIN_JUGADORES_INICIO;
        btnIniciarPartida.setEnabled(habilitado);
        if (alIniciarPartida == null) {
            btnIniciarPartida.setToolTipText("Disponible cuando se configure el inicio de partida");
        } else if (cantidad < MIN_JUGADORES_INICIO) {
            btnIniciarPartida.setToolTipText("Se requieren al menos 2 jugadores en la sala para iniciar la partida");
        } else {
            btnIniciarPartida.setToolTipText("Iniciar la partida con los jugadores en sala");
        }
    }

    private void inicializarComponentes() {
        setTitle(esAnfitrion
                ? "Lotería Mexicana — Sala de Espera (Anfitrión)"
                : "Lotería Mexicana — Sala de Espera");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(880, 560));
        setPreferredSize(new Dimension(1024, 620));

        JPanel contenedorCapas = new JPanel();
        contenedorCapas.setLayout(new OverlayLayout(contenedorCapas));

        FondoLoteria fondoPrincipal = new FondoLoteria();
        fondoPrincipal.setAlignmentX(0.5f);
        fondoPrincipal.setAlignmentY(0.5f);
        fondoPrincipal.setBorder(BorderFactory.createEmptyBorder(44, 96, 36, 96));

        fondoPrincipal.add(new PanelLogoLoteria(), BorderLayout.NORTH);
        fondoPrincipal.add(crearPanelCentroSala(), BorderLayout.CENTER);
        fondoPrincipal.add(crearPie(), BorderLayout.SOUTH);

        panelModalSolicitud = new PanelModalSolicitud();
        panelModalSolicitud.setAlignmentX(0.5f);
        panelModalSolicitud.setAlignmentY(0.5f);
        panelModalSolicitud.setVisible(false);

        // El componente agregado primero en OverlayLayout se dibuja arriba
        contenedorCapas.add(panelModalSolicitud);
        contenedorCapas.add(fondoPrincipal);

        getRootPane().registerKeyboardAction(
                e -> {
                    if (panelModalSolicitud.isVisible()) {
                        cerrarModalSolicitud();
                    }
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        setContentPane(contenedorCapas);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel crearPanelCentroSala() {
        JPanel envoltorio = new JPanel(new GridBagLayout());
        envoltorio.setOpaque(false);

        RoundedPanel tarjetaSala = new RoundedPanel(COLOR_PANEL_SALA, 24);
        tarjetaSala.setLayout(new BorderLayout(0, 14));
        tarjetaSala.setBorder(BorderFactory.createEmptyBorder(18, 42, 18, 22));
        tarjetaSala.setPreferredSize(new Dimension(760, 266));
        tarjetaSala.setMinimumSize(new Dimension(620, 220));

        JLabel lblTituloSala = new JLabel("Jugadores en sala", SwingConstants.CENTER);
        lblTituloSala.setFont(crearFuenteDisplay(21));
        lblTituloSala.setForeground(COLOR_TEXTO_OSCURO);

        panelListaJugadores = new JPanel();
        panelListaJugadores.setLayout(new BoxLayout(panelListaJugadores, BoxLayout.Y_AXIS));
        panelListaJugadores.setBackground(COLOR_PANEL_SALA);
        panelListaJugadores.setOpaque(true);
        panelListaJugadores.setBorder(BorderFactory.createEmptyBorder(4, 24, 4, 12));

        JScrollPane scroll = new JScrollPane(panelListaJugadores);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(COLOR_PANEL_SALA);
        scroll.getViewport().setOpaque(true);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        JScrollBar barraVertical = scroll.getVerticalScrollBar();
        barraVertical.setUnitIncrement(14);
        barraVertical.setPreferredSize(new Dimension(9, 0));
        barraVertical.setOpaque(false);
        barraVertical.setUI(new ScrollBarMinimalUI());

        tarjetaSala.add(lblTituloSala, BorderLayout.NORTH);
        tarjetaSala.add(scroll, BorderLayout.CENTER);

        envoltorio.add(tarjetaSala);
        return envoltorio;
    }

    private JPanel crearPie() {
        JPanel pie = new JPanel();
        pie.setOpaque(false);
        pie.setLayout(new BoxLayout(pie, BoxLayout.Y_AXIS));
        pie.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));

        btnIniciarPartida = new BotonOscuro("Iniciar partida", COLOR_BOTON_HOVER);
        btnIniciarPartida.setAlignmentX(CENTER_ALIGNMENT);
        btnIniciarPartida.setPreferredSize(new Dimension(204, 52));
        btnIniciarPartida.setMinimumSize(new Dimension(204, 52));
        btnIniciarPartida.setMaximumSize(new Dimension(204, 52));
        btnIniciarPartida.setFont(new Font("SansSerif", Font.BOLD, 20));
        btnIniciarPartida.setVisible(esAnfitrion);
        actualizarEstadoBotonIniciar(modelo.getJugadoresEnSala());
        btnIniciarPartida.addActionListener(e -> {
            List<JugadorDTO> actuales = modelo.getJugadoresEnSala();
            if (alIniciarPartida != null
                    && actuales != null
                    && actuales.size() >= MIN_JUGADORES_INICIO
                    && transicionInicioEjecutada.compareAndSet(false, true)) {
                alIniciarPartida.run();
            }
        });

        lblEstadoInvitado = new JLabel(
                "Esperando a que el anfitrión inicie la partida...",
                SwingConstants.CENTER
        );
        lblEstadoInvitado.setAlignmentX(CENTER_ALIGNMENT);
        lblEstadoInvitado.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblEstadoInvitado.setForeground(COLOR_TEXTO_OSCURO);
        lblEstadoInvitado.setOpaque(true);
        lblEstadoInvitado.setBackground(COLOR_ESPERA_FONDO);
        lblEstadoInvitado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_ESPERA_BORDE, 1),
                BorderFactory.createEmptyBorder(8, 22, 8, 22)
        ));
        lblEstadoInvitado.setVisible(!esAnfitrion);

        pie.add(btnIniciarPartida);
        pie.add(lblEstadoInvitado);
        return pie;
    }

    public void actualizarJugadoresEnSala(List<JugadorDTO> jugadores) {
        if (panelListaJugadores == null) {
            return;
        }
        List<JugadorDTO> lista = jugadores != null ? jugadores : List.of();
        panelListaJugadores.removeAll();

        if (lista.isEmpty()) {
            JLabel lblVacio = new JLabel("Aún no hay jugadores conectados en la sala.");
            lblVacio.setFont(new Font("SansSerif", Font.ITALIC, 15));
            lblVacio.setForeground(COLOR_TEXTO_VACIO);
            lblVacio.setAlignmentX(Component.LEFT_ALIGNMENT);
            lblVacio.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 4));
            panelListaJugadores.add(lblVacio);
        } else {
            for (JugadorDTO jugador : lista) {
                if (jugador != null) {
                    panelListaJugadores.add(crearFilaJugador(jugador));
                    panelListaJugadores.add(Box.createVerticalStrut(14));
                }
            }
        }
        actualizarEstadoBotonIniciar(lista);
        panelListaJugadores.revalidate();
        panelListaJugadores.repaint();
    }

    private JPanel crearFilaJugador(JugadorDTO jugador) {
        JPanel fila = new JPanel(new BorderLayout(18, 0));
        fila.setOpaque(false);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);

        PanelAvatar avatar = new PanelAvatar(jugador.getImagen(), 54);
        String nombre = (jugador.getNombre() == null || jugador.getNombre().isBlank())
                ? "Jugador"
                : jugador.getNombre().trim();

        JLabel lblNombre = new JLabel(nombre);
        lblNombre.setFont(new Font("SansSerif", Font.PLAIN, 18));
        lblNombre.setForeground(COLOR_TEXTO_OSCURO);

        fila.add(avatar, BorderLayout.WEST);
        fila.add(lblNombre, BorderLayout.CENTER);
        return fila;
    }

    public void mostrarModalSolicitud(JugadorDTO solicitante) {
        if (solicitante == null) {
            cerrarModalSolicitud();
            return;
        }
        if (panelModalSolicitud != null
                && panelModalSolicitud.isVisible()
                && mismoSolicitante(solicitudMostrada, solicitante)) {
            return;
        }
        this.solicitudMostrada = solicitante;
        if (panelModalSolicitud != null) {
            panelModalSolicitud.mostrar(solicitante);
        }
    }

    public void onAprobarClick() {
        JugadorDTO objetivo = solicitudMostrada != null ? solicitudMostrada : modelo.getSolicitudPendiente();
        if (objetivo == null || objetivo.getId() == null) {
            cerrarModalSolicitud();
            return;
        }
        Long id = objetivo.getId();
        cerrarModalSolicitud();
        control.aprobarSolicitud(id);
    }

    public void onRechazarClick() {
        JugadorDTO objetivo = solicitudMostrada != null ? solicitudMostrada : modelo.getSolicitudPendiente();
        if (objetivo == null || objetivo.getId() == null) {
            cerrarModalSolicitud();
            return;
        }
        Long id = objetivo.getId();
        cerrarModalSolicitud();
        control.rechazarSolicitud(id);
    }

    @Override
    public void update(IModeloSalaEspera modelo) {
        if (modelo == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            actualizarJugadoresEnSala(modelo.getJugadoresEnSala());
            if (modelo.isPartidaIniciada()) {
                cerrarModalSolicitud();
                if (alIniciarPartida != null && transicionInicioEjecutada.compareAndSet(false, true)) {
                    alIniciarPartida.run();
                }
                return;
            }
            if (!esAnfitrion) {
                cerrarModalSolicitud();
                return;
            }
            JugadorDTO pendiente = modelo.getSolicitudPendiente();
            if (pendiente != null) {
                mostrarModalSolicitud(pendiente);
            } else {
                cerrarModalSolicitud();
            }
        });
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible && esAnfitrion) {
            SwingUtilities.invokeLater(() -> {
                JugadorDTO pendiente = modelo.getSolicitudPendiente();
                if (isVisible() && pendiente != null) {
                    mostrarModalSolicitud(pendiente);
                }
            });
        } else if (!visible) {
            cerrarModalSolicitud();
        }
    }

    @Override
    public void dispose() {
        cerrarModalSolicitud();
        super.dispose();
    }

    private void cerrarModalSolicitud() {
        solicitudMostrada = null;
        if (panelModalSolicitud != null) {
            panelModalSolicitud.ocultar();
        }
    }

    private static boolean mismoSolicitante(JugadorDTO actual, JugadorDTO nuevo) {
        if (actual == null || nuevo == null) {
            return false;
        }
        if (actual.getId() != null && nuevo.getId() != null) {
            return actual.getId().equals(nuevo.getId());
        }
        return Objects.equals(actual.getNombre(), nuevo.getNombre());
    }

    private static Font crearFuenteDisplay(int tamanio) {
        return new Font("Comic Sans MS", Font.BOLD, tamanio);
    }

    /** Modal superpuesto blanco para aprobar o rechazar una solicitud de ingreso. */
    private final class PanelModalSolicitud extends JPanel {

        private final PanelAvatar avatarSolicitante;
        private final JTextArea txtMensaje;

        private PanelModalSolicitud() {
            setOpaque(false);
            setLayout(new GridBagLayout());

            MouseAdapter bloqueador = new MouseAdapter() {
            };
            addMouseListener(bloqueador);
            addMouseMotionListener(bloqueador);

            JPanel tarjeta = new JPanel(new BorderLayout(0, 14)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0, 0, 0, 38));
                    g2.fillRoundRect(3, 5, getWidth() - 6, getHeight() - 6, 22, 22);
                    g2.setColor(COLOR_BLANCO);
                    g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 20, 20);
                    g2.setColor(COLOR_BORDE_MODAL);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 20, 20);
                    g2.dispose();
                }
            };
            tarjeta.setOpaque(false);
            tarjeta.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
            tarjeta.setPreferredSize(new Dimension(472, 224));

            JPanel filaSuperior = new JPanel(new BorderLayout(12, 0));
            filaSuperior.setOpaque(false);

            JPanel izqTitulo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            izqTitulo.setOpaque(false);

            IconoInfo icono = new IconoInfo();
            JLabel lblTitulo = new JLabel("Solicitud de Ingreso");
            lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 21));
            lblTitulo.setForeground(COLOR_TEXTO_OSCURO);

            izqTitulo.add(icono);
            izqTitulo.add(lblTitulo);

            BotonCerrarX btnCerrar = new BotonCerrarX();
            btnCerrar.addActionListener(e -> cerrarModalSolicitud());

            filaSuperior.add(izqTitulo, BorderLayout.WEST);
            filaSuperior.add(btnCerrar, BorderLayout.EAST);

            JPanel cuerpoSolicitante = new JPanel(new BorderLayout(14, 0));
            cuerpoSolicitante.setOpaque(false);
            cuerpoSolicitante.setBorder(BorderFactory.createEmptyBorder(2, 50, 2, 14));

            avatarSolicitante = new PanelAvatar("avatar_gallo", 44);
            JPanel envolturaAvatar = new JPanel(new GridBagLayout());
            envolturaAvatar.setOpaque(false);
            envolturaAvatar.add(avatarSolicitante);

            txtMensaje = new JTextArea();
            txtMensaje.setEditable(false);
            txtMensaje.setFocusable(false);
            txtMensaje.setOpaque(false);
            txtMensaje.setLineWrap(true);
            txtMensaje.setWrapStyleWord(true);
            txtMensaje.setFont(new Font("SansSerif", Font.PLAIN, 18));
            txtMensaje.setForeground(COLOR_TEXTO_MODAL);
            txtMensaje.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

            cuerpoSolicitante.add(envolturaAvatar, BorderLayout.WEST);
            cuerpoSolicitante.add(txtMensaje, BorderLayout.CENTER);

            JPanel filaBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 0));
            filaBotones.setOpaque(false);
            filaBotones.setBorder(BorderFactory.createEmptyBorder(2, 50, 0, 0));

            BotonOscuro btnAprobar = new BotonOscuro("Aprobar", COLOR_BOTON_APROBAR_HOVER);
            btnAprobar.setFont(new Font("SansSerif", Font.BOLD, 18));
            btnAprobar.setPreferredSize(new Dimension(132, 44));
            btnAprobar.addActionListener(e -> onAprobarClick());

            BotonOscuro btnRechazar = new BotonOscuro("Rechazar", COLOR_BOTON_RECHAZAR_HOVER);
            btnRechazar.setFont(new Font("SansSerif", Font.BOLD, 18));
            btnRechazar.setPreferredSize(new Dimension(138, 44));
            btnRechazar.addActionListener(e -> onRechazarClick());

            filaBotones.add(btnAprobar);
            filaBotones.add(btnRechazar);

            tarjeta.add(filaSuperior, BorderLayout.NORTH);
            tarjeta.add(cuerpoSolicitante, BorderLayout.CENTER);
            tarjeta.add(filaBotones, BorderLayout.SOUTH);

            add(tarjeta);
        }

        private void mostrar(JugadorDTO solicitante) {
            String nombre = (solicitante.getNombre() == null || solicitante.getNombre().isBlank())
                    ? "Jugador desconocido"
                    : solicitante.getNombre().trim();
            avatarSolicitante.setAvatar(solicitante.getImagen());
            txtMensaje.setText(nombre + " desea unirse a la partida.");
            setVisible(true);
            revalidate();
            repaint();
        }

        private void ocultar() {
            setVisible(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(0, 0, 0, 42));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Encabezado con el logotipo "LOTERIA mexicana" fiel al storyboard. */
    private static final class PanelLogoLoteria extends JPanel {

        private static final char[] LETRAS_MEXICANA = {'m', 'e', 'x', 'i', 'c', 'a', 'n', 'a'};
        private static final Color[] COLORES_MEXICANA = {
            new Color(0x0A, 0x7B, 0x3E),
            new Color(0x0B, 0x6E, 0x5A),
            Color.WHITE,
            Color.WHITE,
            Color.WHITE,
            Color.WHITE,
            new Color(0xC9, 0x20, 0x27),
            new Color(0xC9, 0x20, 0x27)
        };
        private static final int[] OFFSETS_Y = {-1, 2, 0, 2, -1, 2, -2, 1};
        private static final double[] ANGULOS = {-0.05, 0.04, -0.04, 0.03, -0.03, 0.04, -0.04, 0.03};

        private PanelLogoLoteria() {
            setOpaque(false);
            setPreferredSize(new Dimension(460, 102));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int cx = getWidth() / 2;

            Font fontLoteria = new Font(Font.SERIF, Font.BOLD, 60);
            g2.setFont(fontLoteria);
            FontMetrics fmLoteria = g2.getFontMetrics();
            String titulo = "LOTERIA";
            int xLoteria = cx - fmLoteria.stringWidth(titulo) / 2;
            int yLoteria = 56;
            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.drawString(titulo, xLoteria, yLoteria);

            Font fontMexicana = new Font("Comic Sans MS", Font.BOLD, 30);
            g2.setFont(fontMexicana);
            FontMetrics fmMex = g2.getFontMetrics();

            int espaciadoExtra = 5;
            int anchoTotal = 0;
            for (char c : LETRAS_MEXICANA) {
                anchoTotal += fmMex.charWidth(c) + espaciadoExtra;
            }
            anchoTotal -= espaciadoExtra;

            int xActual = cx - anchoTotal / 2;
            int yBase = 88;
            for (int i = 0; i < LETRAS_MEXICANA.length; i++) {
                String letra = String.valueOf(LETRAS_MEXICANA[i]);
                int anchoLetra = fmMex.charWidth(LETRAS_MEXICANA[i]);
                AffineTransform previo = g2.getTransform();
                g2.translate(xActual + anchoLetra / 2.0, yBase + OFFSETS_Y[i]);
                g2.rotate(ANGULOS[i]);
                g2.setColor(COLORES_MEXICANA[i]);
                g2.drawString(letra, -anchoLetra / 2, 0);
                g2.setTransform(previo);
                xActual += anchoLetra + espaciadoExtra;
            }

            g2.dispose();
        }
    }

    /** Panel redondeado genérico. */
    private static final class RoundedPanel extends JPanel {

        private final int arc;

        private RoundedPanel(Color color, int arc) {
            this.arc = arc;
            setOpaque(false);
            setBackground(color);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Botón oscuro redondeado para acciones ("Iniciar partida", "Aprobar", "Rechazar"). */
    private static final class BotonOscuro extends JButton {

        private final Color colorHover;

        private BotonOscuro(String texto, Color colorHover) {
            super(texto);
            this.colorHover = colorHover != null ? colorHover : COLOR_BOTON_HOVER;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setForeground(COLOR_BLANCO);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fondo;
            if (!isEnabled()) {
                fondo = COLOR_BOTON_DESHABILITADO;
            } else if (getModel().isPressed()) {
                fondo = COLOR_BOTON_PRESSED;
            } else if (getModel().isRollover()) {
                fondo = colorHover;
            } else {
                fondo = COLOR_BOTON_OSCURO;
            }

            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

            String texto = getText();
            if (texto != null) {
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(texto)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.setColor(COLOR_BLANCO);
                g2.drawString(texto, x, y);
            }
            g2.dispose();
        }
    }

    /** Scrollbar vertical minimalista sin botones de flecha. */
    private static final class ScrollBarMinimalUI extends BasicScrollBarUI {

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return botonVacio();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return botonVacio();
        }

        private JButton botonVacio() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            // Track transparente sobre el panel de sala
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_SCROLL_THUMB);
            g2.fillRoundRect(
                    thumbBounds.x + 1,
                    thumbBounds.y + 2,
                    Math.max(4, thumbBounds.width - 2),
                    Math.max(20, thumbBounds.height - 4),
                    8,
                    8
            );
            g2.dispose();
        }
    }

    /** Icono circular de información "(i)" para los modales. */
    private static final class IconoInfo extends JComponent {

        private IconoInfo() {
            Dimension d = new Dimension(28, 28);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawOval(2, 2, getWidth() - 5, getHeight() - 5);
            g2.fillOval(getWidth() / 2 - 2, 7, 4, 4);
            g2.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(getWidth() / 2, 14, getWidth() / 2, 21);
            g2.dispose();
        }
    }

    /** Botón de cierre "×" para los modales. */
    private static final class BotonCerrarX extends JButton {

        private BotonCerrarX() {
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension d = new Dimension(30, 30);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover() || getModel().isPressed()) {
                g2.setColor(new Color(0, 0, 0, getModel().isPressed() ? 35 : 18));
                g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
            }
            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int pad = 8;
            g2.drawLine(pad, pad, getWidth() - pad, getHeight() - pad);
            g2.drawLine(getWidth() - pad, pad, pad, getHeight() - pad);
            g2.dispose();
        }
    }

    /** Retrato cuadrado Java2D para los cuatro avatares disponibles. */
    private static final class PanelAvatar extends JPanel {

        private String avatar;

        private PanelAvatar(String avatar, int tamanio) {
            this.avatar = avatar != null ? avatar : "avatar_gallo";
            setOpaque(false);
            Dimension dim = new Dimension(tamanio, tamanio);
            setPreferredSize(dim);
            setMinimumSize(dim);
            setMaximumSize(dim);
        }

        private void setAvatar(String avatar) {
            this.avatar = avatar != null ? avatar : "avatar_gallo";
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setClip(0, 0, w, h);

            double escala = Math.min(w, h) / 100.0;
            g2.scale(escala, escala);

            switch (avatar) {
                case "avatar_dama" -> dibujarDama(g2);
                case "avatar_catrin" -> dibujarCatrin(g2);
                case "avatar_luna" -> dibujarLuna(g2);
                default -> dibujarGallo(g2);
            }

            g2.setTransform(new AffineTransform());
            g2.setColor(new Color(0, 0, 0, 45));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRect(0, 0, w - 1, h - 1);
            g2.dispose();
        }

        private void dibujarGallo(Graphics2D g2) {
            g2.setColor(new Color(0xF6, 0xCF, 0x65));
            g2.fillRect(0, 0, 100, 100);
            g2.setColor(new Color(0xE8, 0xAE, 0x3C));
            g2.fillOval(-12, 62, 124, 52);

            g2.setColor(new Color(0xC9, 0x2A, 0x26));
            g2.fillOval(30, 13, 15, 19);
            g2.fillOval(42, 9, 16, 21);
            g2.fillOval(55, 14, 14, 18);

            g2.setColor(new Color(0xFB, 0xF5, 0xE6));
            g2.fillOval(26, 26, 48, 48);
            g2.fillOval(22, 60, 56, 48);

            g2.setColor(new Color(0xE0, 0x7A, 0x1F));
            int[] xPico = {68, 86, 68};
            int[] yPico = {42, 49, 56};
            g2.fillPolygon(xPico, yPico, 3);

            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.fillOval(55, 42, 7, 7);
            g2.setColor(COLOR_BLANCO);
            g2.fillOval(58, 43, 2, 2);

            g2.setColor(new Color(0xC9, 0x2A, 0x26));
            g2.fillOval(60, 55, 10, 16);
        }

        private void dibujarDama(Graphics2D g2) {
            g2.setColor(new Color(0xDF, 0x9A, 0xA6));
            g2.fillRect(0, 0, 100, 100);
            g2.setColor(new Color(0x5E, 0x35, 0x66));
            g2.fillOval(14, 72, 72, 42);

            g2.setColor(new Color(0x36, 0x22, 0x1C));
            g2.fillOval(25, 28, 50, 54);

            g2.setColor(new Color(0xF2, 0xCF, 0xAC));
            g2.fillOval(32, 34, 36, 40);

            g2.setColor(new Color(0x6E, 0x3B, 0x73));
            g2.fillOval(16, 22, 68, 17);
            g2.fillRoundRect(30, 12, 40, 18, 10, 10);
            g2.setColor(new Color(0xE5, 0x52, 0x67));
            g2.fillOval(61, 20, 11, 11);

            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.fillOval(40, 48, 5, 5);
            g2.fillOval(55, 48, 5, 5);
            g2.setColor(new Color(0xB8, 0x28, 0x35));
            g2.fillOval(46, 60, 8, 5);
        }

        private void dibujarCatrin(Graphics2D g2) {
            g2.setColor(new Color(0x7B, 0xAE, 0xA2));
            g2.fillRect(0, 0, 100, 100);
            g2.setColor(new Color(0x28, 0x25, 0x2A));
            g2.fillOval(12, 74, 76, 40);

            g2.setColor(new Color(0xF1, 0xCE, 0xAA));
            g2.fillOval(31, 34, 38, 42);

            g2.setColor(new Color(0x23, 0x20, 0x24));
            g2.fillRect(20, 29, 60, 8);
            g2.fillRect(30, 10, 40, 21);
            g2.setColor(new Color(0xC4, 0x2E, 0x2A));
            g2.fillRect(30, 24, 40, 5);

            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.fillOval(40, 48, 5, 5);
            g2.fillOval(55, 48, 5, 5);
            g2.fillOval(36, 57, 15, 7);
            g2.fillOval(49, 57, 15, 7);

            g2.setColor(new Color(0xC4, 0x2E, 0x2A));
            int[] xMonio = {37, 50, 63, 63, 50, 37};
            int[] yMonio = {76, 81, 76, 88, 83, 88};
            g2.fillPolygon(xMonio, yMonio, 6);
        }

        private void dibujarLuna(Graphics2D g2) {
            g2.setColor(new Color(0x24, 0x34, 0x5E));
            g2.fillRect(0, 0, 100, 100);
            g2.setColor(new Color(0x31, 0x45, 0x7A));
            g2.fillOval(8, 8, 84, 84);

            g2.setColor(new Color(0xF5, 0xD4, 0x6B));
            g2.fillOval(22, 20, 52, 52);
            g2.setColor(new Color(0x31, 0x45, 0x7A));
            g2.fillOval(38, 16, 44, 48);

            g2.setColor(new Color(0xFF, 0xF2, 0xC2));
            g2.fillOval(72, 24, 7, 7);
            g2.fillOval(70, 62, 6, 6);
            g2.fillOval(22, 74, 5, 5);
            g2.fillOval(54, 78, 4, 4);
        }
    }

    /** Fondo dorado con marco perimetral de cartas inclinadas estilo Lotería Mexicana. */
    private static final class FondoLoteria extends JPanel {

        private FondoLoteria() {
            setLayout(new BorderLayout());
            setOpaque(true);
            setBackground(COLOR_FONDO);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Borde superior
            dibujarCarta(g2, 95, -72, 118, 162, 1, new Color(0xF5, 0xDF, 0x4B), "15", TipoCarta.BARRIL);
            dibujarCarta(g2, 250, -96, 116, 158, -26, new Color(0x36, 0x99, 0xCF), "24", TipoCarta.ESTRELLA);
            dibujarCarta(g2, w / 2 - 58, -110, 116, 156, 0, new Color(0xF6, 0xE8, 0x4D), "16", TipoCarta.BANDERA);
            dibujarCarta(g2, w - 340, -96, 116, 158, 28, new Color(0xA6, 0xD3, 0x99), "27", TipoCarta.CORAZON);
            dibujarCarta(g2, w - 165, -48, 122, 166, 36, new Color(0xD8, 0xE7, 0xEC), "20", TipoCarta.PAJARO);

            // Borde izquierdo
            dibujarCarta(g2, -26, 20, 122, 168, 13, new Color(0x69, 0xBD, 0xCF), "6", TipoCarta.SIRENA);
            dibujarCarta(g2, -46, h / 2 - 86, 120, 166, -21, new Color(0xE8, 0xEC, 0xEF), "41", TipoCarta.ROSA);
            dibujarCarta(g2, -42, h - 220, 122, 168, -32, new Color(0x3A, 0xA7, 0xDB), "35", TipoCarta.ESTRELLA);
            dibujarCarta(g2, -16, h - 102, 122, 166, -28, new Color(0xF4, 0xDE, 0x44), "2", TipoCarta.DIABLO);

            // Borde derecho
            dibujarCarta(g2, w - 26, h / 2 - 140, 116, 164, 0, new Color(0xBF, 0xE7, 0xF0), "11", TipoCarta.BARRIL);
            dibujarCarta(g2, w - 62, h - 215, 122, 168, -32, new Color(0xF5, 0xE6, 0x92), "44", TipoCarta.CORAZON);
            dibujarCarta(g2, w - 148, h - 106, 124, 168, -34, new Color(0xD8, 0xEB, 0xF5), "3", TipoCarta.DAMA);

            // Borde inferior
            dibujarCarta(g2, 145, h - 68, 120, 164, -24, new Color(0x63, 0xB7, 0xDE), "29", TipoCarta.BARRIL);
            dibujarCarta(g2, w / 2 - 150, h - 42, 118, 160, 0, new Color(0xF2, 0xE8, 0xA8), "40", TipoCarta.SOL);
            dibujarCarta(g2, w / 2 + 42, h - 42, 116, 160, 0, new Color(0x88, 0xC8, 0xE8), "32", TipoCarta.PAJARO);
            dibujarCarta(g2, w - 315, h - 46, 116, 160, 24, new Color(0xD8, 0xEC, 0xF2), "33", TipoCarta.ESTRELLA);

            g2.dispose();
        }

        private enum TipoCarta {
            SIRENA, BARRIL, BANDERA, CORAZON, PAJARO, ROSA, ESTRELLA, DIABLO, SOL, DAMA
        }

        private void dibujarCarta(
                Graphics2D g2, int x, int y, int w, int h, double angulo, Color fondoCarta, String numero, TipoCarta tipo) {
            AffineTransform previo = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(Math.toRadians(angulo), w / 2.0, h / 2.0);

            g2.setColor(new Color(0, 0, 0, 35));
            g2.fillRect(3, 4, w, h);

            g2.setColor(COLOR_BLANCO);
            g2.fillRect(0, 0, w, h);

            int pad = 8;
            g2.setColor(fondoCarta);
            g2.fillRect(pad, pad, w - pad * 2, h - pad * 2);

            dibujarMotivoCarta(g2, pad, pad, w - pad * 2, h - pad * 2, tipo);

            g2.setColor(new Color(0x38, 0x33, 0x2B));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRect(pad, pad, w - pad * 2, h - pad * 2);

            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(COLOR_TEXTO_OSCURO);
            g2.drawString(numero, pad + 5, pad + 15);

            g2.setTransform(previo);
        }

        private void dibujarMotivoCarta(Graphics2D g2, int x, int y, int w, int h, TipoCarta tipo) {
            int cx = x + w / 2;
            int cy = y + h / 2;
            switch (tipo) {
                case SIRENA -> {
                    g2.setColor(new Color(0x2F, 0x90, 0xB5));
                    g2.fillRect(x, cy + 16, w, h - (cy + 16 - y));
                    g2.setColor(new Color(0xD8, 0x31, 0x35));
                    g2.fillOval(cx - 24, cy + 4, 48, 34);
                    g2.setColor(new Color(0xF0, 0xC6, 0xA8));
                    g2.fillOval(cx - 12, cy - 26, 24, 26);
                }
                case BARRIL -> {
                    g2.setColor(new Color(0x9C, 0x5B, 0x2B));
                    g2.fillRoundRect(cx - 26, cy - 22, 52, 54, 18, 18);
                    g2.setColor(new Color(0x1E, 0x7A, 0x3A));
                    g2.fillRect(cx - 25, cy - 8, 50, 26);
                }
                case BANDERA -> {
                    g2.setColor(new Color(0x10, 0x7E, 0x3E));
                    g2.fillRect(cx - 30, cy - 22, 20, 44);
                    g2.setColor(COLOR_BLANCO);
                    g2.fillRect(cx - 10, cy - 22, 20, 44);
                    g2.setColor(new Color(0xC9, 0x20, 0x27));
                    g2.fillRect(cx + 10, cy - 22, 20, 44);
                }
                case CORAZON -> {
                    g2.setColor(new Color(0xD6, 0x28, 0x28));
                    g2.fillOval(cx - 24, cy - 18, 26, 26);
                    g2.fillOval(cx - 2, cy - 18, 26, 26);
                    int[] px = {cx - 24, cx + 24, cx};
                    int[] py = {cy - 2, cy - 2, cy + 30};
                    g2.fillPolygon(px, py, 3);
                }
                case PAJARO -> {
                    g2.setColor(new Color(0xC9, 0x31, 0x27));
                    g2.fillOval(cx - 18, cy - 28, 34, 44);
                    g2.setColor(new Color(0x2D, 0x8F, 0x4E));
                    g2.fillOval(cx - 10, cy - 6, 26, 36);
                    g2.setColor(new Color(0xF0, 0xC6, 0x38));
                    g2.fillOval(cx - 14, cy - 12, 16, 22);
                }
                case ROSA -> {
                    g2.setColor(new Color(0x22, 0x75, 0x3B));
                    g2.fillRect(cx - 3, cy + 6, 6, 36);
                    g2.setColor(new Color(0xD1, 0x26, 0x47));
                    g2.fillOval(cx - 24, cy - 26, 48, 44);
                    g2.setColor(new Color(0x9E, 0x16, 0x31));
                    g2.fillOval(cx - 12, cy - 16, 24, 22);
                }
                case ESTRELLA -> {
                    g2.setColor(COLOR_BLANCO);
                    int[] xs = {cx, cx + 9, cx + 30, cx + 12, cx + 18, cx, cx - 18, cx - 12, cx - 30, cx - 9};
                    int[] ys = {cy - 30, cy - 9, cy - 9, cy + 4, cy + 28, cy + 13, cy + 28, cy + 4, cy - 9, cy - 9};
                    g2.fillPolygon(xs, ys, 10);
                }
                case DIABLO -> {
                    g2.setColor(new Color(0xC9, 0x27, 0x27));
                    g2.fillOval(cx - 16, cy - 24, 32, 34);
                    g2.fillRoundRect(cx - 18, cy + 6, 36, 36, 10, 10);
                }
                case SOL -> {
                    g2.setColor(new Color(0xE8, 0x9C, 0x24));
                    g2.fillOval(cx - 22, cy - 22, 44, 44);
                }
                case DAMA -> {
                    g2.setColor(new Color(0x2A, 0x8F, 0x9E));
                    int[] xs = {cx - 24, cx + 24, cx + 14, cx - 14};
                    int[] ys = {cy + 36, cy + 36, cy - 6, cy - 6};
                    g2.fillPolygon(xs, ys, 4);
                    g2.setColor(new Color(0xD8, 0x38, 0x5A));
                    g2.fillOval(cx - 14, cy - 30, 28, 22);
                }
            }
        }
    }
}
