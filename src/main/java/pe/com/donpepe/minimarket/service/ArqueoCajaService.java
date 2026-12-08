package pe.com.donpepe.minimarket.service;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.*;
import pe.com.donpepe.minimarket.dao.TurnoCajaDao;
import pe.com.donpepe.minimarket.model.TurnoCaja;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ArqueoCajaService {
    private static final Logger log = LoggerFactory.getLogger(ArqueoCajaService.class);
    private static final double TOLERANCIA_SOLES = 2.00;
    private final TurnoCajaDao turnoDao;

    public ArqueoCajaService(TurnoCajaDao turnoDao) { this.turnoDao = Preconditions.checkNotNull(turnoDao); }

    public TurnoCaja abrirTurnoCaja(String cajero, double fondo) {
        Preconditions.checkArgument(StringUtils.isNotBlank(cajero) && fondo >= 0, "Datos de apertura invalidos");
        Preconditions.checkState(turnoDao.obtenerTurnoAbierto().isEmpty(), "Ya existe un turno de caja abierto");
        TurnoCaja t = turnoDao.abrirTurno(cajero, fondo);
        log.info("Turno #{} abierto por {} con fondo S/. {}", t.getId(), cajero, fondo);
        return t;
    }

    public Optional<TurnoCaja> obtenerTurnoActivo() { return turnoDao.obtenerTurnoAbierto(); }

    public TurnoCaja ejecutarArqueoYCierreTurno(double efectivoReal, String justificacion) {
        TurnoCaja t = turnoDao.obtenerTurnoAbierto().orElseThrow(() -> new IllegalStateException("No hay un turno abierto para cerrar."));
        Preconditions.checkArgument(efectivoReal >= 0, "El efectivo contado no puede ser negativo.");
        double diff = Math.round((efectivoReal - t.getEfectivoEsperadoEnCaja()) * 100.0) / 100.0;
        if (Math.abs(diff) > TOLERANCIA_SOLES && StringUtils.isBlank(justificacion)) {
            log.warn("Descuadre de S/. {} sin justificacion", diff);
            throw new IllegalArgumentException("Existe un descuadre de S/. " + String.format("%.2f", diff) + " (mayor a S/. 2.00). Ingrese una justificacion.");
        }
        t.setEfectivoContadoReal(efectivoReal);
        t.setDiferenciaArqueo(diff);
        t.setJustificacionDescuadre(StringUtils.defaultIfBlank(justificacion, "Cuadre conforme"));
        t.setFechaCierre(LocalDateTime.now());
        t.setAbierto(false);
        turnoDao.actualizarTurno(t);
        String backup = turnoDao.generarRespaldoBaseDatosLocal();
        log.info("Turno #{} cerrado. Diferencia=S/.{} Backup={}", t.getId(), diff, backup);
        return t;
    }

    public String generarInformeZTermico(TurnoCaja t) {
        return "========================================\n" +
               "       INFORME Z - CIERRE DE CAJA       \n" +
               "     MINIMARKET DON PEPE E.I.R.L.       \n" +
               "========================================\n" +
               "TURNO #" + t.getId() + "  |  CAJERO: " + t.getCajeroUsername() + "\n" +
               "APERTURA: " + t.getFechaApertura().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "\n" +
               (t.getFechaCierre() != null ? "CIERRE:   " + t.getFechaCierre().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "\n" : "ESTADO:   EN CURSO\n") +
               "----------------------------------------\n" +
               String.format("FONDO INICIAL:             S/. %8.2f\n", t.getFondoInicial()) +
               String.format("VENTAS EN EFECTIVO:        S/. %8.2f\n", t.getTotalEfectivoVentas()) +
               String.format("ABONOS EN EFECTIVO:        S/. %8.2f\n", t.getTotalAmortizacionesEfectivo()) +
               "----------------------------------------\n" +
               String.format("EFECTIVO ESPERADO:         S/. %8.2f\n", t.getEfectivoEsperadoEnCaja()) +
               String.format("EFECTIVO CONTADO:          S/. %8.2f\n", t.getEfectivoContadoReal()) +
               String.format("DIFERENCIA:                S/. %+8.2f\n", t.getDiferenciaArqueo()) +
               "----------------------------------------\n" +
               String.format("YAPE / PLIN:               S/. %8.2f\n", t.getTotalYapePlin()) +
               String.format("TARJETA POS:               S/. %8.2f\n", t.getTotalTarjeta()) +
               String.format("VENTAS AL FIADO:           S/. %8.2f\n", t.getTotalCreditoFiado()) +
               "----------------------------------------\n" +
               "OBS: " + StringUtils.defaultString(t.getJustificacionDescuadre(), "-") + "\n" +
               "RESPALDO LOCAL: " + (t.isAbierto() ? "Pendiente de cierre" : "Generado (.db.zip)") + "\n" +
               "========================================\n";
    }
}
