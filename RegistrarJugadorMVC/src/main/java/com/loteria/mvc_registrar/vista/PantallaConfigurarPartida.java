package com.loteria.mvc_registrar.vista;

import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IObserverRegistrarJugador;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

/**
 * Pantalla exclusiva del anfitrión para configurar dificultad ({@link JComboBox}),
 * cantidad máxima de jugadores ({@link JSpinner}) y puntajes de acciones ({@link JSpinner}),
 * estilizada conforme al storyboard sin apariencia metálica por defecto de Swing.
 */
public class PantallaConfigurarPartida extends JFrame implements IObserverRegistrarJugador {

    private final IModeloRegistrarJugador modelo;
    private final ControlRegistrarJugador control;
    private final JComboBox<NombreDificultad> cmbDificultad;
    private final JSpinner spnCantJugadores;
    private final Map<NombreAccion, JSpinner> camposPuntajeAcciones = new EnumMap<>(NombreAccion.class);
    private final JButton btnGuardarPartida;
    private final JButton btnRestablecer;
    private final JLabel lblMensaje;

    public PantallaConfigurarPartida(IModeloRegistrarJugador modelo, ControlRegistrarJugador control) {
        this.modelo = modelo;
        this.control = control;

        EstilosLoteria.configurarVentanaBase(this, "Lotería Mexicana — Configurar partida", control);

        JPanel raiz = new EstilosLoteria.FondoLoteriaPanel();

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(44, 72, 48, 72));

        JPanel marcoInterior = new JPanel(new BorderLayout(0, 14));
        marcoInterior.setOpaque(false);

