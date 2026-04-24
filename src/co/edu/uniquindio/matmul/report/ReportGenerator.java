package co.edu.uniquindio.matmul.report;

import co.edu.uniquindio.matmul.data.ResultsIO;
import co.edu.uniquindio.matmul.data.ResultsIO.BenchmarkResult;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Genera un reporte HTML con diagramas de barras (Chart.js).
 * Muestra el PROMEDIO de todos los runs registrados en el CSV.
 * Cada gráfico de caso está ordenado de mayor a menor tiempo (más lento → más rápido).
 * Cumple el Requerimiento 2 del enunciado.
 */
public class ReportGenerator {

    private static final String RESULTS_CSV = "data/results/resultados.csv";
    private static final String REPORT_HTML = "data/results/reporte.html";

    public static void main(String[] args) throws IOException {
        List<BenchmarkResult> results = ResultsIO.averageAllRuns(RESULTS_CSV);
        if (results.isEmpty()) {
            System.err.println("No se encontraron resultados. Ejecute BenchmarkRunner primero.");
            return;
        }
        generateHtml(results, REPORT_HTML);
        System.out.println("Reporte generado: " + REPORT_HTML);
    }

    public static void generateHtml(List<BenchmarkResult> results, String path) throws IOException {

        // Agrupar por caso
        Map<String, List<BenchmarkResult>> byCaso = new LinkedHashMap<>();
        for (BenchmarkResult r : results)
            byCaso.computeIfAbsent(r.caseName, k -> new ArrayList<>()).add(r);

        // Ordenar CADA caso de mayor a menor tiempo (más lento primero = barra más larga a la izquierda)
        for (List<BenchmarkResult> list : byCaso.values())
            list.sort((a, b) -> Double.compare(b.timeMs, a.timeMs));

        // Para el gráfico comparativo: orden global mayor→menor por suma de tiempos de todos los casos
        Map<String, Double> sumByAlgo = new LinkedHashMap<>();
        for (BenchmarkResult r : results)
            sumByAlgo.merge(r.algorithmName, r.timeMs, Double::sum);
        List<String> algosComp = new ArrayList<>(sumByAlgo.keySet());
        algosComp.sort((a, b) -> Double.compare(sumByAlgo.get(b), sumByAlgo.get(a)));

        // Etiquetas cortas para los gráficos
        Map<String, String> shortLabel = new LinkedHashMap<>();
        shortLabel.put("NaivOnArray",               "1. NaivOnArray");
        shortLabel.put("NaivLoopUnrollingTwo",      "2. NaivLoopUnrollingTwo");
        shortLabel.put("NaivLoopUnrollingFour",     "3. NaivLoopUnrollingFour");
        shortLabel.put("WinogradOriginal",          "4. WinogradOriginal");
        shortLabel.put("WinogradScaled",            "5. WinogradScaled");
        shortLabel.put("StrassenNaiv",              "6. StrassenNaiv");
        shortLabel.put("StrassenWinograd",          "7. StrassenWinograd");
        shortLabel.put("III3_SeqBlock_RowCol",      "8. III.3 Sequential block RC");
        shortLabel.put("III4_ParBlock_RowCol",      "9. III.4 Parallel Block RC");
        shortLabel.put("III5_EnhParBlock_RowCol",   "10. III.5 Enhanced Parallel Block RC");
        shortLabel.put("IV3_SeqBlock_RowRow",       "11. IV.3 Sequential block RR");
        shortLabel.put("IV4_ParBlock_RowRow",       "12. IV.4 Parallel Block RR");
        shortLabel.put("IV5_EnhParBlock_RowRow",    "13. IV.5 Enhanced Parallel Block RR");
        shortLabel.put("V3_SeqBlock_ColCol",        "14. V.3 Sequential block CC");
        shortLabel.put("V4_ParBlock_ColCol",        "15. V.4 Parallel Block CC");

        StringBuilder sb = new StringBuilder();

        // ── HEAD ──────────────────────────────────────────────────────────────
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang=\"es\">\n<head>\n");
        sb.append("<meta charset=\"UTF-8\">\n");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        sb.append("<title>Multiplicaci\u00f3n de Matrices Grandes \u2013 Resultados</title>\n");
        sb.append("<script src=\"https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js\"></script>\n");
        sb.append("<style>\n");
        sb.append("  * { box-sizing: border-box; margin: 0; padding: 0; }\n");
        sb.append("  body { font-family: 'Segoe UI', Arial, sans-serif; background: #f0f2f5; color: #222; }\n");
        sb.append("  header { background: #002855; color: white; padding: 22px 40px; }\n");
        sb.append("  header h1 { font-size: 1.5rem; margin-bottom: 4px; }\n");
        sb.append("  header p  { font-size: 0.9rem; opacity: 0.8; }\n");
        sb.append("  .container { max-width: 1150px; margin: 28px auto; padding: 0 20px; }\n");
        sb.append("  .card { background: white; border-radius: 10px;\n");
        sb.append("          box-shadow: 0 2px 10px rgba(0,0,0,.09);\n");
        sb.append("          padding: 26px; margin-bottom: 28px; }\n");
        sb.append("  .card h2 { font-size: 1.1rem; color: #002855; margin-bottom: 6px;\n");
        sb.append("             border-bottom: 2px solid #002855; padding-bottom: 8px; }\n");
        sb.append("  .note { font-size:.82rem; color:#666; margin-bottom:14px; font-style:italic; }\n");
        sb.append("  .chart-wrap { position: relative; height: 400px; }\n");
        sb.append("  table { width: 100%; border-collapse: collapse; margin-top: 18px; font-size: 0.88rem; }\n");
        sb.append("  th { background: #002855; color: white; padding: 9px 12px; text-align: left; }\n");
        sb.append("  td { padding: 8px 12px; border-bottom: 1px solid #e8e8e8; }\n");
        sb.append("  tr:nth-child(even) td { background: #f7f8fb; }\n");
        sb.append("  tr:hover td { background: #eaf1fb; }\n");
        sb.append("  .badge { display:inline-block; padding:2px 9px; border-radius:12px;\n");
        sb.append("           font-size:.76rem; font-weight:600; }\n");
        sb.append("  .fast  { background:#d4edda; color:#155724; }\n");
        sb.append("  .slow  { background:#f8d7da; color:#721c24; }\n");
        sb.append("  .comp  { background:#dde8f5; color:#002855; }\n");
        sb.append("  footer { text-align:center; padding:18px; font-size:.8rem; color:#999; }\n");
        sb.append("</style>\n</head>\n<body>\n");
        sb.append("<header>\n");
        sb.append("  <h1>Multiplicaci\u00f3n de Matrices Grandes</h1>\n");
        sb.append("  <p>Universidad del Quind\u00edo \u2013 Ingenier\u00eda de Sistemas y Computaci\u00f3n | Seguimiento 2</p>\n");
        sb.append("</header>\n<div class=\"container\">\n");

