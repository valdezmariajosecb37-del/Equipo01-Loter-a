package com.loteria.mvc_registrar.vista;

import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IObserverRegistrarJugador;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Pantalla de configuración de perfil del jugador ("¡ Configura tu look!")
 * alineada al storyboard: logotipo, subtítulo, selector de avatar y registro por nombre.
 */
public class PantallaConfigurarJugador extends JFrame implements IObserverRegistrarJugador {

    private final IModeloRegistrarJugador modelo;
    private final ControlRegistrarJugador control;
    private final SelectorImagen selectorImagen;
    private final JTextField txtNombre;
    private final JButton btnRegistrar;
    private final JLabel lblMensaje;

    public PantallaConfigurarJugador(IModeloRegistrarJugador modelo, ControlRegistrarJugador control) {
        this.modelo = modelo;
        this.control = control;

        EstilosLoteria.configurarVentanaBase(this, "Lotería Mexicana — Configurar perfil", control);

        JPanel raiz = new EstilosLoteria.FondoLoteriaPanel();

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(56, 86, 56, 86));

        JPanel contenido = new JPanel();
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));

        JPanel titulo = EstilosLoteria.crearTituloLoteria(44, 24);
        titulo.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitulo = new JLabel("¡ Configura tu look!", SwingConstants.CENTER);
        subtitulo.setAlignmentX(CENTER_ALIGNMENT);
        subtitulo.setFont(EstilosLoteria.fuenteSubtitulo(19));
        subtitulo.setForeground(EstilosLoteria.COLOR_TEXTO);

        selectorImagen = new SelectorImagen();
        selectorImagen.setAlignmentX(CENTER_ALIGNMENT);

        JPanel filaNombre = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        filaNombre.setOpaque(false);
        JLabel lblNombre = new JLabel("Nombre:");
        lblNombre.setFont(EstilosLoteria.fuenteEtiqueta(Font.BOLD, 15));
        lblNombre.setForeground(EstilosLoteria.COLOR_TEXTO);
        txtNombre = new EstilosLoteria.CampoTextoEstilizado(14);
        txtNombre.setPreferredSize(new Dimension(176, 32));
        txtNombre.addActionListener(e -> clickRegistrar());
        filaNombre.add(lblNombre);
        filaNombre.add(txtNombre);

        btnRegistrar = new EstilosLoteria.BotonRedondeado("Registrar");
        btnRegistrar.setAlignmentX(CENTER_ALIGNMENT);
        btnRegistrar.setPreferredSize(new Dimension(156, 38));
        btnRegistrar.setMaximumSize(new Dimension(156, 38));
        btnRegistrar.addActionListener(e -> clickRegistrar());

        lblMensaje = EstilosLoteria.crearEtiquetaMensaje();

        contenido.add(titulo);
        contenido.add(Box.createVerticalStrut(12));
        contenido.add(subtitulo);
        contenido.add(Box.createVerticalStrut(22));
        contenido.add(selectorImagen);
        contenido.add(Box.createVerticalStrut(20));
        contenido.add(filaNombre);
        contenido.add(Box.createVerticalStrut(18));
        contenido.add(btnRegistrar);
        contenido.add(Box.createVerticalStrut(12));
        contenido.add(lblMensaje);

        centro.add(contenido);
        raiz.add(centro, BorderLayout.CENTER);
        setContentPane(raiz);
        pack();
        setLocationRelativeTo(null);

        this.modelo.suscribir(this);
    }

    public void mostrarPantallaConfigurarPerfil() {
        setVisible(true);
    }

    public void cargarAvatares(List<String> avatares) {
        selectorImagen.cargarAvatares(avatares);
    }

    public void clickRegistrar() {
        control.guardarDatosJugador(txtNombre.getText(), selectorImagen.getImagenSeleccionada());
    }

    @Override
    public void update(IModeloRegistrarJugador modelo) {
        if (modelo.getIdJugadorLocal() == null) {
            List<String> avatares = modelo.getAvatares();
            if (avatares != null && !avatares.isEmpty()) {
                cargarAvatares(avatares);
                txtNombre.setEnabled(true);
                btnRegistrar.setEnabled(true);
                EstilosLoteria.actualizarMensaje(lblMensaje, modelo.getError(), null);
                if (!isVisible()) {
                    mostrarPantallaConfigurarPerfil();
                }
            }
            return;
        }

        if (!modelo.isPartidaDisponible() && modelo.isEsAnfitrion()) {
            if (isVisible()) {
                setVisible(false);
            }
            control.abrirPantallaConfigurarPartida();
            return;
        }

        if (!modelo.isPartidaDisponible() && !modelo.isEsAnfitrion()) {
            txtNombre.setEnabled(false);
            btnRegistrar.setEnabled(false);
            EstilosLoteria.actualizarMensaje(
                    lblMensaje,
                    modelo.getError(),
                    "Perfil registrado. Esperando a que el anfitrión configure la partida..."
            );
            if (!isVisible()) {
                mostrarPantallaConfigurarPerfil();
            }
            return;
        }

        if (isVisible()) {
            setVisible(false);
        }
    }
}
