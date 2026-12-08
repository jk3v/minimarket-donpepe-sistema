package pe.com.donpepe.minimarket.service;

import com.google.common.base.Preconditions;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.*;
import pe.com.donpepe.minimarket.dao.*;
import pe.com.donpepe.minimarket.model.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VentaPosService {
    private static final Logger log = LoggerFactory.getLogger(VentaPosService.class);
    private static final double TASA_IGV = 0.18;

    private final InventarioPepsService inventarioService;
    private final CreditoVecinalService creditoService;
    private final TurnoCajaDao turnoDao;
    private final VentaDao ventaDao;
    private final SqliteDataStore dataStore;
    private final PoliticaDescuentoStrategy politicaDescuento;

    public VentaPosService(InventarioPepsService inv, CreditoVecinalService cred, TurnoCajaDao turnoDao,
                           VentaDao ventaDao, SqliteDataStore ds, PoliticaDescuentoStrategy politica) {
        this.inventarioService = Preconditions.checkNotNull(inv);
        this.creditoService = Preconditions.checkNotNull(cred);
        this.turnoDao = Preconditions.checkNotNull(turnoDao);
        this.ventaDao = Preconditions.checkNotNull(ventaDao);
        this.dataStore = Preconditions.checkNotNull(ds);
        this.politicaDescuento = Preconditions.checkNotNull(politica);
    }

    public DetalleVenta construirLineaVentaPeps(String ean, int cantidad) {
        Producto prod = inventarioService.buscarPorEan13ConCache(ean);
        LoteProducto lote = inventarioService.obtenerLotePrioritarioPepsParaVenta(ean, cantidad);
        double desc = politicaDescuento.calcularDescuentoUnitario(prod, lote);
        return new DetalleVenta(prod.getCodigoBarras(), prod.getNombre(), lote.getNumeroLote(), cantidad, prod.getPrecioVenta(), desc);
    }

    public Venta procesarVentaTransaccional(List<DetalleVenta> items, double efectivo, double yapePlin,
                                            double tarjeta, double fiado, String dniCliente) {
        TurnoCaja turno = turnoDao.obtenerTurnoAbierto()
                .orElseThrow(() -> new IllegalStateException("Debe abrir un turno de caja antes de registrar ventas."));
        Preconditions.checkArgument(CollectionUtils.isNotEmpty(items), "Agregue al menos un producto al carrito.");
        double total = Math.round(items.stream().mapToDouble(DetalleVenta::getSubtotalLinea).sum() * 100.0) / 100.0;
        double desc = Math.round(items.stream().mapToDouble(i -> i.getDescuentoUnitario() * i.getCantidad()).sum() * 100.0) / 100.0;
        double sub = Math.round((total / (1.0 + TASA_IGV)) * 100.0) / 100.0;
        double igv = Math.round((total - sub) * 100.0) / 100.0;
        double noEfectivo = Math.round((yapePlin + tarjeta + fiado) * 100.0) / 100.0;
        Preconditions.checkArgument(noEfectivo <= total + 0.001, "Los pagos digitales/fiado superan el total de la venta.");
        Preconditions.checkArgument((efectivo + noEfectivo) >= total - 0.001, "El monto recibido es menor al total a cobrar.");
        double efectivoNeto = Math.round((total - noEfectivo) * 100.0) / 100.0;
        double vuelto = Math.round((efectivo - efectivoNeto) * 100.0) / 100.0;

        if (fiado > 0) {
            Preconditions.checkArgument(StringUtils.isNotBlank(dniCliente), "Seleccione un cliente (DNI) para ventas al fiado.");
            creditoService.validarYCargarFiado(dniCliente, fiado);
        }
        for (DetalleVenta item : items) inventarioService.descontarStockPeps(item.getCodigoBarras(), item.getCantidad());

        int id = dataStore.nextVentaId();
        String nro = String.format("B001-%06d", id);
        Venta v = new Venta(id, nro, turno.getId(), turno.getCajeroUsername(), dniCliente, LocalDateTime.now(),
                sub, igv, desc, total, efectivoNeto, yapePlin, tarjeta, fiado, vuelto, items);
        ventaDao.registrarVentaTransaccional(v);
        turno.addEfectivoVentas(efectivoNeto); turno.addYapePlin(yapePlin);
        turno.addTarjeta(tarjeta); turno.addCreditoFiado(fiado);
        turnoDao.actualizarTurno(turno);
        log.info("Venta registrada: {} total=S/.{} vuelto=S/.{}", nro, total, vuelto);
        return v;
    }

    public String formatearTicketTermico80mm(Venta v) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("   MINIMARKET Y COMERCIAL DON PEPE EIRL \n");
        sb.append("           RUC: 20608912345             \n");
        sb.append("     Urb. Covima - La Molina, Lima      \n");
        sb.append("========================================\n");
        sb.append("BOLETA: ").append(v.getNumeroComprobante()).append("\n");
        sb.append("FECHA:  ").append(v.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))).append("\n");
        sb.append("CAJERO: ").append(v.getCajeroUsername()).append("\n");
        sb.append("----------------------------------------\n");
        for (DetalleVenta d : v.getItems()) {
            String n = d.getNombreProducto().length() > 20 ? d.getNombreProducto().substring(0, 20) : d.getNombreProducto();
            sb.append(String.format("%-20s %2d x %5.2f = %6.2f\n", n, d.getCantidad(), d.getPrecioUnitario() - d.getDescuentoUnitario(), d.getSubtotalLinea()));
            sb.append("  Lote: ").append(d.getNumeroLotePeps()).append("\n");
        }
        sb.append("----------------------------------------\n");
        sb.append(String.format("OP. GRAVADA:               S/. %8.2f\n", v.getSubtotalBase()));
        sb.append(String.format("IGV (18%%):                 S/. %8.2f\n", v.getIgv()));
        if (v.getDescuentoTotal() > 0) sb.append(String.format("DESCUENTO PEPS:           -S/. %8.2f\n", v.getDescuentoTotal()));
        sb.append(String.format("TOTAL A PAGAR:             S/. %8.2f\n", v.getTotal()));
        sb.append("----------------------------------------\n");
        sb.append(String.format("EFECTIVO: S/. %.2f | YAPE/PLIN: S/. %.2f\n", v.getMontoEfectivo() + v.getVuelto(), v.getMontoYapePlin()));
        sb.append(String.format("TARJETA:  S/. %.2f | FIADO:     S/. %.2f\n", v.getMontoTarjeta(), v.getMontoFiado()));
        sb.append(String.format("VUELTO:                    S/. %8.2f\n", v.getVuelto()));
        sb.append("========================================\n");
        sb.append("      Gracias por su preferencia        \n");
        return sb.toString();
    }
}
