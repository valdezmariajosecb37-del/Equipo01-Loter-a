/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.MVCJugarTurno;

import dtos.AccionDTO;
import dtos.CasillaDTO;
import dtos.JugadorDTO;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 *
 * @author nafbr
 */
public class VistaTablero extends JFrame implements IObserverTablero {

    //Está aqui pq no hay un negorio real todavía, no me fusilen
    public static final int MAX_JUGADORES = 4;
    public static final int MAX_RIVALES = MAX_JUGADORES - 1;

    private static final Color COLOR_FONDO = new Color(196, 160, 110);
    private static final Color COLOR_RIVAL = new Color(218, 132, 49);
    private static final Color COLOR_BOTON = new Color(31, 31, 31);
    private static final Color COLOR_TEXTO = new Color(24, 24, 24);
    private static final Color COLOR_CARTA = new Color(248, 244, 228);

    // SOLO conoce al control tablero y observa al IModeloTablero
    private final ControlTablero control;
    private final IModeloTablero modelo;
    private javax.swing.Timer timerVisual;
    private final PanelTarjetaActual panelTarjeta;
    private final PanelCarta panelCarta;
    private final Map<String, RepresentacionJugador> rivalesMap = new HashMap<>();
    private JPanel panelRivales;
    private final JLabel lblPuntosLateral;
    private final JLabel lblError;
    private final Map<String, JButton> botonesAccion = new HashMap<>();
    private JPanel panelBotonesAccion;

