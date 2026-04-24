package co.edu.uniquindio.matmul.data;

import java.io.*;
import java.util.Random;

/**
 * Genera, guarda y carga matrices de forma persistente.
 * Los valores tienen mínimo 6 dígitos (100000 a 999999).
 */
public class MatrixIO {

    private static final int MIN_VALUE = 100000;
    private static final int MAX_VALUE = 999999;

    /** Genera una matriz n×n con valores de 6 dígitos y la persiste en disco. */
    public static long[][] generateAndSave(int n, String filePath) throws IOException {
        long[][] matrix = generate(n);
        save(matrix, filePath);
        return matrix;
    }

    /** Genera una matriz n×n con valores de mínimo 6 dígitos. */
    public static long[][] generate(int n) {
        Random rnd = new Random(42 + n); // seed fija para reproducibilidad
        long[][] m = new long[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                m[i][j] = MIN_VALUE + (long)(rnd.nextInt(MAX_VALUE - MIN_VALUE + 1));
        return m;
    }

    /** Guarda una matriz en formato CSV binario (DataOutputStream). */
    public static void save(long[][] matrix, String filePath) throws IOException {
        File f = new File(filePath);
        f.getParentFile().mkdirs();
        try (DataOutputStream dos = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(f)))) {
            int n = matrix.length;
            dos.writeInt(n);
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    dos.writeLong(matrix[i][j]);
        }
    }

    /** Carga una matriz desde disco si existe; si no, la genera y la guarda. */
    public static long[][] loadOrGenerate(int n, String filePath) throws IOException {
        File f = new File(filePath);
        if (f.exists()) {
            return load(filePath);
        }
        return generateAndSave(n, filePath);
    }

    /** Lee una matriz previamente guardada. */
    public static long[][] load(String filePath) throws IOException {
        try (DataInputStream dis = new DataInputStream(
                new BufferedInputStream(new FileInputStream(filePath)))) {
            int n = dis.readInt();
            long[][] m = new long[n][n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    m[i][j] = dis.readLong();
            return m;
        }
    }

    /** Imprime las primeras filas/columnas de una matriz (para debug). */
    public static void printPreview(long[][] m, int rows, int cols) {
        int r = Math.min(rows, m.length);
        int c = Math.min(cols, m[0].length);
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < c; j++)
                System.out.printf("%8d ", m[i][j]);
            System.out.println("...");
        }
        System.out.println("...");
    }

    /**
     * Exporta la matriz completa a un archivo CSV legible en Excel.
     * - Primera fila: encabezado  fila,col_0,col_1,...,col_(n-1)
     * - Filas siguientes: fila_0,val,val,...  / fila_1,... / etc.
     *
     * @param matrix   la matriz a exportar
     * @param filePath ruta destino (ej. "data/matrices/caso1_A.csv")
     */
    public static void exportToCSV(long[][] matrix, String filePath) throws IOException {
        File f = new File(filePath);
        f.getParentFile().mkdirs();
        int n = matrix.length;
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(f)))) {
            // encabezado
            StringBuilder header = new StringBuilder("fila");
            for (int j = 0; j < n; j++) header.append(",col_").append(j);
            pw.println(header);
            // datos
            for (int i = 0; i < n; i++) {
                StringBuilder sb = new StringBuilder("fila_").append(i);
                for (int j = 0; j < n; j++) sb.append(',').append(matrix[i][j]);
                pw.println(sb);
            }
        }
    }
}