        // Encabezado superior con título centrado y enlace azul "Abandonar partida" a la derecha
        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);

        JPanel izqSpacer = new JPanel();
        izqSpacer.setOpaque(false);
        izqSpacer.setPreferredSize(new Dimension(150, 28));

        JButton btnAbandonar = EstilosLoteria.crearBotonEnlace("Abandonar partida");
        btnAbandonar.setPreferredSize(new Dimension(150, 28));
        btnAbandonar.addActionListener(e -> {
            control.abandonarPartida();
            dispose();
        });

        encabezado.add(izqSpacer, BorderLayout.WEST);
        encabezado.add(EstilosLoteria.crearTituloLoteria(42, 22), BorderLayout.CENTER);
        encabezado.add(btnAbandonar, BorderLayout.EAST);
        marcoInterior.add(encabezado, BorderLayout.NORTH);

        cmbDificultad = new JComboBox<>(NombreDificultad.values());
        cmbDificultad.setPreferredSize(new Dimension(152, 36));
        cmbDificultad.setMaximumSize(new Dimension(152, 36));
        EstilosLoteria.estilizarComboBox(cmbDificultad);

        spnCantJugadores = new JSpinner(new SpinnerNumberModel(2, 2, 4, 1));
        EstilosLoteria.estilizarSpinnerStepper(spnCantJugadores, 128);

        JPanel columnas = new JPanel(new GridBagLayout());
        columnas.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.insets = new Insets(6, 20, 6, 20);

        gbc.gridx = 0;
        columnas.add(crearColumnaDificultad(), gbc);
        gbc.gridx = 1;
        columnas.add(crearColumnaAcciones(), gbc);
        gbc.gridx = 2;
        columnas.add(crearColumnaJugadores(), gbc);

        JPanel filaBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 44, 0));
        filaBotones.setOpaque(false);

        btnRestablecer = new EstilosLoteria.BotonRedondeado("Restablecer");
        btnRestablecer.setPreferredSize(new Dimension(180, 40));
        btnRestablecer.addActionListener(e -> restablecerValoresPorDefecto());

        btnGuardarPartida = new EstilosLoteria.BotonRedondeado("Guardar Partida");
        btnGuardarPartida.setPreferredSize(new Dimension(196, 40));
        btnGuardarPartida.addActionListener(e -> clickGuardarPartida());

        filaBotones.add(btnRestablecer);
        filaBotones.add(btnGuardarPartida);

        lblMensaje = EstilosLoteria.crearEtiquetaMensaje();

        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.add(columnas);
        cuerpo.add(Box.createVerticalStrut(20));
        cuerpo.add(filaBotones);
        cuerpo.add(Box.createVerticalStrut(8));
        cuerpo.add(lblMensaje);

        marcoInterior.add(cuerpo, BorderLayout.CENTER);
        centro.add(marcoInterior);
        raiz.add(centro, BorderLayout.CENTER);
        setContentPane(raiz);

        restablecerValoresPorDefecto();
        pack();
        setLocationRelativeTo(null);

        this.modelo.suscribir(this);
    }

    private JPanel crearColumnaDificultad() {
        JPanel col = crearPanelColumna("Dificultad", "Partida");
        cmbDificultad.setAlignmentX(LEFT_ALIGNMENT);
        col.add(cmbDificultad);
        return col;
    }

    private JPanel crearColumnaAcciones() {
        JPanel col = crearPanelColumna("Acciones", null);
        agregarFilaAccion(col, NombreAccion.LLENA, 1000);
        agregarFilaAccion(col, NombreAccion.LINEA, 500);
        agregarFilaAccion(col, NombreAccion.CRUZ, 500);
        agregarFilaAccion(col, NombreAccion.CUATRO_ESQUINAS, 500);
        agregarFilaAccion(col, NombreAccion.CENTRO, 250);
        return col;
    }

    private void agregarFilaAccion(JPanel col, NombreAccion accion, int puntajeInicial) {
        JPanel fila = new JPanel(new GridBagLayout());
        fila.setOpaque(false);
        fila.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(2, 4, 2, 4);

        JLabel lblNombre = new JLabel(accion.getEtiqueta(), SwingConstants.RIGHT);
        lblNombre.setFont(EstilosLoteria.fuenteEtiqueta(Font.BOLD, 14));
        lblNombre.setForeground(EstilosLoteria.COLOR_TEXTO);
        lblNombre.setPreferredSize(new Dimension(92, 28));

        JSpinner spnPuntaje = new JSpinner(new SpinnerNumberModel(puntajeInicial, 50, 10000, 50));
        EstilosLoteria.estilizarSpinnerStepper(spnPuntaje, 134);
        camposPuntajeAcciones.put(accion, spnPuntaje);

        gbc.gridx = 0;
        fila.add(lblNombre, gbc);
        gbc.gridx = 1;
        fila.add(spnPuntaje, gbc);

        col.add(fila);
        col.add(Box.createVerticalStrut(4));
    }

    private JPanel crearColumnaJugadores() {
        JPanel col = crearPanelColumna("Jugadores", null);
        spnCantJugadores.setAlignmentX(LEFT_ALIGNMENT);
        col.add(spnCantJugadores);
        col.add(Box.createVerticalStrut(6));
        JLabel lblRango = new JLabel("Entre 2 y 4 jugadores");
        lblRango.setFont(EstilosLoteria.fuenteEtiqueta(Font.PLAIN, 12));
        lblRango.setForeground(EstilosLoteria.COLOR_TEXTO_SUAVE);
        lblRango.setAlignmentX(LEFT_ALIGNMENT);
        col.add(lblRango);
        return col;
    }

    private JPanel crearPanelColumna(String tituloLinea1, String tituloLinea2) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel l1 = new JLabel(tituloLinea1);
        l1.setFont(EstilosLoteria.fuenteSubtitulo(19));
        l1.setForeground(EstilosLoteria.COLOR_TEXTO);
        l1.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(l1);

        if (tituloLinea2 != null) {
            JLabel l2 = new JLabel(tituloLinea2);
            l2.setFont(EstilosLoteria.fuenteSubtitulo(19));
            l2.setForeground(EstilosLoteria.COLOR_TEXTO);
            l2.setAlignmentX(LEFT_ALIGNMENT);
            panel.add(l2);
        }
        panel.add(Box.createVerticalStrut(12));
        return panel;
    }

    public void restablecerValoresPorDefecto() {
        cmbDificultad.setSelectedItem(NombreDificultad.AVANZADO);
        spnCantJugadores.setValue(2);
        establecerPuntaje(NombreAccion.LLENA, 1000);
        establecerPuntaje(NombreAccion.LINEA, 500);
        establecerPuntaje(NombreAccion.CRUZ, 500);
        establecerPuntaje(NombreAccion.CUATRO_ESQUINAS, 500);
        establecerPuntaje(NombreAccion.CENTRO, 250);
    }

    private void establecerPuntaje(NombreAccion accion, int valor) {
        JSpinner spn = camposPuntajeAcciones.get(accion);
        if (spn != null) {
            spn.setValue(valor);
        }
    }

    public NombreDificultad getDificultadSeleccionada() {
        Object sel = cmbDificultad.getSelectedItem();
        return sel instanceof NombreDificultad d ? d : NombreDificultad.AVANZADO;
    }

    public int getCantJugadoresSeleccionada() {
        return ((Number) spnCantJugadores.getValue()).intValue();
    }

    public Map<NombreAccion, Integer> getAccionesSeleccionadas() {
        Map<NombreAccion, Integer> mapa = new LinkedHashMap<>();
        for (Map.Entry<NombreAccion, JSpinner> entry : camposPuntajeAcciones.entrySet()) {
            mapa.put(entry.getKey(), ((Number) entry.getValue().getValue()).intValue());
        }
        return mapa;
    }

    public JComboBox<NombreDificultad> getCmbDificultad() {
        return cmbDificultad;
    }

    public JSpinner getSpnCantJugadores() {
        return spnCantJugadores;
    }

    public void mostrarPantallaConfigurarPartida() {
        btnGuardarPartida.setEnabled(true);
        btnRestablecer.setEnabled(true);
        setVisible(true);
    }

    public void clickGuardarPartida() {
        control.guardarDatosPartida(
                getDificultadSeleccionada(),
                getCantJugadoresSeleccionada(),
                getAccionesSeleccionadas()
        );
    }

    @Override
    public void update(IModeloRegistrarJugador modelo) {
        EstilosLoteria.actualizarMensaje(lblMensaje, modelo.getError(), null);
        if (modelo.isListoParaSolicitarUnirse() && isVisible()) {
            setVisible(false);
        }
    }
}
