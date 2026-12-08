package pe.com.donpepe.minimarket;

import org.slf4j.*;
import pe.com.donpepe.minimarket.controller.SistemaMinimarketController;
import pe.com.donpepe.minimarket.view.MinimarketMainFrame;

import javax.swing.*;
import java.awt.*;

public class MainApplication {
    private static final Logger log = LoggerFactory.getLogger(MainApplication.class);

    public static void main(String[] args) {
        log.info("Iniciando Sistema Comercial - Minimarket Don Pepe E.I.R.L.");
        SistemaMinimarketController controller = new SistemaMinimarketController();
        controller.getHealthMonitorService().obtenerMetricasSalud();

        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(() -> {
                try {
                    for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                        if ("Nimbus".equals(info.getName())) {
                            UIManager.setLookAndFeel(info.getClassName());
                            break;
                        }
                    }
                } catch (Exception ignored) {}
                MinimarketMainFrame frame = new MinimarketMainFrame(controller);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                frame.toFront();
            });
        }
    }
}
