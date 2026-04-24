package co.edu.uniquindio.matmul;

import co.edu.uniquindio.matmul.benchmark.BenchmarkRunner;
import co.edu.uniquindio.matmul.data.ResultsIO;
import co.edu.uniquindio.matmul.report.ReportGenerator;

import java.util.List;

/**
 * Punto de entrada principal.
 *
 * Uso:
 *   java -cp matmul.jar co.edu.uniquindio.matmul.Main
 *
 * Pasos:
 *  1. Genera o carga las matrices de los 2 casos de prueba.
 *  2. Ejecuta los 15 algoritmos y persiste los tiempos en CSV.
 *  3. Genera el reporte HTML con diagramas de barras.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║  Universidad del Quindío – Seguimiento 2         ║");
        System.out.println("║  Multiplicación de Matrices Grandes              ║");
        System.out.println("╚══════════════════════════════════════════════════╝\n");

        // Paso 1 & 2: Benchmark
        BenchmarkRunner.main(new String[0]);

        // Paso 3: Reporte HTML
        System.out.println("\nGenerando reporte HTML...");
        ReportGenerator.main(new String[0]);

        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║  ¡Proceso completado!                            ║");
        System.out.println("║  Abra  data/results/reporte.html  en su          ║");
        System.out.println("║  navegador para ver el diagrama de barras.       ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
    }
}