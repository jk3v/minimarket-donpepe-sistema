package pe.com.donpepe.minimarket;

import org.junit.jupiter.api.*;
import pe.com.donpepe.minimarket.controller.SistemaMinimarketController;
import pe.com.donpepe.minimarket.model.*;

import java.io.File;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class MinimarketTddTestSuite {
    private SistemaMinimarketController controller;

    @BeforeEach
    public void setUp() { controller = new SistemaMinimarketController(LocalDate.of(2026, 12, 8)); }

    @Test
    @DisplayName("TDD-01: Autenticacion SHA-256 + Salt y bloqueo tras 3 fallos")
    public void testAutenticacionYBloqueo() {
        Usuario admin = controller.iniciarSesion("admin", "Admin2026!");
        assertEquals(RolUsuario.ADMINISTRADOR, admin.getRol());
        assertThrows(SecurityException.class, () -> controller.iniciarSesion("cajero_ana", "Err1"), "Intento 1");
        assertThrows(SecurityException.class, () -> controller.iniciarSesion("cajero_ana", "Err2"), "Intento 2");
        assertThrows(SecurityException.class, () -> controller.iniciarSesion("cajero_ana", "Err3"), "Intento 3");
        assertThrows(SecurityException.class, () -> controller.iniciarSesion("cajero_ana", "Caja2026!"), "Bloqueada");
    }

    @Test
    @DisplayName("TDD-02: Impedir venta sin turno abierto")
    public void testBloqueoSinTurno() {
        DetalleVenta item = controller.escanearProductoPos("7751271011204", 1);
        assertThrows(IllegalStateException.class, () ->
                controller.registrarVenta(Collections.singletonList(item), 10.0, 0, 0, 0, null), "Sin turno");
    }

    @Test
    @DisplayName("TDD-03: Validar precio venta >= costo")
    public void testValidacionCatalogo() {
        Producto inv = new Producto(99, "7759999999991", "Prueba", "Abarrotes", "Und", 10.0, 8.5, 5);
        assertThrows(IllegalArgumentException.class, () -> controller.getInventarioService().registrarNuevoProducto(inv), "Precio invalido");
    }

    @Test
    @DisplayName("TDD-04: Seleccion PEPS y 20% descuento en lote critico")
    public void testPeps() {
        DetalleVenta d = controller.escanearProductoPos("7751271023450", 2);
        assertEquals("LOT-2026-Y01", d.getNumeroLotePeps());
        assertEquals(12.00, d.getSubtotalLinea(), 0.01);
    }

    @Test
    @DisplayName("TDD-05: Pagos mixtos y calculo exacto de vuelto")
    public void testPagosMixtos() {
        controller.abrirTurno("admin", 100.00);
        DetalleVenta i1 = controller.escanearProductoPos("7751271023450", 2);
        DetalleVenta i2 = controller.escanearProductoPos("7750243055109", 1);
        Venta v = controller.registrarVenta(Arrays.asList(i1, i2), 15.0, 10.0, 0.0, 0.0, null);
        assertEquals(21.80, v.getTotal(), 0.01);
        assertEquals(3.20, v.getVuelto(), 0.01);
    }

    @Test
    @DisplayName("TDD-06: Control de limite de credito y amortizacion")
    public void testFiadoYAmortizacion() {
        controller.abrirTurno("admin", 100.00);
        assertThrows(IllegalStateException.class, () -> controller.getCreditoService().validarYCargarFiado("41029384", 15.0), "Tope");
        AmortizacionCredito a = controller.abonarDeudaVecinal("41029384", 50.0, "EFECTIVO", "Pago");
        assertEquals(62.00, a.getSaldoRestante(), 0.01);
        assertEquals(77.00, controller.getCreditoService().validarYCargarFiado("41029384", 15.0).getDeudaActual(), 0.01);
    }

    @Test
    @DisplayName("TDD-07: Baja de merma descuenta stock y valoriza perdida")
    public void testMerma() {
        MermaInventario m = controller.registrarMerma("7751271088909", "LOT-2026-Q04", 2, "Empaque danado", "almacen_luis");
        assertEquals(14.40, m.getCostoPerdida(), 0.01);
        assertEquals(9, controller.getInventarioService().obtenerStockTotalVigentes("7751271088909"));
    }

    @Test
    @DisplayName("TDD-08: Arqueo exige sustento si descuadre > S/. 2.00 y genera backup")
    public void testArqueo() {
        controller.abrirTurno("admin", 150.00);
        assertThrows(IllegalArgumentException.class, () -> controller.cerrarCajaConArqueo(140.0, ""), "Sustento");
        TurnoCaja c = controller.cerrarCajaConArqueo(140.0, "Compra de hielo");
        assertFalse(c.isAbierto());
        assertEquals(-10.00, c.getDiferenciaArqueo(), 0.01);
    }

    @Test
    @DisplayName("TDD-09: Exportacion Excel con Apache POI")
    public void testExcelPoi() {
        File f = controller.exportarExcelGeneral("target/test_reporte.xlsx");
        assertTrue(f.exists() && f.length() > 100, "Excel creado");
    }

    @Test
    @DisplayName("TDD-10: Telemetria de salud JVM")
    public void testMonitoreoJvm() {
        Map<String, Object> m = controller.getHealthMonitorService().obtenerMetricasSalud();
        assertNotNull(m.get("estado"), "Estado");
        assertTrue((int) m.get("hilosActivos") > 0, "Hilos");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== Ejecutando Pruebas Unitarias (JUnit 5) ===");
        MinimarketTddTestSuite suite = new MinimarketTddTestSuite();
        int ok = 0;
        for (Method m : MinimarketTddTestSuite.class.getDeclaredMethods()) {
            if (m.isAnnotationPresent(Test.class)) {
                suite.setUp();
                DisplayName dn = m.getAnnotation(DisplayName.class);
                m.invoke(suite);
                ok++;
                System.out.printf(" [OK] %s%n", dn != null ? dn.value() : m.getName());
            }
        }
        System.out.printf("=== Resultado: %d/%d pruebas aprobadas ===%n", ok, ok);
    }
}
