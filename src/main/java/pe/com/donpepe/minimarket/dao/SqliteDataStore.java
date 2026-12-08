package pe.com.donpepe.minimarket.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.com.donpepe.minimarket.model.*;
import pe.com.donpepe.minimarket.security.SecurityService;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.*;

public class SqliteDataStore implements UsuarioDao, ProductoDao, LoteProductoDao,
        ClienteVecinalDao, VentaDao, TurnoCajaDao {

    private static final Logger log = LoggerFactory.getLogger(SqliteDataStore.class);

    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();
    private final Map<String, Producto> productos = new LinkedHashMap<>();
    private final List<LoteProducto> lotes = new ArrayList<>();
    private final Map<String, ClienteVecinal> clientes = new LinkedHashMap<>();
    private final List<Venta> ventas = new ArrayList<>();
    private final List<AmortizacionCredito> amortizaciones = new ArrayList<>();
    private final List<MermaInventario> mermas = new ArrayList<>();
    private TurnoCaja turnoActual;
    private int secuenciaTurno = 1;
    private int secuenciaVenta = 1;
    private int secuenciaLote = 1;
    private final LocalDate fechaReferenciaSistema;

    public SqliteDataStore() { this(LocalDate.now()); }

    public SqliteDataStore(LocalDate fechaReferenciaSistema) {
        this.fechaReferenciaSistema = fechaReferenciaSistema;
        cargarDatosIniciales();
    }

    private void cargarDatosIniciales() {
        registrarUsuarioSemilla(1, "admin", "Admin2026!", "Jose Carrillo (Admin)", RolUsuario.ADMINISTRADOR);
        registrarUsuarioSemilla(2, "cajero_ana", "Caja2026!", "Ana Maria Quispe", RolUsuario.CAJERO);
        registrarUsuarioSemilla(3, "almacen_luis", "Almacen2026!", "Luis Alberto Huaman", RolUsuario.ALMACENERO);

        guardar(new Producto(1, "7751271011204", "Leche Evaporada Gloria Azul 400g", "Lacteos", "Lata", 3.40, 4.20, 24));
        guardar(new Producto(2, "7751271023450", "Yogurt Gloria Fresa 1Kg", "Lacteos", "Botella", 5.50, 7.50, 12));
        guardar(new Producto(3, "7750243055109", "Aceite Vegetal Primor 1L", "Abarrotes", "Botella", 7.80, 9.80, 15));
        guardar(new Producto(4, "7750885014205", "Arroz Extra Costeno 750g", "Abarrotes", "Bolsa", 3.20, 4.30, 30));
        guardar(new Producto(5, "7751271088909", "Queso Edam Bonle 250g", "Lacteos", "Paquete", 7.20, 9.50, 10));
        guardar(new Producto(6, "7750182001505", "Inca Kola Sin Azucar 1.5L", "Bebidas", "Botella", 4.80, 6.50, 20));
        guardar(new Producto(7, "7750243011884", "Fideos Don Vittorio 500g", "Abarrotes", "Paquete", 2.90, 3.80, 25));
        guardar(new Producto(8, "7750670002310", "Atun Florida en Aceite 170g", "Conservas", "Lata", 4.50, 6.00, 18));

        LoteProducto loteRojo = new LoteProducto(secuenciaLote++, "7751271023450", "Yogurt Gloria Fresa 1Kg",
                "LOT-2026-Y01", fechaReferenciaSistema.minusDays(20), fechaReferenciaSistema.plusDays(8), 20, 14, 5.50);
        loteRojo.setDescuentoPromocional(0.20);
        lotes.add(loteRojo);
        lotes.add(new LoteProducto(secuenciaLote++, "7751271023450", "Yogurt Gloria Fresa 1Kg",
                "LOT-2026-Y02", fechaReferenciaSistema.minusDays(2), fechaReferenciaSistema.plusDays(45), 24, 24, 5.60));

        LoteProducto loteAmarillo = new LoteProducto(secuenciaLote++, "7751271088909", "Queso Edam Bonle 250g",
                "LOT-2026-Q04", fechaReferenciaSistema.minusDays(15), fechaReferenciaSistema.plusDays(21), 15, 11, 7.20);
        loteAmarillo.setDescuentoPromocional(0.10);
        lotes.add(loteAmarillo);

        lotes.add(new LoteProducto(secuenciaLote++, "7751271011204", "Leche Evaporada Gloria Azul 400g",
                "LOT-2026-L10", fechaReferenciaSistema.minusDays(10), fechaReferenciaSistema.plusDays(95), 60, 48, 3.40));
        lotes.add(new LoteProducto(secuenciaLote++, "7750243055109", "Aceite Vegetal Primor 1L",
                "LOT-2026-A08", fechaReferenciaSistema.minusDays(12), fechaReferenciaSistema.plusDays(180), 40, 32, 7.80));
        lotes.add(new LoteProducto(secuenciaLote++, "7750885014205", "Arroz Extra Costeno 750g",
                "LOT-2026-R12", fechaReferenciaSistema.minusDays(5), fechaReferenciaSistema.plusDays(210), 80, 65, 3.20));
        lotes.add(new LoteProducto(secuenciaLote++, "7750182001505", "Inca Kola Sin Azucar 1.5L",
                "LOT-2026-G03", fechaReferenciaSistema.minusDays(7), fechaReferenciaSistema.plusDays(120), 48, 38, 4.80));
        lotes.add(new LoteProducto(secuenciaLote++, "7750243011884", "Fideos Don Vittorio 500g",
                "LOT-2026-F09", fechaReferenciaSistema.minusDays(14), fechaReferenciaSistema.plusDays(240), 50, 44, 2.90));
        lotes.add(new LoteProducto(secuenciaLote++, "7750670002310", "Atun Florida en Aceite 170g",
                "LOT-2026-T02", fechaReferenciaSistema.minusDays(30), fechaReferenciaSistema.plusDays(365), 36, 30, 4.50));

        guardarCliente(new ClienteVecinal(1, "43891024", "Rosa Elena Mendoza", "Urb. Covima Mz. B Lt. 12", "987654321", 150.00, 85.50));
        guardarCliente(new ClienteVecinal(2, "41029384", "Carlos Alberto Gutierrez", "Av. Separadora Industrial 1140", "991234567", 120.00, 112.00));
        guardarCliente(new ClienteVecinal(3, "72910485", "Maria Fernanda Chavez", "Urb. Santa Patricia Calle 4", "945612378", 200.00, 35.00));
        guardarCliente(new ClienteVecinal(4, "09812345", "Jorge Luis Paredes", "Psje. Los Pinos 112", "976543210", 100.00, 0.00));
    }

    private void registrarUsuarioSemilla(int id, String username, String plainPass, String nombre, RolUsuario rol) {
        String salt = SecurityService.generarSalt();
        usuarios.put(username, new Usuario(id, username, SecurityService.hashPassword(plainPass, salt), salt, nombre, rol));
    }

    @Override public Optional<Usuario> buscarPorUsername(String u) { return Optional.ofNullable(usuarios.get(u)); }
    @Override public void guardar(Usuario u) { usuarios.put(u.getUsername(), u); }
    @Override public void actualizar(Usuario u) { usuarios.put(u.getUsername(), u); }
    @Override public List<Usuario> listarUsuarios() { return new ArrayList<>(usuarios.values()); }

    @Override public Optional<Producto> buscarPorCodigoBarras(String c) { return Optional.ofNullable(productos.get(c)); }
    @Override public List<Producto> buscarPorTextoPredictivo(String filtro) {
        String q = filtro == null ? "" : filtro.trim().toLowerCase();
        return productos.values().stream()
                .filter(p -> p.getNombre().toLowerCase().contains(q) || p.getCodigoBarras().contains(q))
                .collect(Collectors.toList());
    }
    @Override public List<Producto> listarProductos() { return new ArrayList<>(productos.values()); }
    @Override public void guardar(Producto p) { productos.put(p.getCodigoBarras(), p); }
    @Override public void actualizar(Producto p) { productos.put(p.getCodigoBarras(), p); }

    @Override public List<LoteProducto> listarLotesActivosOrdenadosPeps(String ean) {
        return lotes.stream().filter(l -> l.getCodigoBarras().equals(ean) && l.getCantidadDisponible() > 0)
                .sorted(Comparator.comparing(LoteProducto::getFechaVencimiento)).collect(Collectors.toList());
    }
    @Override public List<LoteProducto> listarTodosLosLotesOrdenadosPeps() {
        return lotes.stream().sorted(Comparator.comparing(LoteProducto::getFechaVencimiento)).collect(Collectors.toList());
    }
    @Override public void guardarLote(LoteProducto lote) { lotes.add(lote); }
    @Override public void actualizarLote(LoteProducto lote) {
        for (int i = 0; i < lotes.size(); i++) {
            if (lotes.get(i).getNumeroLote().equals(lote.getNumeroLote()) && lotes.get(i).getCodigoBarras().equals(lote.getCodigoBarras())) {
                lotes.set(i, lote); return;
            }
        }
    }
    @Override public void registrarMerma(MermaInventario merma) { mermas.add(merma); }
    @Override public List<MermaInventario> listarMermas() { return new ArrayList<>(mermas); }

    @Override public Optional<ClienteVecinal> buscarPorDni(String dni) { return Optional.ofNullable(clientes.get(dni)); }
    @Override public List<ClienteVecinal> listarClientes() { return new ArrayList<>(clientes.values()); }
    @Override public void guardarCliente(ClienteVecinal c) { clientes.put(c.getDni(), c); }
    @Override public void actualizarCliente(ClienteVecinal c) { clientes.put(c.getDni(), c); }
    @Override public void registrarAmortizacion(AmortizacionCredito a) { amortizaciones.add(a); }
    @Override public List<AmortizacionCredito> listarAmortizacionesPorDni(String dni) {
        return amortizaciones.stream().filter(a -> a.getDniCliente().equals(dni)).collect(Collectors.toList());
    }

    @Override public synchronized void registrarVentaTransaccional(Venta v) { ventas.add(v); }
    @Override public List<Venta> listarPorTurno(int turnoId) {
        return ventas.stream().filter(v -> v.getTurnoId() == turnoId).collect(Collectors.toList());
    }
    @Override public List<Venta> listarTodas() { return new ArrayList<>(ventas); }

    @Override public TurnoCaja abrirTurno(String cajero, double fondo) {
        this.turnoActual = new TurnoCaja(secuenciaTurno++, cajero, LocalDateTime.now(), fondo);
        return this.turnoActual;
    }
    @Override public Optional<TurnoCaja> obtenerTurnoAbierto() {
        return (turnoActual != null && turnoActual.isAbierto()) ? Optional.of(turnoActual) : Optional.empty();
    }
    @Override public void actualizarTurno(TurnoCaja t) { this.turnoActual = t; }

    @Override public String generarRespaldoBaseDatosLocal() {
        try {
            File backupDir = new File("backups_sqlite");
            if (!backupDir.exists()) backupDir.mkdirs();
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            File zipFile = new File(backupDir, "minimarket_donpepe_backup_" + ts + ".db.zip");
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
                zos.putNextEntry(new ZipEntry("minimarket_donpepe.db.sql"));
                String dump = "-- Respaldo local SQLite - Minimarket Don Pepe\n-- Fecha: " + LocalDateTime.now()
                        + "\n-- Productos: " + productos.size() + " | Lotes: " + lotes.size() + " | Ventas: " + ventas.size() + "\n";
                zos.write(dump.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            log.info("Respaldo generado: {}", zipFile.getAbsolutePath());
            return zipFile.getAbsolutePath();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el respaldo local", e);
        }
    }

    public int nextVentaId() { return secuenciaVenta++; }
    public int nextLoteId() { return secuenciaLote++; }
}
