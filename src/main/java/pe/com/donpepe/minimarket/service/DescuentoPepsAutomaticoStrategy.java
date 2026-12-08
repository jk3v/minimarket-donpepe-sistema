package pe.com.donpepe.minimarket.service;
import pe.com.donpepe.minimarket.model.*;
import java.time.LocalDate;
public class DescuentoPepsAutomaticoStrategy implements PoliticaDescuentoStrategy {
    private final LocalDate fechaReferencia;
    public DescuentoPepsAutomaticoStrategy(LocalDate fechaReferencia) { this.fechaReferencia = fechaReferencia; }
    @Override public double calcularDescuentoUnitario(Producto p, LoteProducto l) {
        if (l.getDescuentoPromocional() > 0) return Math.round(p.getPrecioVenta() * l.getDescuentoPromocional() * 100.0) / 100.0;
        if (l.calcularEstadoSemaforo(fechaReferencia) == EstadoSemaforoPeps.ROJO) return Math.round(p.getPrecioVenta() * 0.20 * 100.0) / 100.0;
        return 0.0;
    }
}
