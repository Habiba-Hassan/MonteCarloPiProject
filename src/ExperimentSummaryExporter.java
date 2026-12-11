import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Creates a readable text summary from the experiment CSV output. */
public class ExperimentSummaryExporter {
    public static void export(Path csvFile, Path summaryFile) throws IOException {
        List<String> lines = Files.readAllLines(csvFile, StandardCharsets.UTF_8);
        if (lines.size() < 2) throw new IOException("CSV contains no experiment rows.");

        StringBuilder report = new StringBuilder();
        report.append("MONTE CARLO PI - EXPERIMENT SUMMARY\n")
              .append("====================================\n\n")
              .append("Method: Pi is estimated as 4 * (points inside the unit circle / total points).\n")
              .append("Absolute error: |estimated Pi - Math.PI|.\n")
              .append("Speedup: sequential average runtime / parallel average runtime.\n")
              .append("Efficiency: speedup / number of worker threads.\n\n")
              .append("Results (times are milliseconds):\n")
              .append(lines.get(0)).append('\n');
        for (int i = 1; i < lines.size(); i++) report.append(lines.get(i)).append('\n');
        report.append("\nInterpretation notes:\n")
              .append("- Monte Carlo estimates fluctuate between runs because points are random.\n")
              .append("- Increasing N generally reduces the typical estimation error, but does not guarantee every run is closer.\n")
              .append("- Parallel execution may be slower for small workloads because task scheduling and thread-pool overhead can dominate.\n")
              .append("- Compare configurations using repeated measurements on the same machine and under similar system load.\n");
        Files.createDirectories(summaryFile.getParent());
        Files.write(summaryFile, report.toString().getBytes(StandardCharsets.UTF_8));
    }
}