        // ── GRÁFICO + TABLA POR CASO ──────────────────────────────────────────
        // rList ya está ordenado de mayor a menor tiempo para cada caso
        for (Map.Entry<String, List<BenchmarkResult>> entry : byCaso.entrySet()) {
            String caso  = entry.getKey();
            List<BenchmarkResult> rList = entry.getValue();
            int n = rList.isEmpty() ? 0 : rList.get(0).n;
            int runs = rList.isEmpty() ? 0 :
                    (int) Math.round(Double.parseDouble(
                            rList.get(0).timestamp.replaceAll("[^0-9]", "")));

            double minT = rList.stream().mapToDouble(r -> r.timeMs).min().orElse(0);
            double maxT = rList.stream().mapToDouble(r -> r.timeMs).max().orElse(0);

            sb.append("<div class=\"card\">\n");
            sb.append("<h2>").append(caso).append(" \u2014 Matrices ").append(n)
                    .append("\u00d7").append(n).append("</h2>\n");
            sb.append("<p class=\"note\">Ordenado de mayor a menor tiempo. Promedio de ")
                    .append(runs).append(" ejecuci\u00f3n(es). ")
                    .append("Colores: \ud83d\udfe5 m\u00e1s lento \u2192 \ud83d\udfe8 \u2192 \ud83d\udfe9 m\u00e1s r\u00e1pido.</p>\n");
            sb.append("<div class=\"chart-wrap\"><canvas id=\"chart_").append(caso).append("\"></canvas></div>\n");

            // Tabla en el mismo orden (mayor→menor)
            sb.append("<table><thead><tr><th>Rank</th><th>Algoritmo</th>")
                    .append("<th>Tiempo prom. (ms)</th><th></th></tr></thead><tbody>\n");
            for (int i = 0; i < rList.size(); i++) {
                BenchmarkResult r = rList.get(i);
                String badge = "";
                if (r.timeMs == minT) badge = "<span class=\"badge fast\">\u2713 m\u00e1s r\u00e1pido</span>";
                else if (r.timeMs == maxT) badge = "<span class=\"badge slow\">\u2717 m\u00e1s lento</span>";
                sb.append(String.format(Locale.US,
                        "<tr><td>%d</td><td>%s</td><td>%.2f</td><td>%s</td></tr>%n",
                        i + 1, r.algorithmName, r.timeMs, badge));
            }
            sb.append("</tbody></table>\n</div>\n");
        }

