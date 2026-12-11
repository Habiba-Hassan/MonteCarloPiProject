import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Generates an SVG chart showing how the Monte Carlo estimate changes as N grows. */
public class ConvergenceVisualizer {

    public static void generate(long totalPoints, int checkpoints, Path outputFile)
            throws IOException {
        if (totalPoints <= 0 || checkpoints < 2) {
            throw new IllegalArgumentException("totalPoints must be positive and checkpoints >= 2");
        }

        List<Double> estimates = new ArrayList<>();
        List<Long> sampleCounts = new ArrayList<>();
        long inside = 0L;
        long processed = 0L;
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int c = 1; c <= checkpoints; c++) {
            long target = (totalPoints * c) / checkpoints;
            while (processed < target) {
                double x = random.nextDouble(-1.0, 1.0);
                double y = random.nextDouble(-1.0, 1.0);
                if (x * x + y * y <= 1.0) inside++;
                processed++;
            }
            sampleCounts.add(processed);
            estimates.add(4.0 * inside / processed);
        }

        final int width = 900, height = 560;
        final int left = 90, right = 35, top = 45, bottom = 85;
        final int plotW = width - left - right;
        final int plotH = height - top - bottom;
        final double yMin = 2.8, yMax = 3.4;
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns='http://www.w3.org/2000/svg' width='900' height='560' viewBox='0 0 900 560'>\n")
           .append("<rect width='100%' height='100%' fill='white'/>\n")
           .append("<text x='450' y='27' text-anchor='middle' font-family='Arial' font-size='20' font-weight='bold'>Monte Carlo Pi Convergence</text>\n");

        for (int i = 0; i <= 6; i++) {
            double value = yMin + i * 0.1;
            int y = top + (int) Math.round((yMax - value) / (yMax - yMin) * plotH);
            svg.append("<line x1='").append(left).append("' y1='").append(y)
               .append("' x2='").append(width - right).append("' y2='").append(y)
               .append("' stroke='#e5e7eb'/>\n")
               .append("<text x='").append(left - 12).append("' y='").append(y + 5)
               .append("' text-anchor='end' font-family='Arial' font-size='12' fill='#374151'>")
               .append(String.format(java.util.Locale.US, "%.1f", value)).append("</text>\n");
        }

        int trueY = top + (int) Math.round((yMax - Math.PI) / (yMax - yMin) * plotH);
        svg.append("<line x1='").append(left).append("' y1='").append(trueY)
           .append("' x2='").append(width - right).append("' y2='").append(trueY)
           .append("' stroke='#dc2626' stroke-width='2' stroke-dasharray='8 5'/>\n")
           .append("<text x='").append(width - right - 5).append("' y='").append(trueY - 8)
           .append("' text-anchor='end' font-family='Arial' font-size='12' fill='#dc2626'>True Pi = 3.14159</text>\n");

        StringBuilder points = new StringBuilder();
        for (int i = 0; i < estimates.size(); i++) {
            double xRatio = sampleCounts.get(i) / (double) totalPoints;
            double yRatio = (yMax - estimates.get(i)) / (yMax - yMin);
            int x = left + (int) Math.round(xRatio * plotW);
            int y = top + (int) Math.round(yRatio * plotH);
            if (i > 0) points.append(' ');
            points.append(x).append(',').append(y);
        }
        svg.append("<polyline points='").append(points)
           .append("' fill='none' stroke='#2563eb' stroke-width='3' stroke-linejoin='round'/>\n");
        for (int i = 0; i < estimates.size(); i++) {
            int x = left + (int) Math.round(sampleCounts.get(i) / (double) totalPoints * plotW);
            int y = top + (int) Math.round((yMax - estimates.get(i)) / (yMax - yMin) * plotH);
            svg.append("<circle cx='").append(x).append("' cy='").append(y)
               .append("' r='4' fill='#2563eb'/>");
        }
        svg.append("<line x1='").append(left).append("' y1='").append(top + plotH)
           .append("' x2='").append(width - right).append("' y2='").append(top + plotH)
           .append("' stroke='#111827'/>\n")
           .append("<line x1='").append(left).append("' y1='").append(top)
           .append("' x2='").append(left).append("' y2='").append(top + plotH)
           .append("' stroke='#111827'/>\n")
           .append("<text x='450' y='535' text-anchor='middle' font-family='Arial' font-size='14'>Number of generated points (N)</text>\n")
           .append("<text x='22' y='280' transform='rotate(-90 22 280)' text-anchor='middle' font-family='Arial' font-size='14'>Estimated Pi</text>\n")
           .append("</svg>\n");

        Files.createDirectories(outputFile.getParent());
        Files.write(outputFile, svg.toString().getBytes(StandardCharsets.UTF_8));
    }
}
