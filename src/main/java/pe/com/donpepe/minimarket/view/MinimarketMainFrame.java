package pe.com.donpepe.minimarket.view;

import pe.com.donpepe.minimarket.controller.SistemaMinimarketController;
import pe.com.donpepe.minimarket.model.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public class MinimarketMainFrame extends JFrame {
    private static final Color HEADER_BG = new Color(44, 62, 80);
    private static final Color ACCENT_BLUE = new Color(41, 128, 185);
    private static final Color ACCENT_GREEN = new Color(39, 174, 96);
    private static final Color ACCENT_RED = new Color(192, 57, 43);
    private static final Color PANEL_BG = new Color(244, 246, 248);

    private final SistemaMinimarketController controller;
    private final JTabbedPane tabs;

    private JLabel lblUsuarioTop;
    private JLabel lblTurnoTop;
    private JLabel lblSaludJvm;

    // POS state
    private final List<DetalleVenta> carrito = new ArrayList<>();
    private DefaultTableModel modelPos;
    private JTable tablaPos;
    private JComboBox<String> cboProductosPos;
    private JTextField txtCodigoPos, txtCantPos;
    private JLabel lblSubPos, lblIgvPos, lblDescPos, lblTotalPos;
    private JTextField txtEfectivo, txtYape, txtTarjeta, txtFiado;
    private JComboBox<String> cboClienteFiadoPos;

    // Inventory state
    private DefaultTableModel modelInv;
    private JComboBox<String> cboFiltroInv;

    // Credits state
    private DefaultTableModel modelFiados;
    private JComboBox<String> cboClienteAbono;

    // Cash closing state
    private JLabel lblFondoArq, lblEfVentasArq, lblEfAbonosArq, lblYapeArq, lblTarjArq, lblFiadoArq, lblEsperadoArq;
    private JTextField txtContadoArq, txtObsArq;
    private JTextArea txtInformeZ;

    public MinimarketMainFrame(SistemaMinimarketController controller) {
        this.controller = controller;
        setTitle("Minimarket Don Pepe E.I.R.L. - Sistema Comercial");
        setSize(1180, 740);
        setMinimumSize(new Dimension(1020, 660));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(PANEL_BG);

        // Iniciar sesion por defecto para prueba fluida, permitiendo cerrar sesion y probar login/bloqueo en pestana 1
        controller.iniciarSesion("admin", "Admin2026!");
        if (controller.getArqueoCajaService().obtenerTurnoActivo().isEmpty()) {
            controller.abrirTurno("admin", 150.00);
        }

        add(crearBarraSuperior(), BorderLayout.NORTH);

        tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabs.addTab("Acceso y Turno (F1)", crearTabAccesoTurno());
        tabs.addTab("Punto de Venta (F2)", crearTabPuntoVenta());
        tabs.addTab("Inventario y Lotes (F3)", crearTabInventario());
        tabs.addTab("Creditos Vecinales (F4)", crearTabCreditos());
        tabs.addTab("Arqueo y Cierre (F5)", crearTabArqueo());
        tabs.setSelectedIndex(1); // Abrir directo en el Punto de Venta para impacto inmediato

        add(tabs, BorderLayout.CENTER);
        add(crearBarraInferior(), BorderLayout.SOUTH);

        registrarAtajosTeclado();
        actualizarCombosProductos();
        actualizarCombosClientes();
        refrescarTodo();
    }

    private void registrarAtajosTeclado() {
        JRootPane root = getRootPane();
        String[] keys = {"F1", "F2", "F3", "F4", "F5"};
        for (int i = 0; i < keys.length; i++) {
            final int idx = i;
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keys[i]), "tab_" + i);
            root.getActionMap().put("tab_" + i, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { tabs.setSelectedIndex(idx); }
            });
        }
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F12, 0), "cobrar_f12");
        root.getActionMap().put("cobrar_f12", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (tabs.getSelectedIndex() == 1) procesarCobroPos();
            }
        });
    }

    private JPanel crearBarraSuperior() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(HEADER_BG);
        p.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblTitulo = new JLabel("Minimarket Don Pepe E.I.R.L.");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 17));

        JLabel lblRuc = new JLabel("RUC 20608912345  |  La Molina, Lima");
        lblRuc.setForeground(new Color(189, 195, 199));
        lblRuc.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel izq = new JPanel(new GridLayout(2, 1));
        izq.setOpaque(false);
        izq.add(lblTitulo);
        izq.add(lblRuc);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 4));
        der.setOpaque(false);
        lblUsuarioTop = new JLabel();
        lblUsuarioTop.setForeground(Color.WHITE);
        lblUsuarioTop.setFont(new Font("SansSerif", Font.PLAIN, 12));

        lblTurnoTop = new JLabel();
        lblTurnoTop.setForeground(new Color(169, 223, 191));
        lblTurnoTop.setFont(new Font("SansSerif", Font.BOLD, 12));

        JButton btnSalir = new JButton("Cambiar Usuario");
        btnSalir.addActionListener(e -> {
            controller.cerrarSesion();
            actualizarEncabezado();
            tabs.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "Sesion cerrada. Inicie sesion en la pestana Acceso y Turno.");
        });

        der.add(lblUsuarioTop);
        der.add(lblTurnoTop);
        der.add(btnSalir);

        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.EAST);
        return p;
    }

    private JPanel crearBarraInferior() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(234, 237, 240));
        bar.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, new Color(206, 212, 218)), new EmptyBorder(5, 14, 5, 14)));

        JLabel lblFecha = new JLabel("Fecha: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "   |   Atajos: F1-F5 Navegar, F12 Cobrar");
        lblFecha.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        lblSaludJvm = new JLabel();
        lblSaludJvm.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSaludJvm.setForeground(new Color(52, 73, 94));

        JButton btnVerLog = new JButton("Ver Log de Auditoria");
        btnVerLog.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btnVerLog.addActionListener(e -> mostrarVisorLog());

        right.add(lblSaludJvm);
        right.add(btnVerLog);

        bar.add(lblFecha, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // -------------------- TAB 1: ACCESO Y TURNO --------------------
    private JPanel crearTabAccesoTurno() {
        JPanel root = new JPanel(new GridLayout(1, 2, 20, 0));
        root.setBackground(PANEL_BG);
        root.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel pLogin = crearPanelCaja("Inicio de Sesion");
        pLogin.setLayout(new GridBagLayout());
        GridBagConstraints g = gbc();

        JTextField txtUser = new JTextField("admin", 20);
        JPasswordField txtPass = new JPasswordField("Admin2026!", 20);
        JButton btnIngresar = botonPrimario("Iniciar Sesion", ACCENT_BLUE);
        btnIngresar.addActionListener(e -> {
            try {
                Usuario u = controller.iniciarSesion(txtUser.getText().trim(), new String(txtPass.getPassword()));
                actualizarEncabezado();
                JOptionPane.showMessageDialog(this, "Bienvenido, " + u.getNombreCompleto() + " (" + u.getRol().getEtiqueta() + ").");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Acceso Denegado", JOptionPane.WARNING_MESSAGE);
            }
        });

        JTextArea notaCuentas = new JTextArea(
                "Cuentas de prueba disponibles:\n" +
                "  • admin / Admin2026! (Administrador)\n" +
                "  • cajero_ana / Caja2026! (Cajero)\n" +
                "  • almacen_luis / Almacen2026! (Almacenero)\n\n" +
                "Nota: Tras 3 intentos fallidos consecutivos, la cuenta se bloquea por seguridad."
        );
        notaCuentas.setEditable(false);
        notaCuentas.setOpaque(false);
        notaCuentas.setFont(new Font("SansSerif", Font.PLAIN, 12));
        notaCuentas.setForeground(new Color(90, 100, 110));

        g.gridy = 0; pLogin.add(new JLabel("Usuario:"), g);
        g.gridy = 1; pLogin.add(txtUser, g);
        g.gridy = 2; pLogin.add(new JLabel("Contrasena:"), g);
        g.gridy = 3; pLogin.add(txtPass, g);
        g.gridy = 4; g.insets = new Insets(14, 6, 10, 6); pLogin.add(btnIngresar, g);
        g.gridy = 5; g.insets = new Insets(10, 6, 4, 6); pLogin.add(notaCuentas, g);

        JPanel pTurno = crearPanelCaja("Apertura de Turno de Caja");
        pTurno.setLayout(new GridBagLayout());
        GridBagConstraints g2 = gbc();

        JTextField txtFondo = new JTextField("150.00", 16);
        JButton btnAbrir = botonPrimario("Abrir Turno de Caja", ACCENT_GREEN);
        btnAbrir.addActionListener(e -> {
            try {
                Usuario u = controller.getSecurityService().getUsuarioAutenticado();
                if (u == null) {
                    JOptionPane.showMessageDialog(this, "Primero debe iniciar sesion.");
                    return;
                }
                double fondo = Double.parseDouble(txtFondo.getText().trim());
                TurnoCaja t = controller.abrirTurno(u.getUsername(), fondo);
                refrescarTodo();
                JOptionPane.showMessageDialog(this, "Turno #" + t.getId() + " abierto con fondo inicial S/. " + String.format("%.2f", fondo));
                tabs.setSelectedIndex(1);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Turno de Caja", JOptionPane.WARNING_MESSAGE);
            }
        });

        JLabel lblInfoTurno = new JLabel("<html><body style='width:320px;color:#5A646E'>Para registrar ventas o recibir abonos es obligatorio contar con un turno abierto. Al finalizar la jornada, realice el arqueo en la pestana Arqueo y Cierre (F5).</body></html>");

        g2.gridy = 0; pTurno.add(new JLabel("Fondo inicial en efectivo (S/.):"), g2);
        g2.gridy = 1; pTurno.add(txtFondo, g2);
        g2.gridy = 2; g2.insets = new Insets(14, 6, 10, 6); pTurno.add(btnAbrir, g2);
        g2.gridy = 3; g2.insets = new Insets(10, 6, 4, 6); pTurno.add(lblInfoTurno, g2);

        root.add(pLogin);
        root.add(pTurno);
        return root;
    }

    // -------------------- TAB 2: PUNTO DE VENTA --------------------
    private JPanel crearTabPuntoVenta() {
        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(PANEL_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel barraScan = crearPanelCaja("Agregar Producto al Carrito");
        barraScan.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));

        cboProductosPos = new JComboBox<>();
        cboProductosPos.setPreferredSize(new Dimension(320, 28));
        cboProductosPos.addActionListener(e -> {
            String sel = (String) cboProductosPos.getSelectedItem();
            if (sel != null && sel.contains(" - ")) txtCodigoPos.setText(sel.split(" - ")[0].trim());
        });

        txtCodigoPos = new JTextField(14);
        txtCantPos = new JTextField("1", 4);

        JButton btnAgregar = botonPrimario("Agregar", ACCENT_BLUE);
        btnAgregar.addActionListener(e -> agregarItemPos());
        txtCodigoPos.addActionListener(e -> agregarItemPos());

        JButton btnQuitar = new JButton("Quitar fila");
        btnQuitar.addActionListener(e -> {
            int row = tablaPos.getSelectedRow();
            if (row >= 0 && row < carrito.size()) {
                carrito.remove(row);
                refrescarCarritoPos();
            }
        });

        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.addActionListener(e -> { carrito.clear(); refrescarCarritoPos(); });

        barraScan.add(new JLabel("Producto:")); barraScan.add(cboProductosPos);
        barraScan.add(new JLabel("Codigo EAN-13:")); barraScan.add(txtCodigoPos);
        barraScan.add(new JLabel("Cant:")); barraScan.add(txtCantPos);
        barraScan.add(btnAgregar); barraScan.add(btnQuitar); barraScan.add(btnLimpiar);
        root.add(barraScan, BorderLayout.NORTH);

        modelPos = new DefaultTableModel(new String[]{"Codigo", "Producto", "Lote (PEPS)", "Cant.", "P. Unit (S/.)", "Desc. (S/.)", "Subtotal (S/.)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaPos = crearTablaLimpia(modelPos);
        JScrollPane spPos = new JScrollPane(tablaPos);
        spPos.setBorder(BorderFactory.createTitledBorder("Detalle de Venta"));
        root.add(spPos, BorderLayout.CENTER);

        JPanel panelCobro = crearPanelCaja("Resumen y Cobro");
        panelCobro.setPreferredSize(new Dimension(330, 500));
        panelCobro.setLayout(new BoxLayout(panelCobro, BoxLayout.Y_AXIS));

        lblSubPos = new JLabel("S/. 0.00");
        lblIgvPos = new JLabel("S/. 0.00");
        lblDescPos = new JLabel("S/. 0.00");
        lblTotalPos = new JLabel("S/. 0.00");
        lblTotalPos.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotalPos.setForeground(ACCENT_GREEN);

        panelCobro.add(filaValor("Subtotal gravado:", lblSubPos));
        panelCobro.add(filaValor("IGV (18%):", lblIgvPos));
        panelCobro.add(filaValor("Descuento PEPS:", lblDescPos));
        panelCobro.add(Box.createVerticalStrut(4));
        panelCobro.add(filaValor("TOTAL A COBRAR:", lblTotalPos));
        panelCobro.add(Box.createVerticalStrut(10));
        panelCobro.add(new JSeparator());
        panelCobro.add(Box.createVerticalStrut(8));

        txtEfectivo = new JTextField("0.00");
        txtYape = new JTextField("0.00");
        txtTarjeta = new JTextField("0.00");
        txtFiado = new JTextField("0.00");
        cboClienteFiadoPos = new JComboBox<>();

        panelCobro.add(campoForm("Efectivo recibido (S/.):", txtEfectivo));
        panelCobro.add(campoForm("Yape / Plin (S/.):", txtYape));
        panelCobro.add(campoForm("Tarjeta POS (S/.):", txtTarjeta));
        panelCobro.add(campoForm("Monto al fiado (S/.):", txtFiado));

        JPanel pCli = new JPanel(new BorderLayout(4, 2));
        pCli.setOpaque(false);
        pCli.add(new JLabel("Cliente para fiado:"), BorderLayout.NORTH);
        pCli.add(cboClienteFiadoPos, BorderLayout.CENTER);
        panelCobro.add(pCli);
        panelCobro.add(Box.createVerticalStrut(12));

        JButton btnCobrar = botonPrimario("Cobrar y Emitir Boleta (F12)", ACCENT_GREEN);
        btnCobrar.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnCobrar.addActionListener(e -> procesarCobroPos());
        panelCobro.add(btnCobrar);

        root.add(panelCobro, BorderLayout.EAST);
        return root;
    }

    private void agregarItemPos() {
        try {
            String ean = txtCodigoPos.getText().trim();
            int cant = Integer.parseInt(txtCantPos.getText().trim());
            DetalleVenta d = controller.escanearProductoPos(ean, cant);
            carrito.add(d);
            refrescarCarritoPos();
            txtCantPos.setText("1");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void refrescarCarritoPos() {
        modelPos.setRowCount(0);
        double total = 0, desc = 0;
        for (DetalleVenta d : carrito) {
            modelPos.addRow(new Object[]{
                d.getCodigoBarras(), d.getNombreProducto(), d.getNumeroLotePeps(),
                d.getCantidad(), String.format("%.2f", d.getPrecioUnitario()),
                String.format("%.2f", d.getDescuentoUnitario() * d.getCantidad()),
                String.format("%.2f", d.getSubtotalLinea())
            });
            total += d.getSubtotalLinea();
            desc += d.getDescuentoUnitario() * d.getCantidad();
        }
        double sub = total / 1.18;
        lblSubPos.setText(String.format("S/. %.2f", sub));
        lblIgvPos.setText(String.format("S/. %.2f", total - sub));
        lblDescPos.setText(String.format("S/. %.2f", desc));
        lblTotalPos.setText(String.format("S/. %.2f", total));
        txtEfectivo.setText(String.format(Locale.US, "%.2f", total));
        txtYape.setText("0.00"); txtTarjeta.setText("0.00"); txtFiado.setText("0.00");
        actualizarBarraSalud();
    }

    private void procesarCobroPos() {
        try {
            double ef = Double.parseDouble(txtEfectivo.getText().trim());
            double yp = Double.parseDouble(txtYape.getText().trim());
            double tj = Double.parseDouble(txtTarjeta.getText().trim());
            double fi = Double.parseDouble(txtFiado.getText().trim());
            String dni = "";
            if (fi > 0 && cboClienteFiadoPos.getSelectedItem() != null) {
                dni = cboClienteFiadoPos.getSelectedItem().toString().split(" - ")[0].trim();
            }
            Venta v = controller.registrarVenta(new ArrayList<>(carrito), ef, yp, tj, fi, dni);
            carrito.clear();
            refrescarTodo();

            JTextArea ticket = new JTextArea(controller.generarTicketTexto(v), 20, 42);
            ticket.setFont(new Font("Monospaced", Font.PLAIN, 12));
            ticket.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(ticket),
                    "Venta registrada - " + v.getNumeroComprobante(), JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error al cobrar", JOptionPane.ERROR_MESSAGE);
        }
    }

    // -------------------- TAB 3: INVENTARIO Y LOTES --------------------
    private JPanel crearTabInventario() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(PANEL_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.setOpaque(false);
        cboFiltroInv = new JComboBox<>(new String[]{"Todos los lotes", "Criticos (< 15 dias)", "Por vencer (<= 30 dias)"});
        cboFiltroInv.addActionListener(e -> refrescarTablaInventario());
        filtros.add(new JLabel("Filtrar por caducidad:"));
        filtros.add(cboFiltroInv);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        JButton btnNuevoProd = new JButton("+ Nuevo Producto");
        btnNuevoProd.addActionListener(e -> dialogoNuevoProducto());
        JButton btnNuevoLote = botonPrimario("+ Ingresar Lote", ACCENT_BLUE);
        btnNuevoLote.addActionListener(e -> dialogoNuevoLote());
        JButton btnMerma = new JButton("Registrar Merma");
        btnMerma.addActionListener(e -> dialogoRegistrarMerma());
        JButton btnExcel = botonPrimario("Exportar Excel (.xlsx)", ACCENT_GREEN);
        btnExcel.addActionListener(e -> {
            File f = controller.exportarExcelGeneral("reportes_excel/Reporte_Consolidado_DonPepe_2026.xlsx");
            JOptionPane.showMessageDialog(this, "Archivo generado correctamente:\n" + f.getAbsolutePath());
        });

        botones.add(btnNuevoProd); botones.add(btnNuevoLote); botones.add(btnMerma); botones.add(btnExcel);
        top.add(filtros, BorderLayout.WEST);
        top.add(botones, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        modelInv = new DefaultTableModel(new String[]{"Codigo", "Producto", "Nro. Lote", "Vencimiento", "Dias", "Estado PEPS", "Stock", "Costo (S/.)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblInv = crearTablaLimpia(modelInv);
        tblInv.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                String s = val == null ? "" : val.toString();
                if (!sel) {
                    if (s.contains("Critico") || s.contains("Vencido")) { c.setBackground(new Color(254, 226, 226)); c.setForeground(new Color(153, 27, 27)); }
                    else if (s.contains("Por vencer")) { c.setBackground(new Color(254, 243, 199)); c.setForeground(new Color(146, 64, 14)); }
                    else { c.setBackground(new Color(220, 252, 231)); c.setForeground(new Color(22, 101, 52)); }
                }
                setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        });
        root.add(new JScrollPane(tblInv), BorderLayout.CENTER);
        return root;
    }

    private void refrescarTablaInventario() {
        modelInv.setRowCount(0);
        LocalDate ref = controller.getInventarioService().getFechaReferencia();
        int filtro = cboFiltroInv != null ? cboFiltroInv.getSelectedIndex() : 0;
        for (LoteProducto l : controller.obtenerLotesPeps()) {
            long dias = l.getDiasParaVencer(ref);
            if (filtro == 1 && dias >= 15) continue;
            if (filtro == 2 && dias > 30) continue;
            modelInv.addRow(new Object[]{
                l.getCodigoBarras(), l.getNombreProducto(), l.getNumeroLote(),
                l.getFechaVencimiento(), dias + " dias", l.calcularEstadoSemaforo(ref).getEtiqueta(),
                l.getCantidadDisponible(), String.format("%.2f", l.getCostoUnitario())
            });
        }
    }

    private void dialogoNuevoProducto() {
        JTextField txtEan = new JTextField("7750000123456");
        JTextField txtNom = new JTextField();
        JTextField txtCat = new JTextField("Abarrotes");
        JTextField txtCosto = new JTextField("3.00");
        JTextField txtVenta = new JTextField("4.00");
        Object[] form = {"Codigo EAN-13 (8 o 13 digitos):", txtEan, "Nombre:", txtNom, "Categoria:", txtCat, "Precio Costo (S/.):", txtCosto, "Precio Venta (S/.):", txtVenta};
        if (JOptionPane.showConfirmDialog(this, form, "Registrar Nuevo Producto", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Producto p = new Producto(controller.listarCatalogo().size() + 1, txtEan.getText().trim(),
                        txtNom.getText().trim(), txtCat.getText().trim(), "Unidad",
                        Double.parseDouble(txtCosto.getText().trim()), Double.parseDouble(txtVenta.getText().trim()), 10);
                controller.getInventarioService().registrarNuevoProducto(p);
                actualizarCombosProductos();
                JOptionPane.showMessageDialog(this, "Producto registrado en el catalogo.");
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
        }
    }

    private void dialogoNuevoLote() {
        JComboBox<String> cbo = new JComboBox<>();
        for (Producto p : controller.listarCatalogo()) cbo.addItem(p.getCodigoBarras() + " - " + p.getNombre());
        JTextField txtLote = new JTextField("LOT-2026-" + (100 + controller.obtenerLotesPeps().size()));
        JTextField txtCant = new JTextField("24");
        JTextField txtDias = new JTextField("60");
        Object[] form = {"Producto:", cbo, "Numero de Lote:", txtLote, "Cantidad:", txtCant, "Dias hasta vencimiento:", txtDias};
        if (JOptionPane.showConfirmDialog(this, form, "Ingresar Lote de Mercaderia", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String ean = cbo.getSelectedItem().toString().split(" - ")[0].trim();
                Producto p = controller.getInventarioService().buscarPorEan13ConCache(ean);
                LocalDate ref = controller.getInventarioService().getFechaReferencia();
                int cant = Integer.parseInt(txtCant.getText().trim());
                int dias = Integer.parseInt(txtDias.getText().trim());
                LoteProducto l = new LoteProducto(controller.getDataStore().nextLoteId(), p.getCodigoBarras(), p.getNombre(),
                        txtLote.getText().trim(), ref, ref.plusDays(dias), cant, cant, p.getPrecioCosto());
                controller.getInventarioService().registrarEntradaLotePeps(l);
                refrescarTablaInventario();
                JOptionPane.showMessageDialog(this, "Lote registrado correctamente.");
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
        }
    }

    private void dialogoRegistrarMerma() {
        JComboBox<String> cbo = new JComboBox<>();
        for (LoteProducto l : controller.obtenerLotesPeps()) {
            if (l.getCantidadDisponible() > 0) cbo.addItem(l.getCodigoBarras() + " | " + l.getNumeroLote() + " | " + l.getNombreProducto());
        }
        JTextField txtCant = new JTextField("1");
        JTextField txtMotivo = new JTextField("Empaque danado");
        Object[] form = {"Lote afectado:", cbo, "Cantidad de baja:", txtCant, "Motivo:", txtMotivo};
        if (JOptionPane.showConfirmDialog(this, form, "Registrar Merma", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String[] parts = cbo.getSelectedItem().toString().split(" \\| ");
                Usuario u = controller.getSecurityService().getUsuarioAutenticado();
                MermaInventario m = controller.registrarMerma(parts[0].trim(), parts[1].trim(),
                        Integer.parseInt(txtCant.getText().trim()), txtMotivo.getText().trim(), u != null ? u.getUsername() : "admin");
                refrescarTablaInventario();
                JOptionPane.showMessageDialog(this, String.format("Merma registrada. Perdida valorizada: S/. %.2f", m.getCostoPerdida()));
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
        }
    }

    // -------------------- TAB 4: CREDITOS VECINALES --------------------
    private JPanel crearTabCreditos() {
        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(PANEL_BG);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        modelFiados = new DefaultTableModel(new String[]{"DNI", "Cliente", "Telefono", "Limite (S/.)", "Deuda (S/.)", "Disponible (S/.)", "Estado"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        root.add(new JScrollPane(crearTablaLimpia(modelFiados)), BorderLayout.CENTER);

        JPanel panelDer = crearPanelCaja("Gestion de Abonos");
        panelDer.setPreferredSize(new Dimension(320, 460));
        panelDer.setLayout(new BoxLayout(panelDer, BoxLayout.Y_AXIS));

        cboClienteAbono = new JComboBox<>();
        JTextField txtMonto = new JTextField("30.00");
        JComboBox<String> cboMedio = new JComboBox<>(new String[]{"EFECTIVO", "YAPE/PLIN"});
        JTextField txtObs = new JTextField("Abono en mostrador");

        JPanel pCli = new JPanel(new BorderLayout(4, 2)); pCli.setOpaque(false);
        pCli.add(new JLabel("Cliente:"), BorderLayout.NORTH); pCli.add(cboClienteAbono, BorderLayout.CENTER);
        JPanel pMed = new JPanel(new BorderLayout(4, 2)); pMed.setOpaque(false);
        pMed.add(new JLabel("Medio de pago:"), BorderLayout.NORTH); pMed.add(cboMedio, BorderLayout.CENTER);

        JButton btnAbonar = botonPrimario("Registrar Abono", ACCENT_GREEN);
        btnAbonar.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnAbonar.addActionListener(e -> {
            try {
                String dni = cboClienteAbono.getSelectedItem().toString().split(" - ")[0].trim();
                AmortizacionCredito a = controller.abonarDeudaVecinal(dni, Double.parseDouble(txtMonto.getText().trim()),
                        cboMedio.getSelectedItem().toString(), txtObs.getText().trim());
                refrescarTodo();
                JOptionPane.showMessageDialog(this, String.format("Abono registrado.\nSaldo anterior: S/. %.2f\nNuevo saldo: S/. %.2f",
                        a.getSaldoAnterior(), a.getSaldoRestante()));
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Aviso", JOptionPane.WARNING_MESSAGE); }
        });

        JButton btnNuevoCli = new JButton("+ Registrar Nuevo Cliente");
        btnNuevoCli.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnNuevoCli.addActionListener(e -> dialogoNuevoCliente());

        panelDer.add(pCli); panelDer.add(Box.createVerticalStrut(8));
        panelDer.add(campoForm("Monto a abonar (S/.):", txtMonto));
        panelDer.add(pMed); panelDer.add(Box.createVerticalStrut(8));
        panelDer.add(campoForm("Observacion:", txtObs));
        panelDer.add(Box.createVerticalStrut(14));
        panelDer.add(btnAbonar);
        panelDer.add(Box.createVerticalStrut(12));
        panelDer.add(new JSeparator());
        panelDer.add(Box.createVerticalStrut(12));
        panelDer.add(btnNuevoCli);

        root.add(panelDer, BorderLayout.EAST);
        return root;
    }

    private void dialogoNuevoCliente() {
        JTextField txtDni = new JTextField();
        JTextField txtNom = new JTextField();
        JTextField txtDir = new JTextField("Urb. Covima - La Molina");
        JTextField txtTel = new JTextField();
        JTextField txtLim = new JTextField("100.00");
        Object[] form = {"DNI (8 digitos):", txtDni, "Nombres y Apellidos:", txtNom, "Direccion:", txtDir, "Telefono:", txtTel, "Limite de Credito (S/.):", txtLim};
        if (JOptionPane.showConfirmDialog(this, form, "Nuevo Cliente Vecinal", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                controller.registrarCliente(txtDni.getText().trim(), txtNom.getText().trim(), txtDir.getText().trim(),
                        txtTel.getText().trim(), Double.parseDouble(txtLim.getText().trim()));
                actualizarCombosClientes();
                refrescarTablaFiados();
                JOptionPane.showMessageDialog(this, "Cliente registrado correctamente.");
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
        }
    }

    private void refrescarTablaFiados() {
        modelFiados.setRowCount(0);
        for (ClienteVecinal c : controller.obtenerClientesVecinales()) {
            String est = c.getCreditoDisponible() < 15.0 ? "Cerca al limite" : "Habilitado";
            modelFiados.addRow(new Object[]{
                c.getDni(), c.getNombresApellidos(), c.getTelefono(),
                String.format("%.2f", c.getLimiteCredito()), String.format("%.2f", c.getDeudaActual()),
                String.format("%.2f", c.getCreditoDisponible()), est
            });
        }
    }

    // -------------------- TAB 5: ARQUEO Y CIERRE --------------------
    private JPanel crearTabArqueo() {
        JPanel root = new JPanel(new GridLayout(1, 2, 18, 0));
        root.setBackground(PANEL_BG);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel izq = crearPanelCaja("Cuadre de Caja del Turno");
        izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));

        lblFondoArq = new JLabel("S/. 0.00");
        lblEfVentasArq = new JLabel("S/. 0.00");
        lblEfAbonosArq = new JLabel("S/. 0.00");
        lblYapeArq = new JLabel("S/. 0.00");
        lblTarjArq = new JLabel("S/. 0.00");
        lblFiadoArq = new JLabel("S/. 0.00");
        lblEsperadoArq = new JLabel("S/. 0.00");
        lblEsperadoArq.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblEsperadoArq.setForeground(ACCENT_BLUE);

        izq.add(filaValor("Fondo inicial:", lblFondoArq));
        izq.add(filaValor("Ventas en efectivo:", lblEfVentasArq));
        izq.add(filaValor("Abonos en efectivo:", lblEfAbonosArq));
        izq.add(filaValor("Cobros Yape / Plin:", lblYapeArq));
        izq.add(filaValor("Cobros con Tarjeta:", lblTarjArq));
        izq.add(filaValor("Ventas al fiado:", lblFiadoArq));
        izq.add(Box.createVerticalStrut(6));
        izq.add(new JSeparator());
        izq.add(Box.createVerticalStrut(6));
        izq.add(filaValor("EFECTIVO ESPERADO:", lblEsperadoArq));
        izq.add(Box.createVerticalStrut(10));

        txtContadoArq = new JTextField("150.00");
        txtObsArq = new JTextField();
        izq.add(campoForm("Efectivo fisico contado (S/.):", txtContadoArq));
        izq.add(campoForm("Justificacion (obligatoria si descuadre > S/. 2.00):", txtObsArq));
        izq.add(Box.createVerticalStrut(12));

        JButton btnCerrar = botonPrimario("Cerrar Turno y Generar Informe Z", ACCENT_RED);
        btnCerrar.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnCerrar.addActionListener(e -> {
            try {
                TurnoCaja t = controller.cerrarCajaConArqueo(Double.parseDouble(txtContadoArq.getText().trim()), txtObsArq.getText().trim());
                txtInformeZ.setText(controller.generarInformeZTexto(t));
                actualizarEncabezado();
                JOptionPane.showMessageDialog(this, "Turno cerrado correctamente.\nSe ha generado el Informe Z y el respaldo en backups_sqlite/.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validacion de Arqueo", JOptionPane.WARNING_MESSAGE);
            }
        });
        izq.add(btnCerrar);

        JPanel der = crearPanelCaja("Vista Previa de Informe Z");
        der.setLayout(new BorderLayout());
        txtInformeZ = new JTextArea();
        txtInformeZ.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txtInformeZ.setEditable(false);
        txtInformeZ.setBackground(new Color(252, 252, 245));
        txtInformeZ.setBorder(new EmptyBorder(10, 12, 10, 12));
        der.add(new JScrollPane(txtInformeZ), BorderLayout.CENTER);

        root.add(izq);
        root.add(der);
        return root;
    }

    private void refrescarArqueo() {
        controller.getArqueoCajaService().obtenerTurnoActivo().ifPresent(t -> {
            lblFondoArq.setText(String.format("S/. %.2f", t.getFondoInicial()));
            lblEfVentasArq.setText(String.format("S/. %.2f", t.getTotalEfectivoVentas()));
            lblEfAbonosArq.setText(String.format("S/. %.2f", t.getTotalAmortizacionesEfectivo()));
            lblYapeArq.setText(String.format("S/. %.2f", t.getTotalYapePlin()));
            lblTarjArq.setText(String.format("S/. %.2f", t.getTotalTarjeta()));
            lblFiadoArq.setText(String.format("S/. %.2f", t.getTotalCreditoFiado()));
            lblEsperadoArq.setText(String.format("S/. %.2f", t.getEfectivoEsperadoEnCaja()));
            txtContadoArq.setText(String.format(Locale.US, "%.2f", t.getEfectivoEsperadoEnCaja()));
            txtInformeZ.setText(controller.generarInformeZTexto(t));
        });
    }

    private void mostrarVisorLog() {
        try {
            Path p = Paths.get("logs", "minimarket-donpepe-audit.log");
            String content = Files.exists(p) ? Files.readString(p, StandardCharsets.UTF_8) : "Aun no hay registros en el log.";
            JTextArea ta = new JTextArea(content, 20, 82);
            ta.setFont(new Font("Monospaced", Font.PLAIN, 11));
            ta.setEditable(false);
            ta.setCaretPosition(ta.getDocument().getLength());
            JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Registro de Auditoria (logs/minimarket-donpepe-audit.log)", JOptionPane.PLAIN_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo leer el log: " + ex.getMessage());
        }
    }

    private void actualizarCombosProductos() {
        if (cboProductosPos == null) return;
        cboProductosPos.removeAllItems();
        for (Producto p : controller.listarCatalogo()) {
            cboProductosPos.addItem(p.getCodigoBarras() + " - " + p.getNombre() + " (S/. " + String.format("%.2f", p.getPrecioVenta()) + ")");
        }
    }

    private void actualizarCombosClientes() {
        if (cboClienteFiadoPos != null) cboClienteFiadoPos.removeAllItems();
        if (cboClienteAbono != null) cboClienteAbono.removeAllItems();
        for (ClienteVecinal c : controller.obtenerClientesVecinales()) {
            String item = c.getDni() + " - " + c.getNombresApellidos();
            if (cboClienteFiadoPos != null) cboClienteFiadoPos.addItem(item);
            if (cboClienteAbono != null) cboClienteAbono.addItem(item);
        }
    }

    private void actualizarEncabezado() {
        Usuario u = controller.getSecurityService().getUsuarioAutenticado();
        lblUsuarioTop.setText(u != null ? "Usuario: " + u.getUsername() + " (" + u.getRol().getEtiqueta() + ")" : "Sin sesion activa");
        boolean abierto = controller.getArqueoCajaService().obtenerTurnoActivo().isPresent();
        lblTurnoTop.setText(abierto ? "Turno: ABIERTO" : "Turno: CERRADO");
        lblTurnoTop.setForeground(abierto ? new Color(169, 223, 191) : new Color(245, 183, 177));
    }

    private void actualizarBarraSalud() {
        if (lblSaludJvm != null) lblSaludJvm.setText(controller.getHealthMonitorService().resumenEstadoBarra());
    }

    private void refrescarTodo() {
        actualizarEncabezado();
        refrescarCarritoPos();
        refrescarTablaInventario();
        refrescarTablaFiados();
        refrescarArqueo();
        actualizarBarraSalud();
    }

    private JPanel crearPanelCaja(String titulo) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(new LineBorder(new Color(213, 219, 219), 1), " " + titulo + " "),
                new EmptyBorder(10, 12, 10, 12)));
        return p;
    }

    private JButton botonPrimario(String texto, Color bg) {
        JButton b = new JButton(texto);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setFocusPainted(false);
        return b;
    }

    private JPanel campoForm(String lbl, JTextField txt) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        p.add(new JLabel(lbl), BorderLayout.NORTH);
        p.add(txt, BorderLayout.CENTER);
        return p;
    }

    private JPanel filaValor(String lbl, JLabel val) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        p.add(new JLabel(lbl), BorderLayout.WEST);
        p.add(val, BorderLayout.EAST);
        return p;
    }

    private JTable crearTablaLimpia(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    private GridBagConstraints gbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 6, 4, 6); g.weightx = 1.0;
        return g;
    }
}
