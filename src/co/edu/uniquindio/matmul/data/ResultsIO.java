package co.edu.uniquindio.matmul.data;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Persiste y carga los tiempos de ejecucion en formato CSV.
 *
 * CORRECCION: se usa Locale.US en printf para garantizar punto decimal (.)
 * independientemente del locale del sistema operativo (Colombia usa coma).
 */
public class ResultsIO {

    private static final String HEADER =
            "Timestamp,Caso,N,Algoritmo,TiempoMs,TiempoNs";

    public static void saveResults(List<BenchmarkResult> results, String filePath) throws IOException {
        File f = new File(filePath);
        f.getParentFile().mkdirs();
        boolean exists = f.exists();
        try (PrintWriter pw = new PrintWriter(new FileWriter(f, true))) {
            if (!exists) pw.println(HEADER);
            String ts = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            for (BenchmarkResult r : results)
                pw.printf(Locale.US, "%s,%s,%d,%s,%.4f,%d%n",
                        ts, r.caseName, r.n, r.algorithmName, r.timeMs, r.timeNs);
        }
    }

    /** Carga todos los resultados historicos.
     *  Soporta CSV nuevo (punto decimal) y CSV legado (coma decimal).
     *  Formato nuevo (6 cols): ts,caso,n,algo,49.7117,49711700
     *  Formato legado (7 cols): ts,caso,n,algo,49,7117,49711700
     */
    public static List<BenchmarkResult> loadResults(String filePath) throws IOException {
        List<BenchmarkResult> list = new ArrayList<>();
        Path p = Paths.get(filePath);
        if (!Files.exists(p)) return list;
        List<String> lines = Files.readAllLines(p);
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            // split sin limite para detectar numero de columnas
            String[] parts = line.split(",");
            if (parts.length < 6) continue;
            BenchmarkResult r = new BenchmarkResult();
            r.timestamp     = parts[0];
            r.caseName      = parts[1];
            r.n             = Integer.parseInt(parts[2].trim());
            r.algorithmName = parts[3];
            if (parts.length == 7) {
                // CSV legado: "49,7117,49711700" -> timeMs=49.7117
                r.timeMs = Double.parseDouble(parts[4].trim() + "." + parts[5].trim());
                r.timeNs = Long.parseLong(parts[6].trim());
            } else {
                // CSV nuevo: "49.7117,49711700"
                r.timeMs = Double.parseDouble(parts[4].trim());
                r.timeNs = Long.parseLong(parts[5].trim());
            }
            list.add(r);
        }
        return list;
    }

    /** Carga solo la ULTIMA ejecucion (ultimo timestamp). */
    public static List<BenchmarkResult> loadLastRun(String filePath) throws IOException {
        List<BenchmarkResult> all = loadResults(filePath);
        if (all.isEmpty()) return all;
        String lastTs = all.get(all.size() - 1).timestamp;
        int startIdx = 0;
        for (int i = all.size() - 1; i >= 0; i--) {
            if (!all.get(i).timestamp.equals(lastTs)) { startIdx = i + 1; break; }
        }
        return new ArrayList<>(all.subList(startIdx, all.size()));
    }

    /** Calcula el promedio por (caso, algoritmo) sobre todos los runs. */
    public static List<BenchmarkResult> averageAllRuns(String filePath) throws IOException {
        List<BenchmarkResult> all = loadResults(filePath);
        if (all.isEmpty()) return all;
        Map<String, List<Double>> groups = new LinkedHashMap<>();
        Map<String, BenchmarkResult> meta = new LinkedHashMap<>();
        for (BenchmarkResult r : all) {
            String key = r.caseName + "|" + r.algorithmName;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(r.timeMs);
            meta.putIfAbsent(key, r);
        }
        List<BenchmarkResult> averaged = new ArrayList<>();
        for (Map.Entry<String, List<Double>> e : groups.entrySet()) {
            BenchmarkResult proto = meta.get(e.getKey());
            double avg = e.getValue().stream().mapToDouble(d -> d).average().orElse(0);
            BenchmarkResult r = new BenchmarkResult();
            r.timestamp     = "promedio (" + e.getValue().size() + " runs)";
            r.caseName      = proto.caseName;
            r.n             = proto.n;
            r.algorithmName = proto.algorithmName;
            r.timeMs        = avg;
            r.timeNs        = (long)(avg * 1_000_000);
            averaged.add(r);
        }
        return averaged;
    }

    public static class BenchmarkResult {
        public String timestamp;
        public String caseName;
        public int    n;
        public String algorithmName;
        public double timeMs;
        public long   timeNs;

        public BenchmarkResult() {}
        public BenchmarkResult(String caseName, int n, String algo, long ns) {
            this.timestamp     = "";
            this.caseName      = caseName;
            this.n             = n;
            this.algorithmName = algo;
            this.timeNs        = ns;
            this.timeMs        = ns / 1_000_000.0;
        }
    }
}