        // ── GRÁFICO COMPARATIVO ───────────────────────────────────────────────
        sb.append("<div class=\"card\">\n");
        sb.append("<h2>Comparativa general \u2013 Caso 1 vs Caso 2 (promedios)</h2>\n");
        sb.append("<p class=\"note\">Ordenado de mayor a menor por suma de tiempos de ambos casos.</p>\n");
        sb.append("<div class=\"chart-wrap\"><canvas id=\"chartComp\"></canvas></div>\n</div>\n");

        // ── TABLA COMPLEJIDADES ───────────────────────────────────────────────
        sb.append("<div class=\"card\">\n<h2>\u00d3rdenes de Complejidad</h2>\n");
        sb.append("<table>\n<thead><tr><th>#</th><th>Algoritmo</th><th>Complejidad</th><th>Descripci\u00f3n</th></tr></thead>\n<tbody>\n");
        sb.append("<tr><td>1</td><td>NaivOnArray</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Triple bucle est\u00e1ndar fila\u00d7columna</td></tr>\n");
        sb.append("<tr><td>2</td><td>NaivLoopUnrollingTwo</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Desenrollado \u00d72 en bucle interno</td></tr>\n");
        sb.append("<tr><td>3</td><td>NaivLoopUnrollingFour</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Desenrollado \u00d74 en bucle interno</td></tr>\n");
        sb.append("<tr><td>4</td><td>WinogradOriginal</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Prec\u00e1lculo de factores, ~n\u00b3/2 multiplicaciones</td></tr>\n");
        sb.append("<tr><td>5</td><td>WinogradScaled</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Winograd con factor de escala num\u00e9rica</td></tr>\n");
        sb.append("<tr><td>6</td><td>StrassenNaiv</td><td><span class=\"badge comp\">O(n^2.807)</span></td><td>Divide y vencer\u00e1s, 7 productos recursivos</td></tr>\n");
        sb.append("<tr><td>7</td><td>StrassenWinograd</td><td><span class=\"badge comp\">O(n^2.807)</span></td><td>Strassen optimizado: 15 sumas en vez de 18</td></tr>\n");
        sb.append("<tr><td>8</td><td>III.3 Seq Block Row\u00d7Col</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Bloques secuenciales, mejor localidad de cach\u00e9</td></tr>\n");
        sb.append("<tr><td>9</td><td>III.4 Par Block Row\u00d7Col</td><td><span class=\"badge comp\">O(n\u00b3/p)</span></td><td>Bloques paralelos con p hilos (ForkJoin)</td></tr>\n");
        sb.append("<tr><td>10</td><td>III.5 Enh Par Block Row\u00d7Col</td><td><span class=\"badge comp\">O(n\u00b3/p)</span></td><td>2 hilos expl\u00edcitos, mitad de filas cada uno</td></tr>\n");
        sb.append("<tr><td>11</td><td>IV.3 Seq Block Row\u00d7Row</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Bloques secuenciales, acceso fila\u00d7fila</td></tr>\n");
        sb.append("<tr><td>12</td><td>IV.4 Par Block Row\u00d7Row</td><td><span class=\"badge comp\">O(n\u00b3/p)</span></td><td>Bloques paralelos, acceso fila\u00d7fila</td></tr>\n");
        sb.append("<tr><td>13</td><td>IV.5 Enh Par Block Row\u00d7Row</td><td><span class=\"badge comp\">O(n\u00b3/p)</span></td><td>2 hilos expl\u00edcitos, acceso fila\u00d7fila</td></tr>\n");
        sb.append("<tr><td>14</td><td>V.3 Seq Block Col\u00d7Col</td><td><span class=\"badge comp\">O(n\u00b3)</span></td><td>Bloques secuenciales, acceso columna\u00d7columna</td></tr>\n");
        sb.append("<tr><td>15</td><td>V.4 Par Block Col\u00d7Col</td><td><span class=\"badge comp\">O(n\u00b3/p)</span></td><td>Bloques paralelos, acceso columna\u00d7columna</td></tr>\n");
        sb.append("</tbody></table>\n</div>\n");

        // ── SCRIPTS CHART.JS ──────────────────────────────────────────────────
        sb.append("<script>\n");

