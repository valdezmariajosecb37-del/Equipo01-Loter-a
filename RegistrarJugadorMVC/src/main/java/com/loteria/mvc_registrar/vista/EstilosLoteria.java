package com.loteria.mvc_registrar.vista;

import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.ComboPopup;

/**
 * Paleta, tipografía, controles Swing personalizados y cargador asíncrono de
 * imágenes de red para alinear todas las pantallas de Registrar Jugador con el storyboard.
 */
final class EstilosLoteria {

    static final Color COLOR_FONDO = new Color(215, 154, 58);
    static final Color COLOR_CARTA = new Color(250, 246, 232);
    static final Color COLOR_CAMPO = new Color(252, 249, 241);
    static final Color COLOR_BOTON = new Color(46, 39, 34);
    static final Color COLOR_TEXTO = new Color(26, 20, 15);
    static final Color COLOR_TEXTO_SUAVE = new Color(74, 54, 34);
    static final Color COLOR_BORDE_CAMPO = new Color(118, 86, 46);
    static final Color COLOR_SELECCION_SUAVE = new Color(236, 198, 126);
    static final Color COLOR_ERROR = new Color(156, 24, 24);
    static final Color COLOR_ENLACE = new Color(10, 44, 224);

    private static final String FAMILIA_SERIF = elegirFamiliaFuente(
            new String[]{"Georgia", "Bookman Old Style", "Times New Roman", "Serif"}, Font.SERIF);
    private static final String FAMILIA_MONO = elegirFamiliaFuente(
            new String[]{"Courier New", "Consolas", "Lucida Console", "Monospaced"}, Font.MONOSPACED);
    private static final String FAMILIA_SANS = elegirFamiliaFuente(
            new String[]{"Segoe UI", "Trebuchet MS", "Arial", "SansSerif"}, Font.SANS_SERIF);

    private static final Map<String, BufferedImage> CACHE_IMAGENES = new ConcurrentHashMap<>();
    private static final Set<String> DESCARGAS_EN_CURSO = ConcurrentHashMap.newKeySet();
    private static final ExecutorService DESCARGADOR = Executors.newFixedThreadPool(3, r -> {
        Thread hilo = new Thread(r, "cargador-avatares-red");
        hilo.setDaemon(true);
        return hilo;
    });

    private EstilosLoteria() {
    }

