package pe.com.donpepe.minimarket.service;

import com.google.common.base.Preconditions;
import com.google.common.cache.*;
import com.google.common.collect.ImmutableList;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.*;
import org.slf4j.*;
import pe.com.donpepe.minimarket.dao.*;
import pe.com.donpepe.minimarket.model.*;
import pe.com.donpepe.minimarket.security.SecurityService;

import java.time.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class InventarioPepsService {
    private static final Logger log = LoggerFactory.getLogger(InventarioPepsService.class);
    private final ProductoDao productoDao;
    private final LoteProductoDao loteDao;
    private final Cache<String, Producto> productoCacheEan13;
    private final LocalDate fechaReferencia;

    public InventarioPepsService(ProductoDao productoDao, LoteProductoDao loteDao, LocalDate fechaReferencia) {
        this.productoDao = Preconditions.checkNotNull(productoDao);
        this.loteDao = Preconditions.checkNotNull(loteDao);
        this.fechaReferencia = Preconditions.checkNotNull(fechaReferencia);
        this.productoCacheEan13 = CacheBuilder.newBuilder().maximumSize(1000).expireAfterWrite(30, TimeUnit.MINUTES).build();
    }

    public Producto buscarPorEan13ConCache(String ean) {
        SecurityService.validarCodigoEan13(ean);
        Producto cached = productoCacheEan13.getIfPresent(ean);
        if (cached != null) return cached;
        Producto prod = productoDao.buscarPorCodigoBarras(ean)
                .orElseThrow(() -> new IllegalArgumentException("No se encontro producto con codigo: " + ean));
        productoCacheEan13.put(ean, prod);
        return prod;
    }

    public void registrarNuevoProducto(Producto p) {
        Preconditions.checkNotNull(p, "Producto requerido");
        SecurityService.validarCodigoEan13(p.getCodigoBarras());
        Validate.notBlank(p.getNombre(), "El nombre es obligatorio");
        Preconditions.checkArgument(p.getPrecioCosto() > 0, "El costo debe ser mayor a 0");
        Preconditions.checkArgument(p.getPrecioVenta() >= p.getPrecioCosto(), "El precio de venta no puede ser menor al costo");
        Preconditions.checkArgument(productoDao.buscarPorCodigoBarras(p.getCodigoBarras()).isEmpty(), "Ya existe un producto con ese codigo");
        productoDao.guardar(p);
        productoCacheEan13.put(p.getCodigoBarras(), p);
        log.info("Producto registrado: {} - {}", p.getCodigoBarras(), p.getNombre());
    }

    public void registrarEntradaLotePeps(LoteProducto nuevoLote) {
        Preconditions.checkNotNull(nuevoLote);
        SecurityService.validarCodigoEan13(nuevoLote.getCodigoBarras());
        Validate.notBlank(nuevoLote.getNumeroLote(), "Ingrese el numero de lote");
        Preconditions.checkArgument(nuevoLote.getCantidadInicial() > 0, "La cantidad debe ser mayor a 0");
        Preconditions.checkArgument(nuevoLote.getFechaVencimiento().isAfter(fechaReferencia), "No se puede ingresar mercaderia vencida");
        loteDao.guardarLote(nuevoLote);
        log.info("Lote ingresado: {} ({} uds, vence {})", nuevoLote.getNumeroLote(), nuevoLote.getCantidadDisponible(), nuevoLote.getFechaVencimiento());
    }

    public LoteProducto obtenerLotePrioritarioPepsParaVenta(String ean, int cantidad) {
        SecurityService.validarCodigoEan13(ean);
        Preconditions.checkArgument(cantidad > 0, "La cantidad debe ser mayor a 0");
        List<LoteProducto> activos = loteDao.listarLotesActivosOrdenadosPeps(ean).stream()
                .filter(l -> l.calcularEstadoSemaforo(fechaReferencia) != EstadoSemaforoPeps.VENCIDO)
                .collect(Collectors.toList());
        Preconditions.checkState(CollectionUtils.isNotEmpty(activos), "Sin stock vigente para este producto");
        int total = activos.stream().mapToInt(LoteProducto::getCantidadDisponible).sum();
        Preconditions.checkState(total >= cantidad, "Stock insuficiente. Disponible: " + total);
        return activos.get(0);
    }

    public void descontarStockPeps(String ean, int cantidad) {
        List<LoteProducto> vigentes = loteDao.listarLotesActivosOrdenadosPeps(ean).stream()
                .filter(l -> l.calcularEstadoSemaforo(fechaReferencia) != EstadoSemaforoPeps.VENCIDO)
                .collect(Collectors.toList());
        int pendiente = cantidad;
        for (LoteProducto lote : vigentes) {
            if (pendiente <= 0) break;
            int tomar = Math.min(lote.getCantidadDisponible(), pendiente);
            lote.setCantidadDisponible(lote.getCantidadDisponible() - tomar);
            loteDao.actualizarLote(lote);
            pendiente -= tomar;
            log.info("Stock PEPS descontado: lote={} cant={} restante={}", lote.getNumeroLote(), tomar, lote.getCantidadDisponible());
        }
    }

    public MermaInventario registrarBajaPorMerma(String ean, String nroLote, int cant, String motivo, String usuario) {
        SecurityService.validarCodigoEan13(ean);
        Preconditions.checkArgument(StringUtils.isNotBlank(motivo), "Indique el motivo de la merma");
        Preconditions.checkArgument(cant > 0, "La cantidad debe ser mayor a 0");
        LoteProducto lote = loteDao.listarTodosLosLotesOrdenadosPeps().stream()
                .filter(l -> l.getCodigoBarras().equals(ean) && l.getNumeroLote().equals(nroLote))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Lote no encontrado: " + nroLote));
        Preconditions.checkArgument(lote.getCantidadDisponible() >= cant, "La baja supera el stock del lote");
        lote.setCantidadDisponible(lote.getCantidadDisponible() - cant);
        loteDao.actualizarLote(lote);
        double perdida = Math.round(cant * lote.getCostoUnitario() * 100.0) / 100.0;
        MermaInventario m = new MermaInventario(loteDao.listarMermas().size() + 1, ean,
                lote.getNombreProducto(), nroLote, cant, motivo, perdida, usuario, LocalDateTime.now());
        loteDao.registrarMerma(m);
        log.warn("Merma registrada: lote={} cant={} perdida=S/.{}", nroLote, cant, perdida);
        return m;
    }

    public List<Producto> listarCatalogoProductos() { return productoDao.listarProductos(); }
    public ImmutableList<LoteProducto> listarInventarioConSemaforoPeps() { return ImmutableList.copyOf(loteDao.listarTodosLosLotesOrdenadosPeps()); }
    public int obtenerStockTotalVigentes(String ean) {
        return loteDao.listarLotesActivosOrdenadosPeps(ean).stream()
                .filter(l -> l.calcularEstadoSemaforo(fechaReferencia) != EstadoSemaforoPeps.VENCIDO)
                .mapToInt(LoteProducto::getCantidadDisponible).sum();
    }
    public long getTamanoCacheGuava() { return productoCacheEan13.size(); }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
}
