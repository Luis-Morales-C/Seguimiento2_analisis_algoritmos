package co.edu.uniquindio.matmul.benchmark;

import co.edu.uniquindio.matmul.algorithms.MatrixAlgorithms;
import co.edu.uniquindio.matmul.data.MatrixIO;
import co.edu.uniquindio.matmul.data.ResultsIO;
import co.edu.uniquindio.matmul.data.ResultsIO.BenchmarkResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Ejecuta los 15 algoritmos para 2 casos de prueba y persiste los tiempos.
 *
 * Caso 1: n es un factor de 2n  (e.g. n = 128  →  2n = 256)
 * Caso 2: n es un factor de 2n  (e.g. n = 256  →  2n = 512)
 *
 * Las matrices se generan una sola vez y se reutilizan (persistencia).
 */
public class BenchmarkRunner {

    // Tamaños de los casos de prueba  (n, luego 2n)
    private static final int N_CASO1 = 128;
    private static final int N_CASO2 = 1024;

    // Tamaño de bloque para algoritmos blocked
    private static final int BLOCK_SIZE = 32;

    // Directorio base
    private static final String DATA_DIR    = "data/matrices/";
    private static final String RESULTS_CSV = "data/results/resultados.csv";

    public static void main(String[] args) throws IOException, InterruptedException {
        System.out.println("=== Benchmark: Multiplicación de Matrices Grandes ===\n");

        List<BenchmarkResult> allResults = new ArrayList<>();

        // -------- CASO 1 --------
        System.out.printf(">> Caso 1: matrices %dx%d%n", N_CASO1, N_CASO1);
        long[][] A1 = MatrixIO.loadOrGenerate(N_CASO1, DATA_DIR + "caso1_A.bin");
        long[][] B1 = MatrixIO.loadOrGenerate(N_CASO1, DATA_DIR + "caso1_B.bin");
        MatrixIO.exportToCSV(A1, DATA_DIR + "caso1_A.csv");
        MatrixIO.exportToCSV(B1, DATA_DIR + "caso1_B.csv");
        System.out.println("   ✔  Matrices exportadas → caso1_A.csv, caso1_B.csv");
        allResults.addAll(runAll("Caso1", N_CASO1, A1, B1));

        // -------- CASO 2 --------
        System.out.printf("%n>> Caso 2: matrices %dx%d%n", N_CASO2, N_CASO2);
        long[][] A2 = MatrixIO.loadOrGenerate(N_CASO2, DATA_DIR + "caso2_A.bin");
        long[][] B2 = MatrixIO.loadOrGenerate(N_CASO2, DATA_DIR + "caso2_B.bin");
        MatrixIO.exportToCSV(A2, DATA_DIR + "caso2_A.csv");
        MatrixIO.exportToCSV(B2, DATA_DIR + "caso2_B.csv");
        System.out.println("   ✔  Matrices exportadas → caso2_A.csv, caso2_B.csv");
        allResults.addAll(runAll("Caso2", N_CASO2, A2, B2));

        // -------- PERSISTIR RESULTADOS --------
        ResultsIO.saveResults(allResults, RESULTS_CSV);
        System.out.println("\n✔  Resultados guardados en: " + RESULTS_CSV);

        // -------- RESUMEN EN CONSOLA --------
        printSummary(allResults);
    }

