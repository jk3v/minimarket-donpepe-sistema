package pe.com.donpepe.minimarket.service;

import com.google.common.base.Preconditions;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.*;
import pe.com.donpepe.minimarket.model.*;
import java.io.*;
import java.time.LocalDate;
import java.util.List;

public class ExcelReportExporterService {
    private static final Logger log = LoggerFactory.getLogger(ExcelReportExporterService.class);

    public File exportarReporteConsolidadoExcel(List<LoteProducto> lotes, List<ClienteVecinal> clientes,
                                                LocalDate ref, String rutaDestino) {
        Preconditions.checkNotNull(lotes); Preconditions.checkNotNull(clientes);
        File out = new File(rutaDestino);
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        try (Workbook wb = new XSSFWorkbook()) {
            CellStyle hdr = wb.createCellStyle();
            Font f = wb.createFont(); f.setBold(true); f.setColor(IndexedColors.WHITE.getIndex());
            hdr.setFont(f); hdr.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            hdr.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Sheet s = wb.createSheet("Inventario_PEPS");
            Row r0 = s.createRow(0);
            String[] cols = {"EAN-13", "Producto", "Lote", "Vencimiento", "Dias", "Estado", "Stock", "Costo"};
            for (int i = 0; i < cols.length; i++) { Cell c = r0.createCell(i); c.setCellValue(cols[i]); c.setCellStyle(hdr); }
            int rowIdx = 1;
            for (LoteProducto l : lotes) {
                Row r = s.createRow(rowIdx++);
                r.createCell(0).setCellValue(l.getCodigoBarras());
                r.createCell(1).setCellValue(l.getNombreProducto());
                r.createCell(2).setCellValue(l.getNumeroLote());
                r.createCell(3).setCellValue(l.getFechaVencimiento().toString());
                r.createCell(4).setCellValue(l.getDiasParaVencer(ref));
                r.createCell(5).setCellValue(l.calcularEstadoSemaforo(ref).getEtiqueta());
                r.createCell(6).setCellValue(l.getCantidadDisponible());
                r.createCell(7).setCellValue(l.getCostoUnitario());
            }
            try (FileOutputStream fos = new FileOutputStream(out)) { wb.write(fos); }
            log.info("Reporte Excel exportado: {}", out.getAbsolutePath());
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("Error al exportar Excel", e);
        }
    }
}
