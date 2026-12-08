package pe.com.donpepe.minimarket.service;

import org.slf4j.*;
import java.io.File;
import java.lang.management.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SystemHealthMonitorService {
    private static final Logger log = LoggerFactory.getLogger(SystemHealthMonitorService.class);
    private final InventarioPepsService inventarioService;

    public SystemHealthMonitorService(InventarioPepsService inventarioService) {
        this.inventarioService = inventarioService;
    }

    public Map<String, Object> obtenerMetricasSalud() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long usedMb = heap.getUsed() / (1024 * 1024);
        long maxMb = Math.max(1, heap.getMax() / (1024 * 1024));
        double heapPct = Math.round((usedMb * 10000.0 / maxMb)) / 100.0;
        int hilos = ManagementFactory.getThreadMXBean().getThreadCount();
        long cache = inventarioService != null ? inventarioService.getTamanoCacheGuava() : 0;
        File dir = new File("backups_sqlite");
        int backups = (dir.exists() && dir.listFiles() != null) ? dir.listFiles().length : 0;
        String estado = heapPct >= 85.0 ? "ALERTA" : "OPTIMO";

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        m.put("estado", estado);
        m.put("heapUsadoMB", usedMb);
        m.put("heapMaxMB", maxMb);
        m.put("heapPorcentaje", heapPct);
        m.put("hilosActivos", hilos);
        m.put("entradasCacheGuava", cache);
        m.put("respaldosDisponibles", backups);

        log.info("Monitor JVM [{}]: Heap={}/{} MB ({}%) | Hilos={} | Cache={}", estado, usedMb, maxMb, heapPct, hilos, cache);
        return m;
    }

    public String resumenEstadoBarra() {
        Map<String, Object> m = obtenerMetricasSalud();
        return String.format("Memoria JVM: %s/%s MB (%s%%) | Hilos: %s",
                m.get("heapUsadoMB"), m.get("heapMaxMB"), m.get("heapPorcentaje"), m.get("hilosActivos"));
    }
}
