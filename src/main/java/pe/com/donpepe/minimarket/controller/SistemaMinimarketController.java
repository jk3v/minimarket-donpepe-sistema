package pe.com.donpepe.minimarket.controller;

import pe.com.donpepe.minimarket.dao.SqliteDataStore;
import pe.com.donpepe.minimarket.model.*;
import pe.com.donpepe.minimarket.security.SecurityService;
import pe.com.donpepe.minimarket.service.*;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

public class SistemaMinimarketController {
    private final SqliteDataStore dataStore;
    private final SecurityService securityService;
    private final InventarioPepsService inventarioService;
    private final CreditoVecinalService creditoService;
    private final VentaPosService ventaPosService;
    private final ArqueoCajaService arqueoCajaService;
    private final ExcelReportExporterService excelExporterService;
    private final SystemHealthMonitorService healthMonitorService;

    public SistemaMinimarketController() { this(LocalDate.now()); }

    public SistemaMinimarketController(LocalDate fechaSistema) {
        this.dataStore = new SqliteDataStore(fechaSistema);
        this.securityService = new SecurityService(dataStore);
        this.inventarioService = new InventarioPepsService(dataStore, dataStore, fechaSistema);
        this.creditoService = new CreditoVecinalService(dataStore, dataStore);
        this.ventaPosService = new VentaPosService(inventarioService, creditoService, dataStore, dataStore, dataStore,
                new DescuentoPepsAutomaticoStrategy(fechaSistema));
        this.arqueoCajaService = new ArqueoCajaService(dataStore);
        this.excelExporterService = new ExcelReportExporterService();
        this.healthMonitorService = new SystemHealthMonitorService(inventarioService);
    }

    public Usuario iniciarSesion(String u, String p) { return securityService.autenticar(u, p); }
    public void cerrarSesion() { securityService.cerrarSesion(); }
    public TurnoCaja abrirTurno(String u, double f) { return arqueoCajaService.abrirTurnoCaja(u, f); }
    public DetalleVenta escanearProductoPos(String ean, int cant) { return ventaPosService.construirLineaVentaPeps(ean, cant); }
    public Venta registrarVenta(List<DetalleVenta> items, double ef, double yp, double tj, double fi, String dni) {
        return ventaPosService.procesarVentaTransaccional(items, ef, yp, tj, fi, dni);
    }
    public String generarTicketTexto(Venta v) { return ventaPosService.formatearTicketTermico80mm(v); }
    public List<Producto> listarCatalogo() { return inventarioService.listarCatalogoProductos(); }
    public List<LoteProducto> obtenerLotesPeps() { return inventarioService.listarInventarioConSemaforoPeps(); }
    public List<ClienteVecinal> obtenerClientesVecinales() { return creditoService.listarPadronClientes(); }
    public void registrarCliente(String dni, String nom, String dir, String tel, double lim) {
        creditoService.registrarNuevoCliente(dni, nom, dir, tel, lim);
    }
    public AmortizacionCredito abonarDeudaVecinal(String dni, double m, String mp, String obs) {
        return creditoService.registrarAmortizacion(dni, m, mp, obs);
    }
    public MermaInventario registrarMerma(String ean, String lote, int c, String mot, String u) {
        return inventarioService.registrarBajaPorMerma(ean, lote, c, mot, u);
    }
    public TurnoCaja cerrarCajaConArqueo(double ef, String just) { return arqueoCajaService.ejecutarArqueoYCierreTurno(ef, just); }
    public String generarInformeZTexto(TurnoCaja t) { return arqueoCajaService.generarInformeZTermico(t); }
    public File exportarExcelGeneral(String ruta) {
        return excelExporterService.exportarReporteConsolidadoExcel(
                inventarioService.listarInventarioConSemaforoPeps(), creditoService.listarPadronClientes(),
                inventarioService.getFechaReferencia(), ruta);
    }

    public SqliteDataStore getDataStore() { return dataStore; }
    public SecurityService getSecurityService() { return securityService; }
    public InventarioPepsService getInventarioService() { return inventarioService; }
    public CreditoVecinalService getCreditoService() { return creditoService; }
    public VentaPosService getVentaPosService() { return ventaPosService; }
    public ArqueoCajaService getArqueoCajaService() { return arqueoCajaService; }
    public SystemHealthMonitorService getHealthMonitorService() { return healthMonitorService; }
}