    public VistaTablero(IModeloTablero modelo, ControlTablero control) {
        this.modelo = modelo;
        this.control = control;

        setTitle("Lotería — " + modelo.getNombreJugadorLocal());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 520));
        setPreferredSize(new Dimension(880, 560));

        // Los componentes existentes conservan su lógica; aquí sólo se ajusta
        // su tamaño y su jerarquía visual.
        panelTarjeta = new PanelTarjetaActual();
        panelCarta = new PanelCarta(modelo.getCartaJugador(), this::onMarcarCasilla);
        panelTarjeta.setPreferredSize(new Dimension(120, 244));
        panelTarjeta.setMinimumSize(new Dimension(120, 244));
        panelTarjeta.setMaximumSize(new Dimension(120, 244));
        panelCarta.setPreferredSize(new Dimension(220, 346));
        panelCarta.setMinimumSize(new Dimension(220, 300));
        panelCarta.setMaximumSize(new Dimension(220, 346));
        panelCarta.setBorder(BorderFactory.createLineBorder(COLOR_CARTA, 3));
        ajustarTituloPanelCarta();

        lblPuntosLateral = new JLabel("0 Puntos", SwingConstants.CENTER);
        lblPuntosLateral.setFont(new Font("SansSerif", Font.PLAIN, 21));
        lblPuntosLateral.setForeground(COLOR_TEXTO);

        lblError = new JLabel(" ", SwingConstants.CENTER);
        lblError.setForeground(new Color(140, 20, 20));
        lblError.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblError.setOpaque(false);
        lblError.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        JPanel root = new FondoLoteria();
        root.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        JPanel top = crearPanelSuperior(modelo);
        JPanel centro = crearPanelCentral();
        JPanel areaCentral = crearAreaCentral(centro);

        JPanel zonaError = new JPanel(new BorderLayout());
        zonaError.setOpaque(false);
        zonaError.setBorder(BorderFactory.createEmptyBorder(0, 28, 8, 28));
        zonaError.add(lblError, BorderLayout.CENTER);

        root.add(top, BorderLayout.NORTH);
        root.add(areaCentral, BorderLayout.CENTER);
        root.add(zonaError, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);

        modelo.suscribir(this);
    }

    /**
     * Encabezado del tablero: muestra exclusivamente a los rivales en rectángulos naranjas.
     */
    private JPanel crearPanelSuperior(IModeloTablero modelo) {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(8, 30, 8, 30));
        top.setPreferredSize(new Dimension(820, 120));

        panelRivales = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 4));
        panelRivales.setOpaque(false);
        top.add(panelRivales, BorderLayout.CENTER);

        actualizarRivalesDinamicos(modelo.getRivales());
        return top;
    }

    private JPanel wrapRivalPanel(RepresentacionJugador r) {
        JPanel wrap = new RoundedPanel(COLOR_RIVAL, 12);
        wrap.setPreferredSize(new Dimension(176, 104));
        wrap.setMinimumSize(new Dimension(140, 96));
        wrap.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        r.setVisible(true);
        wrap.add(r, BorderLayout.CENTER);
        return wrap;
    }

    private void actualizarRivalesDinamicos(java.util.List<JugadorDTO> rivalesActuales) {
        if (panelRivales == null) {
            return;
        }
        panelRivales.removeAll();

        if (rivalesActuales != null) {
            for (JugadorDTO dto : rivalesActuales) {
                String clave = dto.getId() != null ? String.valueOf(dto.getId()) : dto.getNombre();
                RepresentacionJugador rep = rivalesMap.computeIfAbsent(
                        clave,
                        k -> new RepresentacionJugador(k, dto.getNombre() != null ? dto.getNombre() : "Jugador")
                );

                if (dto.getDetalle() != null) {
                    rep.setPuntaje(dto.getDetalle().getPuntaje());
                    if (dto.getDetalle().getCarta() != null && dto.getDetalle().getCarta().getCasillas() != null) {
                        boolean[][] m = new boolean[4][4];
                        for (CasillaDTO c : dto.getDetalle().getCarta().getCasillas()) {
                            if (c.getFila() >= 0 && c.getFila() < 4 && c.getColumna() >= 0 && c.getColumna() < 4) {
                                m[c.getFila()][c.getColumna()] = c.isMarcada();
                            }
                        }
                        rep.actualizarMarcadas(m);
                    }
                }

                panelRivales.add(wrapRivalPanel(rep));
            }
        }

        panelRivales.revalidate();
        panelRivales.repaint();
        if (panelRivales.getParent() != null) {
            panelRivales.getParent().revalidate();
            panelRivales.getParent().repaint();
        }
    }

    private void ajustarTituloPanelCarta() {
        if (panelCarta.getComponentCount() > 0
                && panelCarta.getComponent(0) instanceof JLabel titulo) {
            titulo.setFont(new Font("Serif", Font.BOLD, 9));
            titulo.setForeground(Color.BLACK);
        }
    }

    private JPanel crearPanelCentral() {
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setPreferredSize(new Dimension(706, 360));
        centro.setMinimumSize(new Dimension(706, 360));
        centro.setMaximumSize(new Dimension(706, 360));
        centro.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        JPanel columnaCarta = new JPanel(new BorderLayout());
        columnaCarta.setOpaque(false);
        columnaCarta.setPreferredSize(new Dimension(120, 360));
        columnaCarta.setMinimumSize(new Dimension(120, 360));
        columnaCarta.setMaximumSize(new Dimension(120, 360));
        columnaCarta.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        columnaCarta.add(panelTarjeta, BorderLayout.NORTH);

        JPanel columnaTabla = new JPanel(new BorderLayout());
        columnaTabla.setOpaque(false);
        columnaTabla.setPreferredSize(new Dimension(220, 360));
        columnaTabla.setMinimumSize(new Dimension(220, 360));
        columnaTabla.setMaximumSize(new Dimension(220, 360));
        columnaTabla.add(panelCarta, BorderLayout.NORTH);

        JPanel columnaAcciones = new JPanel(new BorderLayout());
        columnaAcciones.setOpaque(false);
        columnaAcciones.setPreferredSize(new Dimension(230, 360));
        columnaAcciones.setMinimumSize(new Dimension(230, 360));
        columnaAcciones.setMaximumSize(new Dimension(230, 360));
        columnaAcciones.add(crearPanelAcciones(), BorderLayout.NORTH);

        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridx = 0;
        restricciones.gridy = 0;
        restricciones.anchor = GridBagConstraints.NORTH;
        restricciones.fill = GridBagConstraints.NONE;
        restricciones.insets = new Insets(0, 0, 0, 92);
        centro.add(columnaCarta, restricciones);

        restricciones.gridx = 1;
        restricciones.insets = new Insets(0, 0, 0, 44);
        centro.add(columnaTabla, restricciones);

        restricciones.gridx = 2;
        restricciones.anchor = GridBagConstraints.CENTER;
        restricciones.insets = new Insets(0, 0, 0, 0);
        centro.add(columnaAcciones, restricciones);

        return centro;
    }

    private JPanel crearAreaCentral(JPanel centro) {
        JPanel area = new JPanel(new GridBagLayout());
        area.setOpaque(false);
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.anchor = GridBagConstraints.CENTER;
        restricciones.fill = GridBagConstraints.NONE;
        restricciones.insets = new Insets(0, 58, 0, 0);
        area.add(centro, restricciones);
        return area;
    }

    private JPanel crearPanelAcciones() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(230, 340));
        panel.setMinimumSize(new Dimension(230, 340));
        panel.setMaximumSize(new Dimension(230, 340));
        panel.setBorder(BorderFactory.createEmptyBorder(60, 8, 8, 8));

        panelBotonesAccion = new JPanel(new GridLayout(0, 1, 0, 10));
        panelBotonesAccion.setOpaque(false);
        actualizarBotonesAccion(modelo.getAcciones());

        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridx = 0;
        restricciones.gridy = 0;
        restricciones.anchor = GridBagConstraints.NORTH;
        panel.add(panelBotonesAccion, restricciones);

        lblPuntosLateral.setAlignmentX(CENTER_ALIGNMENT);
        lblPuntosLateral.setPreferredSize(new Dimension(190, 30));
        restricciones.gridy = 1;
        restricciones.insets = new Insets(30, 0, 0, 0);
        panel.add(lblPuntosLateral, restricciones);

        JButton abandonar = new JButton("Abandonar partida");
        abandonar.setFont(new Font("SansSerif", Font.PLAIN, 14));
        abandonar.setAlignmentX(CENTER_ALIGNMENT);
        abandonar.setBorderPainted(false);
        abandonar.setContentAreaFilled(false);
        abandonar.setOpaque(false);
        abandonar.setFocusPainted(false);
        abandonar.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        abandonar.setForeground(new Color(0, 45, 190));
        abandonar.setPreferredSize(new Dimension(190, 24));
        abandonar.setMaximumSize(new Dimension(190, 24));
        abandonar.addActionListener(e -> {
            if (timerVisual != null) {
                timerVisual.stop();
            }
            control.abandonarPartida();
            dispose();
        });
        restricciones.gridy = 2;
        restricciones.insets = new Insets(30, 0, 0, 0);
        panel.add(abandonar, restricciones);

        return panel;
    }

    private void actualizarBotonesAccion(java.util.List<AccionDTO> acciones) {
        if (panelBotonesAccion == null || acciones == null) {
            return;
        }
        if (botonesAccion.size() != acciones.size()) {
            panelBotonesAccion.removeAll();
            botonesAccion.clear();
            for (AccionDTO a : acciones) {
                JButton b = new RoundedButton(formatearNombreAccion(a.getNombre()));
                b.setFont(new Font("SansSerif", Font.BOLD, 16));
                b.setForeground(Color.WHITE);
                b.setBackground(COLOR_BOTON);
                b.setFocusPainted(false);
                b.setBorderPainted(false);
                b.setContentAreaFilled(false);
                b.setHorizontalAlignment(SwingConstants.CENTER);
                b.setPreferredSize(new Dimension(160, 30));
                b.setMinimumSize(new Dimension(160, 30));
                b.setMaximumSize(new Dimension(160, 30));
                b.addActionListener(e -> onReclamar(a));
                botonesAccion.put(a.getNombre().toString(), b);
                panelBotonesAccion.add(b);
            }
            panelBotonesAccion.revalidate();
            panelBotonesAccion.repaint();
        }
        for (AccionDTO a : acciones) {
            JButton b = botonesAccion.get(a.getNombre().toString());
            if (b != null && a.isRealizada()) {
                b.setBackground(new Color(160, 180, 200));
                b.setForeground(Color.DARK_GRAY);
            }
        }
    }
    
    private String formatearNombreAccion(com.mycompany.loteria_comun.enums.NombreAccion accion) {
        if (accion == null) return "";
        return switch (accion) {
            case LLENA -> "Llena";
            case CENTRO -> "Centro";
            case LINEA -> "Chorro";
            case CRUZ -> "Cruz";
            case CUATRO_ESQUINAS -> "Cuatro Esquinas";
        };
    }

    private void onMarcarCasilla(CasillaDTO casilla) {
        control.marcarCasilla(casilla);
    }

    private void onReclamar(AccionDTO accion) {
        control.reclamarPuntaje(accion);
    }

    public void iniciar() {
        setVisible(true);
        if (timerVisual == null) {
            timerVisual = new javax.swing.Timer(1000, e -> {
                if (!modelo.isPartidaTerminada()
                        && modelo.getTarjetaActual() != null
                        && modelo.getSegundosRestantes() > 0) {
                    control.tickTemporizador(modelo.getSegundosRestantes() - 1);
                }
            });
        }
        timerVisual.start();
    }

    @Override
    public void update(IModeloTablero modelo) {
        // El observer solo actualiza la presentación a partir del modelo
        panelTarjeta.mostrarTarjeta(modelo.getTarjetaActual());
        panelTarjeta.mostrarSegundos(modelo.getSegundosRestantes());
        panelCarta.mostrarCartaActualizada();
        actualizarRivalesDinamicos(modelo.getRivales());

        int puntos = modelo.consultarPuntaje();
        lblPuntosLateral.setText(puntos + " Puntos");

        String msg = modelo.getError();
        if (modelo.isPartidaTerminada()) {
            String ganador = modelo.getNombreGanador();
            msg = (ganador != null && !ganador.isBlank())
                    ? "¡Partida terminada! Ganador: " + ganador
                    : "¡Partida terminada!";
        }
        if (msg != null && !msg.isBlank()) {
            lblError.setText(msg);
            lblError.setForeground(new Color(160, 20, 20));
            lblError.setFont(new Font("SansSerif", Font.BOLD, 16));
            lblError.setOpaque(true);
            lblError.setBackground(new Color(255, 220, 180));
            lblError.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(160, 60, 20), 2),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)
            ));
        } else {
            lblError.setText(" ");
            lblError.setOpaque(false);
            lblError.setBackground(null);
            lblError.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            lblError.setFont(new Font("SansSerif", Font.PLAIN, 12));
        }

        actualizarBotonesAccion(modelo.getAcciones());
    }

    /** Panel redondeado usado para los huecos de los jugadores remotos. */
    private static final class RoundedPanel extends JPanel {

        private final int arc;

        private RoundedPanel(Color color, int arc) {
            this.arc = arc;
            setOpaque(false);
            setBackground(color);
            setLayout(new BorderLayout());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
        }
    }

    /** Botón plano y redondeado, sin depender de una biblioteca externa. */
    private static final class RoundedButton extends JButton {

        private RoundedButton(String text) {
            super(text);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
        }

        @Override
        public void paint(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color colorBase = getBackground() == null ? COLOR_BOTON : getBackground();
            Color colorFondo = colorBase;
            if (!isEnabled()) {
                colorFondo = colorBase.darker();
            } else if (getModel().isPressed()) {
                colorFondo = colorBase.darker();
            } else if (getModel().isRollover()) {
                colorFondo = colorBase.brighter();
            }

            g2.setColor(colorFondo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

            String texto = getText();
            if (texto != null) {
                FontMetrics metricas = g2.getFontMetrics(getFont());
                int x = (getWidth() - metricas.stringWidth(texto)) / 2;
                int y = (getHeight() - metricas.getHeight()) / 2 + metricas.getAscent();
                g2.setColor(isEnabled() ? getForeground() : Color.DARK_GRAY);
                g2.drawString(texto, x, y);
            }

            if (hasFocus() && isFocusPainted()) {
                g2.setColor(new Color(255, 255, 255, 130));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 15, 15);
            }
            g2.dispose();
        }
    }

    /** Avatar mínimo para el jugador local, dibujado sin recursos externos. */
    private static final class AvatarPlaceholder extends JPanel {

        private AvatarPlaceholder(String nombre) {
            setOpaque(false);
            setPreferredSize(new Dimension(52, 52));
            setMinimumSize(new Dimension(52, 52));
            String texto = nombre == null || nombre.isBlank() ? "?" : nombre.substring(0, 1).toUpperCase();
            setToolTipText(texto);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 82, 70));
            g2.fillRoundRect(0, 0, 52, 52, 4, 4);
            g2.setColor(new Color(224, 199, 137));
            g2.fillOval(16, 7, 21, 23);
            g2.fillOval(11, 29, 31, 25);
            g2.setColor(new Color(118, 77, 54));
            g2.fillOval(20, 16, 5, 5);
            g2.fillOval(28, 16, 5, 5);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(21, 26, 31, 26);
            g2.dispose();
        }
    }

    /**
     * Fondo decorativo de cartas, similar al marco del storyboard. Es sólo
     * pintura: los componentes interactivos siguen usando layout managers.
     */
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

            int ancho = getWidth();
            int alto = getHeight();
            Color azul = new Color(93, 177, 191);
            Color verde = new Color(124, 161, 74);
            Color amarillo = new Color(235, 195, 54);
            Color rojo = new Color(190, 59, 47);

            dibujarCarta(g2, -38, -48, 105, 148, -17, 7, azul);
            dibujarCarta(g2, 78, -66, 94, 136, 9, 3, verde);
            dibujarCarta(g2, ancho - 86, -47, 112, 159, 16, 12, rojo);
            dibujarCarta(g2, ancho - 38, 76, 98, 145, -19, 8, azul);
            dibujarCarta(g2, -45, alto / 2 - 74, 102, 148, 15, 6, amarillo);
            dibujarCarta(g2, ancho - 42, alto / 2 - 48, 94, 137, -14, 9, rojo);
            dibujarCarta(g2, 76, alto - 55, 108, 152, -11, 11, azul);
            dibujarCarta(g2, ancho - 122, alto - 45, 108, 150, 18, 4, verde);

            g2.dispose();
        }

        private void dibujarCarta(Graphics2D g2, int x, int y, int ancho, int alto,
                                   double angulo, int numero, Color acento) {
            AffineTransform transformacion = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(Math.toRadians(angulo), ancho / 2.0, alto / 2.0);

            g2.setColor(COLOR_CARTA);
            g2.fillRoundRect(0, 0, ancho, alto, 6, 6);
            g2.setColor(acento);
            g2.fillRect(6, 6, ancho - 12, Math.max(16, alto / 6));
            g2.setColor(new Color(100, 94, 77));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRect(6, 6, ancho - 13, alto - 13);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString(String.valueOf(numero), 8, alto - 10);
            g2.drawLine(10, alto - 35, ancho - 12, alto - 35);

            g2.setTransform(transformacion);
        }
    }
}