    private static String elegirFamiliaFuente(String[] candidatas, String respaldo) {
        try {
            String[] disponibles = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (String candidata : candidatas) {
                for (String disp : disponibles) {
                    if (disp.equalsIgnoreCase(candidata)) {
                        return disp;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return respaldo;
    }

    static Font fuenteTitulo(int tamano) {
        return new Font(FAMILIA_SERIF, Font.BOLD, tamano);
    }

    static Font fuenteSubtitulo(int tamano) {
        return new Font(FAMILIA_MONO, Font.BOLD, tamano);
    }

    static Font fuenteEtiqueta(int estilo, int tamano) {
        return new Font(FAMILIA_SANS, estilo, tamano);
    }

    static void configurarVentanaBase(JFrame frame, String titulo, ControlRegistrarJugador control) {
        frame.setTitle(titulo);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setMinimumSize(new Dimension(860, 560));
        frame.setPreferredSize(new Dimension(920, 590));
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (control != null) {
                    control.abandonarPartida();
                }
            }
        });
    }

    /**
     * Construye el encabezado tradicional "LOTERIA / mexicana" fiel al storyboard,
     * pintando "mexicana" con tipografía pixel/bloque multicolor.
     */
    static JPanel crearTituloLoteria(int tamanoLoteria, int tamanoMexicana) {
        JPanel contenedor = new JPanel();
        contenedor.setOpaque(false);
        contenedor.setLayout(new BoxLayout(contenedor, BoxLayout.Y_AXIS));

        JLabel lblLoteria = new JLabel("LOTERIA", SwingConstants.CENTER);
        lblLoteria.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        lblLoteria.setFont(fuenteTitulo(tamanoLoteria));
        lblLoteria.setForeground(COLOR_TEXTO);

        PixelPalabraMexicana panelMexicana = new PixelPalabraMexicana(tamanoMexicana);
        panelMexicana.setAlignmentX(JComponent.CENTER_ALIGNMENT);

        contenedor.add(lblLoteria);
        contenedor.add(Box.createVerticalStrut(2));
        contenedor.add(panelMexicana);
        return contenedor;
    }

    static JLabel crearEtiquetaMensaje() {
        JLabel lbl = new JLabel(" ", SwingConstants.CENTER);
        lbl.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        lbl.setFont(fuenteEtiqueta(Font.BOLD, 13));
        lbl.setForeground(COLOR_ERROR);
        return lbl;
    }

    static void actualizarMensaje(JLabel lbl, String error, String estado) {
        if (error != null && !error.isBlank()) {
            lbl.setForeground(COLOR_ERROR);
            lbl.setText(error);
        } else if (estado != null && !estado.isBlank()) {
            lbl.setForeground(COLOR_TEXTO_SUAVE);
            lbl.setText(estado);
        } else {
            lbl.setText(" ");
        }
    }

    /** Enlace azul limpio estilo storyboard ("Abandonar partida") con subrayado al pasar el cursor. */
    static JButton crearBotonEnlace(String texto) {
        JButton boton = new JButton(texto) {
            private boolean hover = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (hover) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(getForeground());
                    FontMetrics fm = g2.getFontMetrics(getFont());
                    int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2 + 2;
                    int x = (getWidth() - fm.stringWidth(getText())) / 2;
                    g2.drawLine(x, y, x + fm.stringWidth(getText()), y);
                    g2.dispose();
                }
            }
        };
        boton.setFont(fuenteEtiqueta(Font.BOLD, 14));
        boton.setForeground(COLOR_ENLACE);
        boton.setBorderPainted(false);
        boton.setContentAreaFilled(false);
        boton.setOpaque(false);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return boton;
    }

    /** Aplica estilo redondeado cálido a un {@link JComboBox} conservando su contrato Swing estándar. */
    static <T> void estilizarComboBox(JComboBox<T> combo) {
        combo.setOpaque(false);
        combo.setFont(fuenteEtiqueta(Font.BOLD, 14));
        combo.setForeground(COLOR_TEXTO);
        combo.setBackground(COLOR_CAMPO);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        combo.setUI(new ComboPersonalizadoUI());
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                lbl.setFont(fuenteEtiqueta(Font.BOLD, 14));
                lbl.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                if (index < 0) {
                    lbl.setOpaque(false);
                    lbl.setForeground(COLOR_TEXTO);
                } else {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? COLOR_SELECCION_SUAVE : COLOR_CAMPO);
                    lbl.setForeground(COLOR_TEXTO);
                }
                return lbl;
            }
        });
    }

    /**
     * Aplica estética circular `(-)` [ valor ] `(+)` a un {@link JSpinner} real
     * fiel al storyboard, eliminando el aspecto metálico por defecto de Swing.
     */
    static void estilizarSpinnerStepper(JSpinner spinner, int anchoTotal) {
        spinner.setOpaque(false);
        spinner.setBorder(BorderFactory.createEmptyBorder());
        spinner.setPreferredSize(new Dimension(anchoTotal, 34));
        spinner.setMinimumSize(new Dimension(anchoTotal, 34));
        spinner.setMaximumSize(new Dimension(anchoTotal, 34));
        spinner.setUI(new SpinnerStepperUI());

        JComponent editor = spinner.getEditor();
        if (spinner.getModel() instanceof javax.swing.SpinnerNumberModel) {
            JSpinner.NumberEditor numEditor = new JSpinner.NumberEditor(spinner, "#");
            spinner.setEditor(numEditor);
            editor = numEditor;
        }
        editor.setOpaque(false);
        if (editor instanceof JSpinner.DefaultEditor defEditor) {
            defEditor.setOpaque(false);
            JFormattedTextField campo = defEditor.getTextField();
            campo.setOpaque(false);
            campo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            campo.setHorizontalAlignment(SwingConstants.CENTER);
            campo.setFont(fuenteEtiqueta(Font.BOLD, 14));
            campo.setForeground(COLOR_TEXTO);
            campo.setBackground(COLOR_CAMPO);
        }
    }

    /**
     * Solicita la descarga asíncrona de una imagen desde su enlace en red y cachea
     * el resultado en memoria para evitar descargas repetidas.
     */
    static void solicitarImagenRed(String urlImagen, Runnable alCompletar) {
        if (urlImagen == null || urlImagen.isBlank()) {
            return;
        }
        if (CACHE_IMAGENES.containsKey(urlImagen)) {
            if (alCompletar != null) {
                alCompletar.run();
            }
            return;
        }
        if (!urlImagen.startsWith("http://") && !urlImagen.startsWith("https://")) {
            return;
        }
        if (!DESCARGAS_EN_CURSO.add(urlImagen)) {
            return;
        }
        DESCARGADOR.submit(() -> {
            try {
                HttpURLConnection conexion = (HttpURLConnection) URI.create(urlImagen).toURL().openConnection();
                conexion.setRequestProperty("User-Agent", "LoteriaMexicana-Cliente/1.0");
                conexion.setConnectTimeout(4500);
                conexion.setReadTimeout(4500);
                try (InputStream entrada = conexion.getInputStream()) {
                    BufferedImage imagen = ImageIO.read(entrada);
                    if (imagen != null) {
                        CACHE_IMAGENES.put(urlImagen, imagen);
                        if (alCompletar != null) {
                            SwingUtilities.invokeLater(alCompletar);
                        }
                    }
                } finally {
                    conexion.disconnect();
                }
            } catch (IOException | IllegalArgumentException ignored) {
                // Si no hay conectividad o la URL no responde, se conserva el respaldo visual.
            } finally {
                DESCARGAS_EN_CURSO.remove(urlImagen);
            }
        });
    }

    static String nombreLegibleAvatar(String urlOClave) {
        if (urlOClave == null || urlOClave.isBlank()) {
            return "Avatar";
        }
        int idxSeed = urlOClave.indexOf("seed=");
        if (idxSeed >= 0) {
            String resto = urlOClave.substring(idxSeed + 5);
            int idxAmp = resto.indexOf('&');
            String semilla = idxAmp >= 0 ? resto.substring(0, idxAmp) : resto;
            return semilla.replaceAll("([a-z])([A-Z])", "$1 $2");
        }
        return urlOClave;
    }

    static void dibujarAvatar(Graphics2D g2, String urlOClave, int ancho, int alto) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        Shape recorte = new RoundRectangle2D.Double(2, 2, ancho - 4, alto - 4, 14, 14);
        g2.setColor(new Color(0, 0, 0, 26));
        g2.fillRoundRect(4, 5, ancho - 4, alto - 4, 14, 14);

        Shape clipPrevio = g2.getClip();
        g2.clip(recorte);

        BufferedImage imgRed = urlOClave != null ? CACHE_IMAGENES.get(urlOClave) : null;
        if (imgRed != null) {
            g2.setColor(new Color(235, 240, 244));
            g2.fillRect(2, 2, ancho - 4, alto - 4);
            Image escalada = imgRed.getScaledInstance(ancho - 4, alto - 4, Image.SCALE_SMOOTH);
            g2.drawImage(escalada, 2, 2, null);
        } else {
            int hash = urlOClave != null ? Math.abs(urlOClave.hashCode()) : 0;
            Color[] fondos = {
                    new Color(148, 198, 224),
                    new Color(164, 212, 178),
                    new Color(232, 196, 146),
                    new Color(214, 174, 212),
                    new Color(224, 166, 152),
                    new Color(184, 196, 226)
            };
            g2.setColor(fondos[hash % fondos.length]);
            g2.fillRect(2, 2, ancho - 4, alto - 4);

            int cx = ancho / 2;
            int cy = alto / 2;
            g2.setColor(new Color(246, 216, 186));
            g2.fillOval(cx - ancho / 5, cy - alto / 4, ancho * 2 / 5, alto * 2 / 5);
            g2.setColor(new Color(50, 44, 42));
            g2.fillArc(cx - ancho / 4, cy - alto / 4 - 4, ancho / 2, alto / 3, 0, 180);
            g2.setColor(new Color(62, 74, 92));
            g2.fillRoundRect(cx - ancho / 3, cy + alto / 6, ancho * 2 / 3, alto / 2, 18, 18);
            g2.setColor(COLOR_TEXTO);
            g2.fillOval(cx - ancho / 10, cy - alto / 12, 5, 5);
            g2.fillOval(cx + ancho / 14, cy - alto / 12, 5, 5);
        }

        g2.setClip(clipPrevio);
        g2.setColor(new Color(45, 36, 26, 140));
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(recorte);
    }

    /** Campo de texto redondeado limpio sobre fondo cálido sin bordes 3D por defecto. */
    static final class CampoTextoEstilizado extends JTextField {

        CampoTextoEstilizado(int columnas) {
            super(columnas);
            setOpaque(false);
            setFont(fuenteEtiqueta(Font.BOLD, 14));
            setForeground(COLOR_TEXTO);
            setCaretColor(COLOR_TEXTO);
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_CAMPO);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
            g2.setColor(isFocusOwner() ? COLOR_TEXTO : new Color(110, 82, 46, 130));
            g2.setStroke(new BasicStroke(isFocusOwner() ? 1.8f : 1.2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Botón oscuro redondeado acorde al diseño de las pantallas del storyboard. */
    static final class BotonRedondeado extends JButton {

        BotonRedondeado(String texto) {
            super(texto);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setForeground(Color.WHITE);
            setBackground(COLOR_BOTON);
            setFont(fuenteEtiqueta(Font.BOLD, 15));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color base = getBackground() != null ? getBackground() : COLOR_BOTON;
            Color fondo = base;
            if (!isEnabled()) {
                fondo = new Color(92, 82, 74);
            } else if (getModel().isPressed()) {
                fondo = base.darker();
            } else if (getModel().isRollover()) {
                fondo = new Color(
                        Math.min(255, base.getRed() + 24),
                        Math.min(255, base.getGreen() + 24),
                        Math.min(255, base.getBlue() + 24)
                );
            }

            g2.setColor(new Color(0, 0, 0, 35));
            g2.fillRoundRect(1, 2, getWidth() - 2, getHeight() - 2, 14, 14);
            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight() - 2, 14, 14);

            String texto = getText();
            if (texto != null) {
                FontMetrics metricas = g2.getFontMetrics(getFont());
                int x = (getWidth() - metricas.stringWidth(texto)) / 2;
                int y = (getHeight() - 2 - metricas.getHeight()) / 2 + metricas.getAscent();
                g2.setColor(isEnabled() ? getForeground() : new Color(215, 210, 205));
                g2.drawString(texto, x, y);
            }
            g2.dispose();
        }
    }

    /** UI personalizada para JComboBox sin botones metálicos ni bordes por defecto de Swing. */
    private static final class ComboPersonalizadoUI extends BasicComboBoxUI {

        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            c.setOpaque(false);
        }

        @Override
        protected JButton createArrowButton() {
            JButton boton = new JButton() {
                @Override
                public void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    int cx = w / 2;
                    int cy = h / 2 + 1;
                    Path2D flecha = new Path2D.Double();
                    flecha.moveTo(cx - 5, cy - 3);
                    flecha.lineTo(cx, cy + 3);
                    flecha.lineTo(cx + 5, cy - 3);
                    g2.setColor(COLOR_TEXTO);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(flecha);
                    g2.dispose();
                }
            };
            boton.setOpaque(false);
            boton.setContentAreaFilled(false);
            boton.setBorderPainted(false);
            boton.setFocusPainted(false);
            boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return boton;
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override
                protected void configurePopup() {
                    super.configurePopup();
                    setBorder(BorderFactory.createLineBorder(COLOR_BORDE_CAMPO, 1));
                }
            };
            popup.getAccessibleContext().setAccessibleParent(comboBox);
            return popup;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_CAMPO);
            g2.fillRoundRect(1, 1, c.getWidth() - 2, c.getHeight() - 2, 12, 12);
            g2.setColor(c.hasFocus() ? COLOR_TEXTO : COLOR_BORDE_CAMPO);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRoundRect(1, 1, c.getWidth() - 3, c.getHeight() - 3, 12, 12);
            g2.dispose();
            super.paint(g, c);
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
            // El fondo redondeado ya se dibuja en paint().
        }
    }

    /** UI personalizada para JSpinner con círculos oscuros (-) a la izquierda y (+) a la derecha. */
    private static final class SpinnerStepperUI extends BasicSpinnerUI {

        @Override
        protected Component createPreviousButton() {
            JButton btn = crearBotonCircular("-");
            btn.setName("Spinner.previousButton");
            installPreviousButtonListeners(btn);
            return btn;
        }

        @Override
        protected Component createNextButton() {
            JButton btn = crearBotonCircular("+");
            btn.setName("Spinner.nextButton");
            installNextButtonListeners(btn);
            return btn;
        }

        private static JButton crearBotonCircular(String simbolo) {
            JButton btn = new JButton(simbolo) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int diametro = Math.min(getWidth(), getHeight()) - 4;
                    int x = (getWidth() - diametro) / 2;
                    int y = (getHeight() - diametro) / 2;
                    Color fondo = getModel().isPressed()
                            ? COLOR_BOTON.darker()
                            : (getModel().isRollover() ? new Color(74, 62, 52) : COLOR_BOTON);
                    g2.setColor(fondo);
                    g2.fillOval(x, y, diametro, diametro);

                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 4, cy, cx + 4, cy);
                    if ("+".equals(getText())) {
                        g2.drawLine(cx, cy - 4, cx, cy + 4);
                    }
                    g2.dispose();
                }
            };
            btn.setOpaque(false);
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(false);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return btn;
        }

        @Override
        protected LayoutManager createLayout() {
            return new LayoutManager() {
                private Component previo;
                private Component siguiente;
                private Component editor;

                @Override
                public void addLayoutComponent(String name, Component comp) {
                    if ("Previous".equals(name)) {
                        previo = comp;
                    } else if ("Next".equals(name)) {
                        siguiente = comp;
                    } else if ("Editor".equals(name)) {
                        editor = comp;
                    }
                }

                @Override
                public void removeLayoutComponent(Component comp) {
                    if (comp == previo) {
                        previo = null;
                    } else if (comp == siguiente) {
                        siguiente = null;
                    } else if (comp == editor) {
                        editor = null;
                    }
                }

                @Override
                public Dimension preferredLayoutSize(Container parent) {
                    return new Dimension(136, 34);
                }

                @Override
                public Dimension minimumLayoutSize(Container parent) {
                    return new Dimension(112, 30);
                }

                @Override
                public void layoutContainer(Container parent) {
                    Insets in = parent.getInsets();
                    int w = parent.getWidth() - in.left - in.right;
                    int h = parent.getHeight() - in.top - in.bottom;
                    int btnSize = Math.min(28, h);
                    int yBtn = in.top + (h - btnSize) / 2;

                    if (previo != null) {
                        previo.setBounds(in.left, yBtn, btnSize, btnSize);
                    }
                    if (siguiente != null) {
                        siguiente.setBounds(in.left + w - btnSize, yBtn, btnSize, btnSize);
                    }
                    if (editor != null) {
                        int xEd = in.left + btnSize + 4;
                        int wEd = Math.max(36, w - (btnSize * 2) - 8);
                        editor.setBounds(xEd, in.top + 2, wEd, h - 4);
                    }
                }
            };
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            if (spinner.getEditor() != null) {
                java.awt.Rectangle r = spinner.getEditor().getBounds();
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_CAMPO);
                g2.fillRoundRect(r.x - 1, r.y, r.width + 2, r.height, 14, 14);
                g2.setColor(new Color(120, 88, 48, 120));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(r.x - 1, r.y, r.width + 1, r.height - 1, 14, 14);
                g2.dispose();
            }
            super.paint(g, c);
        }
    }

    /**
     * Renderiza la palabra "mexicana" con tipografía retro-pixel multicolor
     * tal como aparece bajo "LOTERIA" en el storyboard.
     */
    private static final class PixelPalabraMexicana extends JComponent {

        private static final Map<Character, String[]> GLIFOS = Map.of(
                'm', new String[]{
                        "      ",
                        "      ",
                        "## ## ",
                        "# # # ",
                        "# # # ",
                        "# # # ",
                        "# # # "
                },
                'e', new String[]{
                        "      ",
                        "      ",
                        " #### ",
                        "#    #",
                        "######",
                        "#     ",
                        " #### "
                },
                'x', new String[]{
                        "      ",
                        "      ",
                        "#    #",
                        " #  # ",
                        "  ##  ",
                        " #  # ",
                        "#    #"
                },
                'i', new String[]{
                        " ## ",
                        " ## ",
                        "    ",
                        " ## ",
                        " ## ",
                        " ## ",
                        " ## "
                },
                'c', new String[]{
                        "      ",
                        "      ",
                        " #### ",
                        "#     ",
                        "#     ",
                        "#     ",
                        " #### "
                },
                'a', new String[]{
                        "      ",
                        "      ",
                        " #### ",
                        "     #",
                        " #####",
                        "#    #",
                        " #####"
                },
                'n', new String[]{
                        "      ",
                        "      ",
                        "##### ",
                        "#    #",
                        "#    #",
                        "#    #",
                        "#    #"
                }
        );

        private static final Color[] PALETA = {
                new Color(45, 134, 62),
                new Color(224, 152, 24),
                new Color(45, 134, 62),
                new Color(230, 96, 26),
                new Color(32, 114, 178),
                new Color(116, 152, 34),
                new Color(45, 134, 62),
                new Color(188, 36, 36)
        };

        private final int pixel;
        private final int espacioLetra;

        PixelPalabraMexicana(int tamanoReferencia) {
            this.pixel = Math.max(2, Math.round(tamanoReferencia / 8.0f));
            this.espacioLetra = Math.max(3, pixel);
            int ancho = calcularAnchoTotal();
            int alto = pixel * 7 + 4;
            Dimension dim = new Dimension(ancho, alto);
            setPreferredSize(dim);
            setMinimumSize(dim);
            setMaximumSize(dim);
            setOpaque(false);
        }

        private int calcularAnchoTotal() {
            String palabra = "mexicana";
            int total = 0;
            for (int i = 0; i < palabra.length(); i++) {
                String[] filas = GLIFOS.get(palabra.charAt(i));
                total += filas[0].length() * pixel;
                if (i < palabra.length() - 1) {
                    total += espacioLetra;
                }
            }
            return total + 4;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            String palabra = "mexicana";
            int x = 2;
            int y = 2;

            for (int i = 0; i < palabra.length(); i++) {
                String[] filas = GLIFOS.get(palabra.charAt(i));
                Color color = PALETA[i % PALETA.length];
                g2.setColor(color);
                for (int r = 0; r < filas.length; r++) {
                    String fila = filas[r];
                    for (int c = 0; c < fila.length(); c++) {
                        if (fila.charAt(c) == '#') {
                            g2.fillRect(x + c * pixel, y + r * pixel, pixel, pixel);
                        }
                    }
                }
                x += filas[0].length() * pixel + espacioLetra;
            }
            g2.dispose();
        }
    }

    /**
     * Panel raíz con el marco ilustrado de cartas de Lotería alrededor del contenido
     * siguiendo la composición exacta del storyboard.
     */
    static final class FondoLoteriaPanel extends JPanel {

        private enum MotivoCarta {
            SIRENA, BARRIL, ESCALERA, PAJARO, PERA, ROSA,
            ESTRELLA, DIABLITO, TAMBOR, GALLO, SOL, ARANA, CORAZON, CANTARITO
        }

        FondoLoteriaPanel() {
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

            // Marco superior
            dibujarCarta(g2, -26, -34, 102, 146, -16, 6, "LA SIRENA", MotivoCarta.SIRENA);
            dibujarCarta(g2, 92, -66, 94, 134, 11, 48, "EL BARRIL", MotivoCarta.BARRIL);
            dibujarCarta(g2, w / 2 - 140, -78, 90, 128, -8, 7, "LA ESCALERA", MotivoCarta.TAMBOR);
            dibujarCarta(g2, w / 2 + 40, -76, 90, 128, 9, 27, "EL CORAZON", MotivoCarta.CORAZON);
            dibujarCarta(g2, w - 208, -64, 96, 136, -13, 30, "EL PAJARO", MotivoCarta.PAJARO);
            dibujarCarta(g2, w - 82, -32, 106, 152, 17, 19, "EL NOPAL", MotivoCarta.ESCALERA);

            // Marco lateral izquierdo y derecho
            dibujarCarta(g2, -36, 126, 96, 138, 14, 41, "LA ROSA", MotivoCarta.ROSA);
            dibujarCarta(g2, -44, h / 2 - 42, 96, 138, -14, 35, "LA ESTRELLA", MotivoCarta.ESTRELLA);
            dibujarCarta(g2, w - 50, 118, 96, 138, -15, 15, "LA PERA", MotivoCarta.PERA);
            dibujarCarta(g2, w - 48, h / 2 - 22, 96, 138, 13, 44, "EL CANTARITO", MotivoCarta.CANTARITO);

            // Marco inferior
            dibujarCarta(g2, -22, h - 102, 100, 142, 20, 2, "EL DIABLITO", MotivoCarta.DIABLITO);
            dibujarCarta(g2, 94, h - 54, 98, 138, -12, 29, "EL TAMBOR", MotivoCarta.TAMBOR);
            dibujarCarta(g2, w / 2 - 125, h - 46, 96, 134, 4, 40, "EL GALLO", MotivoCarta.GALLO);
            dibujarCarta(g2, w / 2 + 24, h - 46, 96, 134, -6, 32, "EL SOL", MotivoCarta.SOL);
            dibujarCarta(g2, w - 190, h - 56, 98, 138, 13, 33, "LA ARANA", MotivoCarta.ARANA);
            dibujarCarta(g2, w - 78, h - 98, 104, 146, -18, 3, "LA DAMA", MotivoCarta.ROSA);

            g2.dispose();
        }

        private void dibujarCarta(Graphics2D g2, int x, int y, int ancho, int alto,
                double angulo, int numero, String titulo, MotivoCarta motivo) {
            AffineTransform previo = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(Math.toRadians(angulo), ancho / 2.0, alto / 2.0);

            // Sombra suave de carta física
            g2.setColor(new Color(0, 0, 0, 32));
            g2.fillRoundRect(3, 4, ancho, alto, 8, 8);

            // Papel crema
            g2.setColor(COLOR_CARTA);
            g2.fillRoundRect(0, 0, ancho, alto, 8, 8);

            int pad = 6;
            int iw = ancho - pad * 2;
            int ih = alto - pad * 2 - 14;

            // Fondo de la ilustración según la carta
            Color fondoArte = switch (motivo) {
                case SIRENA, PAJARO, ESTRELLA, SOL -> new Color(116, 188, 212);
                case PERA, ESCALERA, CANTARITO -> new Color(242, 230, 178);
                case BARRIL, GALLO -> new Color(246, 206, 96);
                case ARANA -> new Color(188, 224, 232);
                case DIABLITO, CORAZON, ROSA, TAMBOR -> new Color(244, 226, 206);
            };
            g2.setColor(fondoArte);
            g2.fillRect(pad, pad, iw, ih);

            dibujarMotivoCarta(g2, motivo, pad, pad, iw, ih);

            // Borde interno de lámina
            g2.setColor(new Color(88, 76, 56));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRect(pad, pad, iw, ih);
            g2.setColor(new Color(140, 124, 96, 140));
            g2.drawRoundRect(0, 0, ancho - 1, alto - 1, 8, 8);

            // Número superior izquierdo
            g2.setColor(new Color(40, 34, 26));
            g2.setFont(fuenteEtiqueta(Font.BOLD, 10));
            g2.drawString(String.valueOf(numero), pad + 4, pad + 12);

            // Nombre inferior en mayúsculas
            g2.setFont(fuenteEtiqueta(Font.BOLD, 8));
            String nombre = titulo.toUpperCase(Locale.ROOT);
            FontMetrics fm = g2.getFontMetrics();
            int tx = Math.max(4, (ancho - fm.stringWidth(nombre)) / 2);
            g2.drawString(nombre, tx, alto - 7);

            g2.setTransform(previo);
        }

        private void dibujarMotivoCarta(Graphics2D g2, MotivoCarta motivo, int x, int y, int w, int h) {
            int cx = x + w / 2;
            int cy = y + h / 2;
            switch (motivo) {
                case SIRENA -> {
                    g2.setColor(new Color(62, 152, 168));
                    g2.fillRect(x, y + h * 2 / 3, w, h / 3);
                    g2.setColor(new Color(40, 158, 128));
                    g2.fillOval(cx - 12, cy + 2, 24, 34);
                    g2.setColor(new Color(236, 192, 158));
                    g2.fillOval(cx - 8, cy - 22, 16, 16);
                    g2.setColor(new Color(46, 30, 24));
                    g2.fillArc(cx - 11, cy - 24, 22, 20, 0, 190);
                }
                case BARRIL -> {
                    g2.setColor(new Color(148, 92, 42));
                    g2.fillRoundRect(cx - 22, cy - 24, 44, 52, 18, 18);
                    g2.setColor(new Color(66, 66, 72));
                    g2.fillRect(cx - 22, cy - 12, 44, 5);
                    g2.fillRect(cx - 22, cy + 8, 44, 5);
                }
                case CORAZON -> {
                    g2.setColor(new Color(198, 40, 44));
                    g2.fillOval(cx - 22, cy - 18, 24, 24);
                    g2.fillOval(cx - 2, cy - 18, 24, 24);
                    Path2D punta = new Path2D.Double();
                    punta.moveTo(cx - 21, cy - 2);
                    punta.lineTo(cx, cy + 26);
                    punta.lineTo(cx + 21, cy - 2);
                    punta.closePath();
                    g2.fill(punta);
                }
                case PAJARO -> {
                    g2.setColor(new Color(74, 134, 52));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawLine(x + 8, cy + 18, x + w - 10, cy + 8);
                    g2.setColor(new Color(214, 158, 32));
                    g2.fillOval(cx - 16, cy - 10, 30, 20);
                    g2.setColor(new Color(188, 54, 42));
                    g2.fillOval(cx + 6, cy - 18, 14, 14);
                }
                case PERA -> {
                    g2.setColor(new Color(118, 178, 48));
                    g2.fillOval(cx - 18, cy - 4, 36, 36);
                    g2.fillOval(cx - 12, cy - 22, 24, 26);
                    g2.setColor(new Color(68, 128, 36));
                    g2.fillOval(cx + 2, cy - 30, 14, 8);
                }
                case ROSA -> {
                    g2.setColor(new Color(52, 138, 58));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawLine(cx, cy, cx, cy + 30);
                    g2.setColor(new Color(196, 38, 52));
                    g2.fillOval(cx - 18, cy - 22, 36, 32);
                    g2.setColor(new Color(150, 22, 36));
                    g2.fillOval(cx - 9, cy - 14, 18, 16);
                }
                case ESTRELLA, SOL -> {
                    g2.setColor(new Color(238, 186, 32));
                    g2.fillOval(cx - 20, cy - 20, 40, 40);
                    g2.setStroke(new BasicStroke(2.5f));
                    for (int a = 0; a < 360; a += 45) {
                        double rad = Math.toRadians(a);
                        g2.drawLine(cx + (int) (Math.cos(rad) * 22), cy + (int) (Math.sin(rad) * 22),
                                cx + (int) (Math.cos(rad) * 30), cy + (int) (Math.sin(rad) * 30));
                    }
                }
                case DIABLITO -> {
                    g2.setColor(new Color(202, 42, 36));
                    g2.fillOval(cx - 14, cy - 22, 28, 26);
                    g2.fillRoundRect(cx - 12, cy + 2, 24, 28, 10, 10);
                    Path2D c1 = new Path2D.Double();
                    c1.moveTo(cx - 10, cy - 18);
                    c1.lineTo(cx - 16, cy - 32);
                    c1.lineTo(cx - 4, cy - 21);
                    g2.fill(c1);
                    Path2D c2 = new Path2D.Double();
                    c2.moveTo(cx + 10, cy - 18);
                    c2.lineTo(cx + 16, cy - 32);
                    c2.lineTo(cx + 4, cy - 21);
                    g2.fill(c2);
                }
                case CANTARITO -> {
                    g2.setColor(new Color(176, 76, 44));
                    g2.fillOval(cx - 20, cy - 8, 40, 36);
                    g2.fillRect(cx - 10, cy - 24, 20, 18);
                }
                case TAMBOR -> {
                    g2.setColor(new Color(44, 106, 178));
                    g2.fillRect(cx - 22, cy - 16, 44, 34);
                    g2.setColor(new Color(236, 206, 118));
                    g2.fillOval(cx - 22, cy - 22, 44, 12);
                    g2.setColor(new Color(198, 48, 38));
                    g2.drawLine(cx - 22, cy - 12, cx, cy + 16);
                    g2.drawLine(cx, cy + 16, cx + 22, cy - 12);
                }
                case GALLO -> {
                    g2.setColor(new Color(196, 42, 36));
                    g2.fillOval(cx - 8, cy - 28, 18, 12);
                    g2.setColor(new Color(230, 128, 34));
                    g2.fillOval(cx - 18, cy - 10, 34, 28);
                    g2.setColor(new Color(38, 128, 66));
                    g2.fillArc(cx - 28, cy - 14, 22, 24, 90, 180);
                }
                case ARANA -> {
                    g2.setColor(new Color(120, 140, 152));
                    g2.setStroke(new BasicStroke(1f));
                    for (int a = 0; a < 360; a += 45) {
                        double rad = Math.toRadians(a);
                        g2.drawLine(cx, cy, cx + (int) (Math.cos(rad) * 34), cy + (int) (Math.sin(rad) * 34));
                    }
                    g2.setColor(COLOR_TEXTO);
                    g2.fillOval(cx - 10, cy - 8, 20, 18);
                    g2.fillOval(cx - 6, cy + 6, 12, 10);
                }
                case ESCALERA -> {
                    g2.setColor(new Color(52, 134, 60));
                    g2.fillOval(cx - 12, cy - 24, 24, 38);
                    g2.fillOval(cx - 22, cy - 14, 14, 18);
                    g2.fillOval(cx + 8, cy - 16, 14, 18);
                    g2.setColor(new Color(188, 72, 46));
                    g2.fillRect(cx - 14, cy + 14, 28, 16);
                }
            }
        }
    }
}