    /** Ejecuta los 15 algoritmos sobre las matrices A y B del caso dado. */
    public static List<BenchmarkResult> runAll(String caseName, int n,
                                               long[][] A, long[][] B)
            throws InterruptedException {
        List<BenchmarkResult> results = new ArrayList<>();

        // 1. NaivOnArray
        results.add(time(caseName, n, "NaivOnArray",
                () -> MatrixAlgorithms.naivOnArray(A, B)));

        // 2. NaivLoopUnrollingTwo
        results.add(time(caseName, n, "NaivLoopUnrollingTwo",
                () -> MatrixAlgorithms.naivLoopUnrollingTwo(A, B)));

        // 3. NaivLoopUnrollingFour
        results.add(time(caseName, n, "NaivLoopUnrollingFour",
                () -> MatrixAlgorithms.naivLoopUnrollingFour(A, B)));

        // 4. WinogradOriginal
        results.add(time(caseName, n, "WinogradOriginal",
                () -> MatrixAlgorithms.winogradOriginal(A, B)));

        // 5. WinogradScaled
        results.add(time(caseName, n, "WinogradScaled",
                () -> MatrixAlgorithms.winogradScaled(A, B)));

        // 6. StrassenNaiv
        results.add(time(caseName, n, "StrassenNaiv",
                () -> MatrixAlgorithms.strassenNaiv(A, B)));

        // 7. StrassenWinograd
        results.add(time(caseName, n, "StrassenWinograd",
                () -> MatrixAlgorithms.strassenWinograd(A, B)));

        // 8. III.3 Sequential Block (Row×Col)
        results.add(time(caseName, n, "III3_SeqBlock_RowCol",
                () -> MatrixAlgorithms.seqBlockRowCol(A, B, BLOCK_SIZE)));

        // 9. III.4 Parallel Block (Row×Col)
        results.add(time(caseName, n, "III4_ParBlock_RowCol",
                () -> MatrixAlgorithms.parallelBlockRowCol(A, B, BLOCK_SIZE)));

        // 10. III.5 Enhanced Parallel Block (Row×Col)
        results.add(timeChecked(caseName, n, "III5_EnhParBlock_RowCol",
                () -> MatrixAlgorithms.enhancedParallelBlockRowCol(A, B, BLOCK_SIZE)));

        // 11. IV.3 Sequential Block (Row×Row)
        results.add(time(caseName, n, "IV3_SeqBlock_RowRow",
                () -> MatrixAlgorithms.seqBlockRowRow(A, B, BLOCK_SIZE)));

        // 12. IV.4 Parallel Block (Row×Row)
        results.add(time(caseName, n, "IV4_ParBlock_RowRow",
                () -> MatrixAlgorithms.parallelBlockRowRow(A, B, BLOCK_SIZE)));

        // 13. IV.5 Enhanced Parallel Block (Row×Row)
        results.add(timeChecked(caseName, n, "IV5_EnhParBlock_RowRow",
                () -> MatrixAlgorithms.enhancedParallelBlockRowRow(A, B, BLOCK_SIZE)));

        // 14. V.3 Sequential Block (Col×Col)
        results.add(time(caseName, n, "V3_SeqBlock_ColCol",
                () -> MatrixAlgorithms.seqBlockColCol(A, B, BLOCK_SIZE)));

        // 15. V.4 Parallel Block (Col×Col)
        results.add(time(caseName, n, "V4_ParBlock_ColCol",
                () -> MatrixAlgorithms.parallelBlockColCol(A, B, BLOCK_SIZE)));

        return results;
    }

    // ------------------------------------------------------------------
    // Helpers de temporización
    // ------------------------------------------------------------------

    @FunctionalInterface
    interface MatrixOp { long[][] run(); }

    @FunctionalInterface
    interface MatrixOpChecked { long[][] run() throws InterruptedException; }

    private static BenchmarkResult time(String cas, int n, String name, MatrixOp op) {
        System.out.print("   " + padRight(name, 28) + " ... ");
        System.out.flush();
        long start = System.nanoTime();
        op.run();
        long elapsed = System.nanoTime() - start;
        System.out.printf("%8.2f ms%n", elapsed / 1_000_000.0);
        return new BenchmarkResult(cas, n, name, elapsed);
    }

    private static BenchmarkResult timeChecked(String cas, int n, String name,
                                               MatrixOpChecked op) throws InterruptedException {
        System.out.print("   " + padRight(name, 28) + " ... ");
        System.out.flush();
        long start = System.nanoTime();
        try { op.run(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw e; }
        long elapsed = System.nanoTime() - start;
        System.out.printf("%8.2f ms%n", elapsed / 1_000_000.0);
        return new BenchmarkResult(cas, n, name, elapsed);
    }

    private static void printSummary(List<BenchmarkResult> results) {
        System.out.println("\n========== RESUMEN ==========");
        System.out.printf("%-30s %12s %12s%n", "Algoritmo", "Caso1 (ms)", "Caso2 (ms)");
        System.out.println("-".repeat(56));
        // Empareja por nombre
        List<String> names = new ArrayList<>();
        for (BenchmarkResult r : results)
            if (!names.contains(r.algorithmName)) names.add(r.algorithmName);
        for (String name : names) {
            double t1 = -1, t2 = -1;
            for (BenchmarkResult r : results) {
                if (!r.algorithmName.equals(name)) continue;
                if ("Caso1".equals(r.caseName)) t1 = r.timeMs;
                else t2 = r.timeMs;
            }
            System.out.printf("%-30s %12.2f %12.2f%n", name, t1, t2);
        }
    }

    private static String padRight(String s, int n) {
        return String.format("%-" + n + "s", s);
    }
}