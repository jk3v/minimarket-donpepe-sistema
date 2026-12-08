# Sistema Comercial — Minimarket Don Pepe E.I.R.L.

Aplicacion de escritorio en Java 17 para gestion de ventas (POS), control de inventario por lotes (PEPS), creditos vecinales y arqueo de caja.

## Como ejecutar la demo (Windows / Linux)
- **Abrir la aplicacion:** Doble clic en `iniciar_demo.bat` (o `java -jar Minimarket_DonPepe_GUI.jar`).
- **Ejecutar pruebas unitarias (JUnit 5):** Doble clic en `ejecutar_pruebas.bat` (o `mvn test`).
- **Cuentas de prueba:** `admin` / `Admin2026!`, `cajero_ana` / `Caja2026!`, `almacen_luis` / `Almacen2026!`.

## Estructura del proyecto
- `model`, `view`, `controller`, `dao`, `service`, `security` (MVC + DAO + SOLID)
- `pom.xml` (Google Guava, Apache POI, Apache Commons, Logback, SQLite JDBC, JUnit 5)
- `scripts_mantenimiento/` (scripts de respaldo programado para Windows y Linux)
