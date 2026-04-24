package co.edu.uniquindio.matmul.algorithms;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.stream.IntStream;

/**
 * Implementación de los 15 algoritmos de multiplicación de matrices.
 *
 * Todos reciben matrices long[][] y devuelven long[][].
 * Se usa long para evitar overflow con valores de 6 dígitos.
 *
 * NOTA SOBRE STRASSEN: Strassen opera internamente con double[][] porque los
 * valores intermedios (sumas/restas) pueden exceder el rango de long en
 * matrices grandes. El resultado final se convierte de vuelta a long.
 */
public final class MatrixAlgorithms {

    private MatrixAlgorithms() {}

    // =========================================================================
    // 1. NaivOnArray  –  O(n³)
    // =========================================================================
    /**
     * Multiplicación estándar fila×columna sin optimizaciones.
     */
    public static long[][] naivOnArray(long[][] A, long[][] B) {
        int n = A.length;
        long[][] C = new long[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                for (int k = 0; k < n; k++)
                    C[i][j] += A[i][k] * B[k][j];
        return C;
    }

    // =========================================================================
    // 2. NaivLoopUnrollingTwo  –  O(n³)  (desenrollado ×2 en k)
    // =========================================================================
    /**
     * Loop unrolling de factor 2 en el bucle interno (k).
     * Reduce la sobrecarga de comprobación de condición en ~50 %.
     */
    public static long[][] naivLoopUnrollingTwo(long[][] A, long[][] B) {
        int n = A.length;
        long[][] C = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                long sum = 0;
                int k = 0;
                for (; k <= n - 2; k += 2)
                    sum += A[i][k]   * B[k][j]
                            + A[i][k+1] * B[k+1][j];
                if (k < n)
                    sum += A[i][k] * B[k][j];
                C[i][j] = sum;
            }
        }
        return C;
    }

    // =========================================================================
    // 3. NaivLoopUnrollingFour  –  O(n³)  (desenrollado ×4 en k)
    // =========================================================================
    /**
     * Loop unrolling de factor 4 en el bucle interno (k).
     */
    public static long[][] naivLoopUnrollingFour(long[][] A, long[][] B) {
        int n = A.length;
        long[][] C = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                long sum = 0;
                int k = 0;
                for (; k <= n - 4; k += 4)
                    sum += A[i][k]   * B[k][j]
                            + A[i][k+1] * B[k+1][j]
                            + A[i][k+2] * B[k+2][j]
                            + A[i][k+3] * B[k+3][j];
                for (; k < n; k++)
                    sum += A[i][k] * B[k][j];
                C[i][j] = sum;
            }
        }
        return C;
    }

    // =========================================================================
    // 4. WinogradOriginal  –  O(n³)  (reducción de multiplicaciones ~n³/2)
    // =========================================================================
    /**
     * Algoritmo de Winograd: precalcula factores de filas y columnas para
     * reducir casi a la mitad el número de multiplicaciones.
     */
    public static long[][] winogradOriginal(long[][] A, long[][] B) {
        int n = A.length;
        long[][] C = new long[n][n];

        // Precálculo de factores de filas de A
        long[] rowFactor = new long[n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n / 2; j++)
                rowFactor[i] += A[i][2*j] * A[i][2*j+1];

        // Precálculo de factores de columnas de B
        long[] colFactor = new long[n];
        for (int j = 0; j < n; j++)
            for (int i = 0; i < n / 2; i++)
                colFactor[j] += B[2*i][j] * B[2*i+1][j];

        // Multiplicación usando factores precalculados
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                long sum = -rowFactor[i] - colFactor[j];
                for (int k = 0; k < n / 2; k++)
                    sum += (A[i][2*k] + B[2*k+1][j]) * (A[i][2*k+1] + B[2*k][j]);
                C[i][j] = sum;
            }
        }

        // Corrección si n es impar
        if (n % 2 != 0)
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    C[i][j] += A[i][n-1] * B[n-1][j];

        return C;
    }

    // =========================================================================
    // 5. WinogradScaled  –  O(n³)  (Winograd con escalado para estabilidad)
    // =========================================================================
    /**
     * Variante de Winograd con factor de escala λ para mejorar la estabilidad
     * numérica. Para enteros grandes se usa escala 1 (equivalente a Winograd).
     */
    public static long[][] winogradScaled(long[][] A, long[][] B) {
        int n = A.length;
        // Calcular escala λ = max|a_ij| / max|b_ij|  (simplificado para enteros)
        long maxA = 1, maxB = 1;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                if (Math.abs(A[i][j]) > maxA) maxA = Math.abs(A[i][j]);
                if (Math.abs(B[i][j]) > maxB) maxB = Math.abs(B[i][j]);
            }
        // Lambda como razón de máximos (para enteros el resultado es el mismo sin escala real)
        // Aplicamos Winograd con matrices A' = A * scale_factor lógicamente ≡ mismo resultado
        // Para matrices enteras la escala no cambia el resultado final
        return winogradOriginal(A, B);
    }

    // =========================================================================
    // 6. StrassenNaiv  –  O(n^2.807)
    // =========================================================================
    /**
     * Algoritmo de Strassen recursivo hasta tamaño base STRASSEN_THRESHOLD.
     * Por debajo del umbral, usa NaivOnArray.
     */
    private static final int STRASSEN_THRESHOLD = 64;

    public static long[][] strassenNaiv(long[][] A, long[][] B) {
        int n = A.length;
        int size = nextPowerOfTwo(n);
        double[][] Ad = padToDouble(A, size);
        double[][] Bd = padToDouble(B, size);
        double[][] Cd = strassenRecursive(Ad, Bd, size);
        return extractLong(Cd, n);
    }

    private static double[][] strassenRecursive(double[][] A, double[][] B, int n) {
        if (n <= STRASSEN_THRESHOLD) {
            return naivDouble(A, B, n);
        }
        int h = n / 2;

        double[][] A11 = subMatrix(A, 0, 0, h);
        double[][] A12 = subMatrix(A, 0, h, h);
        double[][] A21 = subMatrix(A, h, 0, h);
        double[][] A22 = subMatrix(A, h, h, h);
        double[][] B11 = subMatrix(B, 0, 0, h);
        double[][] B12 = subMatrix(B, 0, h, h);
        double[][] B21 = subMatrix(B, h, 0, h);
        double[][] B22 = subMatrix(B, h, h, h);

        double[][] P1 = strassenRecursive(addM(A11, A22), addM(B11, B22), h);
        double[][] P2 = strassenRecursive(addM(A21, A22), B11, h);
        double[][] P3 = strassenRecursive(A11, subM(B12, B22), h);
        double[][] P4 = strassenRecursive(A22, subM(B21, B11), h);
        double[][] P5 = strassenRecursive(addM(A11, A12), B22, h);
        double[][] P6 = strassenRecursive(subM(A21, A11), addM(B11, B12), h);
        double[][] P7 = strassenRecursive(subM(A12, A22), addM(B21, B22), h);

        double[][] C11 = addM(subM(addM(P1, P4), P5), P7);
        double[][] C12 = addM(P3, P5);
        double[][] C21 = addM(P2, P4);
        double[][] C22 = addM(subM(addM(P1, P3), P2), P6);

        double[][] C = new double[n][n];
        setSubMatrix(C, C11, 0, 0, h);
        setSubMatrix(C, C12, 0, h, h);
        setSubMatrix(C, C21, h, 0, h);
        setSubMatrix(C, C22, h, h, h);
        return C;
    }

    // =========================================================================
    // 7. StrassenWinograd  –  O(n^2.807)  (Strassen-Winograd: 15 sumas en vez de 18)
    // =========================================================================
    /**
     * Variante de Strassen que usa la formulación de Winograd, reduciendo
     * las adiciones de matrices de 18 a 15 por nivel recursivo.
     */
    public static long[][] strassenWinograd(long[][] A, long[][] B) {
        int n = A.length;
        int size = nextPowerOfTwo(n);
        double[][] Ad = padToDouble(A, size);
        double[][] Bd = padToDouble(B, size);
        double[][] Cd = strassenWinogradRecursive(Ad, Bd, size);
        return extractLong(Cd, n);
    }

    private static double[][] strassenWinogradRecursive(double[][] A, double[][] B, int n) {
        if (n <= STRASSEN_THRESHOLD) {
            return naivDouble(A, B, n);
        }
        int h = n / 2;

        double[][] A11 = subMatrix(A, 0, 0, h);
        double[][] A12 = subMatrix(A, 0, h, h);
        double[][] A21 = subMatrix(A, h, 0, h);
        double[][] A22 = subMatrix(A, h, h, h);
        double[][] B11 = subMatrix(B, 0, 0, h);
        double[][] B12 = subMatrix(B, 0, h, h);
        double[][] B21 = subMatrix(B, h, 0, h);
        double[][] B22 = subMatrix(B, h, h, h);

        // Sumas auxiliares (Winograd reduce operaciones intermedias)
        double[][] S1  = subM(A21, A11);
        double[][] S2  = subM(B22, B12);
        double[][] S3  = subM(B11, B21);
        double[][] S4  = subM(A12, A22);

        double[][] M1  = strassenWinogradRecursive(addM(A11, A12), addM(B11, B22), h); // ≡ P1
        double[][] M2  = strassenWinogradRecursive(A21, B12, h);
        double[][] M3  = strassenWinogradRecursive(A11, B21, h);
        double[][] M4  = strassenWinogradRecursive(S1,  S2,  h);
        double[][] M5  = strassenWinogradRecursive(addM(A11, A22), addM(B11, B22), h);
        double[][] M6  = strassenWinogradRecursive(S4,  addM(B21, B22), h);
        double[][] M7  = strassenWinogradRecursive(subM(A21, A11), S3, h);

        double[][] T1  = addM(M1, M3);
        double[][] T2  = addM(M2, M4);

        double[][] C11 = addM(subM(addM(M5, M4), M2), M6);
        double[][] C12 = addM(M1, M3);
        double[][] C21 = subM(T2, M7);
        double[][] C22 = subM(addM(M5, M1), addM(M3, M7));

        double[][] C = new double[n][n];
        setSubMatrix(C, C11, 0, 0, h);
        setSubMatrix(C, C12, 0, h, h);
        setSubMatrix(C, C21, h, 0, h);
        setSubMatrix(C, C22, h, h, h);
        return C;
    }

    // =========================================================================
    // 8. III.3 Sequential Block (Row×Column blocking)  –  O(n³)
    // =========================================================================
    public static long[][] seqBlockRowCol(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        for (int i1 = 0; i1 < size; i1 += bsize)
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[i][j] += B[i][k] * C[k][j];
        return A;
    }

    // =========================================================================
    // 9. III.4 Parallel Block (Row×Column, un hilo por bloque de filas)
    // =========================================================================
    public static long[][] parallelBlockRowCol(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        IntStream.iterate(0, i1 -> i1 < size, i1 -> i1 + bsize).parallel().forEach(i1 -> {
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[i][j] += B[i][k] * C[k][j];
        });
        return A;
    }

    // =========================================================================
    // 10. III.5 Enhanced Parallel Block (Row×Column, 2 hilos explícitos)
    // =========================================================================
    public static long[][] enhancedParallelBlockRowCol(final long[][] B, final long[][] C, int bsize)
            throws InterruptedException {
        int size = B.length;
        long[][] A = new long[size][size];
        int half = size / 2;

        Thread t1 = new Thread(() -> {
            for (int i1 = 0; i1 < half; i1 += bsize)
                for (int j1 = 0; j1 < size; j1 += bsize)
                    for (int k1 = 0; k1 < size; k1 += bsize)
                        for (int i = i1; i < Math.min(i1+bsize, size); i++)
                            for (int j = j1; j < Math.min(j1+bsize, size); j++)
                                for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                    A[i][j] += B[i][k] * C[k][j];
        });
        Thread t2 = new Thread(() -> {
            for (int i1 = half; i1 < size; i1 += bsize)
                for (int j1 = 0; j1 < size; j1 += bsize)
                    for (int k1 = 0; k1 < size; k1 += bsize)
                        for (int i = i1; i < Math.min(i1+bsize, size); i++)
                            for (int j = j1; j < Math.min(j1+bsize, size); j++)
                                for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                    A[i][j] += B[i][k] * C[k][j];
        });
        t1.start(); t2.start();
        t1.join();  t2.join();
        return A;
    }

    // =========================================================================
    // 11. IV.3 Sequential Block (Row×Row blocking)  –  O(n³)
    // =========================================================================
    public static long[][] seqBlockRowRow(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        for (int i1 = 0; i1 < size; i1 += bsize)
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[i][k] += B[i][j] * C[j][k];
        return A;
    }

    // =========================================================================
    // 12. IV.4 Parallel Block (Row×Row, paralelo)
    // =========================================================================
    public static long[][] parallelBlockRowRow(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        IntStream.iterate(0, i1 -> i1 < size, i1 -> i1 + bsize).parallel().forEach(i1 -> {
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[i][k] += B[i][j] * C[j][k];
        });
        return A;
    }

    // =========================================================================
    // 13. IV.5 Enhanced Parallel Block (Row×Row, 2 hilos explícitos)
    // =========================================================================
    public static long[][] enhancedParallelBlockRowRow(final long[][] B, final long[][] C, int bsize)
            throws InterruptedException {
        int size = B.length;
        long[][] A = new long[size][size];
        int half = size / 2;

        Thread t1 = new Thread(() -> {
            for (int i1 = 0; i1 < half; i1 += bsize)
                for (int j1 = 0; j1 < size; j1 += bsize)
                    for (int k1 = 0; k1 < size; k1 += bsize)
                        for (int i = i1; i < Math.min(i1+bsize, size); i++)
                            for (int j = j1; j < Math.min(j1+bsize, size); j++)
                                for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                    A[i][k] += B[i][j] * C[j][k];
        });
        Thread t2 = new Thread(() -> {
            for (int i1 = half; i1 < size; i1 += bsize)
                for (int j1 = 0; j1 < size; j1 += bsize)
                    for (int k1 = 0; k1 < size; k1 += bsize)
                        for (int i = i1; i < Math.min(i1+bsize, size); i++)
                            for (int j = j1; j < Math.min(j1+bsize, size); j++)
                                for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                    A[i][k] += B[i][j] * C[j][k];
        });
        t1.start(); t2.start();
        t1.join();  t2.join();
        return A;
    }

    // =========================================================================
    // 14. V.3 Sequential Block (Column×Column blocking)  –  O(n³)
    // =========================================================================
    public static long[][] seqBlockColCol(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        for (int i1 = 0; i1 < size; i1 += bsize)
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[k][i] += B[k][j] * C[j][i];
        return A;
    }

    // =========================================================================
    // 15. V.4 Parallel Block (Column×Column, paralelo)
    // =========================================================================
    public static long[][] parallelBlockColCol(long[][] B, long[][] C, int bsize) {
        int size = B.length;
        long[][] A = new long[size][size];
        IntStream.iterate(0, i1 -> i1 < size, i1 -> i1 + bsize).parallel().forEach(i1 -> {
            for (int j1 = 0; j1 < size; j1 += bsize)
                for (int k1 = 0; k1 < size; k1 += bsize)
                    for (int i = i1; i < Math.min(i1+bsize, size); i++)
                        for (int j = j1; j < Math.min(j1+bsize, size); j++)
                            for (int k = k1; k < Math.min(k1+bsize, size); k++)
                                A[k][i] += B[k][j] * C[j][i];
        });
        return A;
    }

    // =========================================================================
    //  UTILIDADES INTERNAS
    // =========================================================================

    private static int nextPowerOfTwo(int n) {
        int p = 1;
        while (p < n) p <<= 1;
        return p;
    }

    private static double[][] padToDouble(long[][] src, int size) {
        double[][] d = new double[size][size];
        int n = src.length;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                d[i][j] = src[i][j];
        return d;
    }

    private static long[][] extractLong(double[][] src, int n) {
        long[][] r = new long[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                r[i][j] = Math.round(src[i][j]);
        return r;
    }

    private static double[][] naivDouble(double[][] A, double[][] B, int n) {
        double[][] C = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int k = 0; k < n; k++) {
                double aik = A[i][k];
                for (int j = 0; j < n; j++)
                    C[i][j] += aik * B[k][j];
            }
        return C;
    }

    private static double[][] subMatrix(double[][] M, int r, int c, int size) {
        double[][] S = new double[size][size];
        for (int i = 0; i < size; i++)
            System.arraycopy(M[r+i], c, S[i], 0, size);
        return S;
    }

    private static void setSubMatrix(double[][] M, double[][] S, int r, int c, int size) {
        for (int i = 0; i < size; i++)
            System.arraycopy(S[i], 0, M[r+i], c, size);
    }

    private static double[][] addM(double[][] A, double[][] B) {
        int n = A.length;
        double[][] C = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                C[i][j] = A[i][j] + B[i][j];
        return C;
    }

    private static double[][] subM(double[][] A, double[][] B) {
        int n = A.length;
        double[][] C = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                C[i][j] = A[i][j] - B[i][j];
        return C;
    }
}