        // Función de color degradado rojo→verde según posición (0=más lento, N-1=más rápido)
        sb.append("function rankColor(rank, total) {\n");
        sb.append("  const ratio = rank / (total - 1);\n");
        sb.append("  const r = Math.round(210 - ratio * 170);\n");
        sb.append("  const g = Math.round(40  + ratio * 170);\n");
        sb.append("  return 'rgba(' + r + ',' + g + ',60,0.85)';\n");
        sb.append("}\n\n");

        // Chart por caso — etiquetas y datos en el orden ordenado (mayor→menor)
        for (Map.Entry<String, List<BenchmarkResult>> entry : byCaso.entrySet()) {
            String caso  = entry.getKey();
            List<BenchmarkResult> rList = entry.getValue(); // ya ordenado mayor→menor
            int total = rList.size();

            sb.append("new Chart(document.getElementById('chart_").append(caso).append("'), {\n");
            sb.append("  type: 'bar',\n  data: {\n");

            sb.append("    labels: [");
            for (int i = 0; i < total; i++) {
                String lbl = shortLabel.getOrDefault(rList.get(i).algorithmName,
                        rList.get(i).algorithmName);
                sb.append("'").append(lbl).append("'");
                if (i < total - 1) sb.append(", ");
            }
            sb.append("],\n");

            sb.append("    datasets: [{ label: 'Tiempo promedio (ms)',\n      data: [");
            for (int i = 0; i < total; i++) {
                sb.append(String.format(Locale.US, "%.2f", rList.get(i).timeMs));
                if (i < total - 1) sb.append(", ");
            }
            sb.append("],\n");

            // índice 0 = más lento (rojo), índice total-1 = más rápido (verde)
            sb.append("      backgroundColor: Array.from({length:").append(total)
                    .append("}, (_,i) => rankColor(i, ").append(total).append(")),\n");
            sb.append("      borderWidth: 0 }]\n  },\n");
            sb.append("  options: { responsive:true, maintainAspectRatio:false,\n");
            sb.append("    plugins: { legend:{display:false},\n");
            sb.append("      title:{display:true, text:'").append(caso)
                    .append(" \u2013 Tiempo promedio por algoritmo (mayor a menor)', font:{size:13}} },\n");
            sb.append("    scales: {\n");
            sb.append("      y:{ title:{display:true, text:'ms'}, beginAtZero:true },\n");
            sb.append("      x:{ ticks:{maxRotation:42, minRotation:30} } } }\n});\n\n");
        }

        // Chart comparativo — orden global mayor→menor
        List<String> casos = new ArrayList<>(byCaso.keySet());
        sb.append("new Chart(document.getElementById('chartComp'), {\n");
        sb.append("  type: 'bar',\n  data: {\n");
        sb.append("    labels: [");
        for (int i = 0; i < algosComp.size(); i++) {
            String lbl = shortLabel.getOrDefault(algosComp.get(i), algosComp.get(i));
            sb.append("'").append(lbl).append("'");
            if (i < algosComp.size() - 1) sb.append(", ");
        }
        sb.append("],\n    datasets: [\n");
        String[] compColors = {"#002855", "#e05c00"};
        for (int ci = 0; ci < casos.size(); ci++) {
            String caso = casos.get(ci);
            Map<String, Double> map = new LinkedHashMap<>();
            for (BenchmarkResult r : byCaso.get(caso)) map.put(r.algorithmName, r.timeMs);
            sb.append("      { label: '").append(caso)
                    .append("', backgroundColor: '").append(compColors[ci % 2])
                    .append("80', borderColor: '").append(compColors[ci % 2])
                    .append("', borderWidth:1, data: [");
            for (int i = 0; i < algosComp.size(); i++) {
                sb.append(String.format(Locale.US, "%.2f", map.getOrDefault(algosComp.get(i), 0.0)));
                if (i < algosComp.size() - 1) sb.append(", ");
            }
            sb.append("] }");
            if (ci < casos.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("    ]\n  },\n");
        sb.append("  options: { responsive:true, maintainAspectRatio:false,\n");
        sb.append("    plugins: { legend:{position:'top'},\n");
        sb.append("      title:{display:true, text:'Comparativa Caso 1 vs Caso 2 (mayor a menor por suma)', font:{size:13}} },\n");
        sb.append("    scales: { y:{title:{display:true,text:'ms'}, beginAtZero:true},\n");
        sb.append("              x:{ticks:{maxRotation:40,minRotation:30}} } }\n});\n");

        sb.append("</script>\n");
        sb.append("<footer>Universidad del Quind\u00edo \u2013 Ingenier\u00eda de Sistemas y Computaci\u00f3n</footer>\n");
        sb.append("</div></body></html>\n");

        File f = new File(path);
        f.getParentFile().mkdirs();
        Files.writeString(f.toPath(), sb.toString());
    }
}