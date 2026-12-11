
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class PiExperimentRunner {

    private static final int REPEATS = 5;
    private static final int WARMUP_POINTS = 100_000;

    private static final long[] POINTS_VALUES = {
        100_000L,
        500_000L,
        1_000_000L
    };

    private static final int[] THREAD_COUNTS = {
        1, 2, 4
    };

    public static void main(String[] args) {

        System.out.println("Monte Carlo Pi Experiments");
        System.out.println("==========================");

        warmUp();

        List<String> results = new ArrayList<>();

        results.add(
            "N,Threads,Tasks,SequentialPi,ParallelPi,"
            + "SequentialError,ParallelError,"
            + "SequentialTimeMs,ParallelTimeMs,"
            + "Speedup,Efficiency"
        );

        for (long totalPoints : POINTS_VALUES) {

            for (int threads : THREAD_COUNTS) {

                int tasks = threads * 4;

                System.out.println(
                    "\nRunning N=" + totalPoints
                    + ", Threads=" + threads
                    + ", Tasks=" + tasks
                );

                ExperimentResult result =
                    runExperiment(totalPoints, tasks, threads);

                results.add(result.toCSV());

                System.out.println(result);
            }
        }

        exportToCSV(results);

        try {
            Path resultsDirectory = Paths.get("results");
            ConvergenceVisualizer.generate(1_000_000L, 20,
                resultsDirectory.resolve("convergence.svg"));
            ExperimentSummaryExporter.export(
                resultsDirectory.resolve("experiments.csv"),
                resultsDirectory.resolve("experiment_summary.txt"));
            System.out.println("Convergence graph saved in results/convergence.svg");
            System.out.println("Summary saved in results/experiment_summary.txt");
        } catch (IOException e) {
            System.err.println("Could not generate bonus output: " + e.getMessage());
        }

        System.out.println("\nAll experiments completed!");
        System.out.println("Results saved in results/experiments.csv");
    }

    private static void warmUp() {

        System.out.println("Warming up...");

        SimulationConfig config =
            new SimulationConfig(WARMUP_POINTS, 4, 2);

        PiEstimator sequential = new SequentialPiEstimator();

        PiEstimator parallel =
            new ParallelPiEstimator(4, 2);

        sequential.estimatePi(config);
        parallel.estimatePi(config);

        System.out.println("Warm-up completed.");
    }

    private static ExperimentResult runExperiment(
        long totalPoints,
        int tasks,
        int threads
    ) {

        SimulationConfig config =
            new SimulationConfig(totalPoints, tasks, threads);

        PiEstimator sequential = new SequentialPiEstimator();

        PiEstimator parallel =
            new ParallelPiEstimator(tasks, threads);

        double sequentialPiSum = 0;
        double parallelPiSum = 0;

        long sequentialTimeSum = 0;
        long parallelTimeSum = 0;

        for (int i = 0; i < REPEATS; i++) {

            // Measure sequential execution
            long startSequential = System.nanoTime();

            double sequentialPi =
                sequential.estimatePi(config);

            long endSequential = System.nanoTime();

            sequentialTimeSum +=
                endSequential - startSequential;

            sequentialPiSum += sequentialPi;

            // Measure parallel execution
            long startParallel = System.nanoTime();

            double parallelPi =
                parallel.estimatePi(config);

            long endParallel = System.nanoTime();

            parallelTimeSum +=
                endParallel - startParallel;

            parallelPiSum += parallelPi;
        }

        // Calculate average results
        double averageSequentialPi =
            sequentialPiSum / REPEATS;

        double averageParallelPi =
            parallelPiSum / REPEATS;

        double averageSequentialTime =
            (sequentialTimeSum / (double) REPEATS) / 1_000_000.0;

        double averageParallelTime =
            (parallelTimeSum / (double) REPEATS) / 1_000_000.0;

        // Calculate absolute errors
        double sequentialError =
            Math.abs(averageSequentialPi - Math.PI);

        double parallelError =
            Math.abs(averageParallelPi - Math.PI);

        // Calculate speedup
        double speedup =
            averageSequentialTime / averageParallelTime;

        // Calculate efficiency
        double efficiency =
            speedup / threads;

        return new ExperimentResult(
            totalPoints,
            threads,
            tasks,
            averageSequentialPi,
            averageParallelPi,
            sequentialError,
            parallelError,
            averageSequentialTime,
            averageParallelTime,
            speedup,
            efficiency
        );
    }

    private static void exportToCSV(List<String> results) {

        Path resultsDirectory = Paths.get("results");

        Path csvFile =
            resultsDirectory.resolve("experiments.csv");

        try {

            Files.createDirectories(resultsDirectory);

            try (BufferedWriter writer = Files.newBufferedWriter(
                csvFile,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
            )) {

                for (String line : results) {
                    writer.write(line);
                    writer.newLine();
                }
            }

        } catch (IOException e) {

            System.err.println(
                "Error exporting results: " + e.getMessage()
            );

        }
    }

    private static class ExperimentResult {

        long totalPoints;
        int threads;
        int tasks;

        double sequentialPi;
        double parallelPi;

        double sequentialError;
        double parallelError;

        double sequentialTime;
        double parallelTime;

        double speedup;
        double efficiency;

        ExperimentResult(
            long totalPoints,
            int threads,
            int tasks,
            double sequentialPi,
            double parallelPi,
            double sequentialError,
            double parallelError,
            double sequentialTime,
            double parallelTime,
            double speedup,
            double efficiency
        ) {

            this.totalPoints = totalPoints;
            this.threads = threads;
            this.tasks = tasks;
            this.sequentialPi = sequentialPi;
            this.parallelPi = parallelPi;
            this.sequentialError = sequentialError;
            this.parallelError = parallelError;
            this.sequentialTime = sequentialTime;
            this.parallelTime = parallelTime;
            this.speedup = speedup;
            this.efficiency = efficiency;
        }

        String toCSV() {

            return totalPoints + ","
                + threads + ","
                + tasks + ","
                + sequentialPi + ","
                + parallelPi + ","
                + sequentialError + ","
                + parallelError + ","
                + sequentialTime + ","
                + parallelTime + ","
                + speedup + ","
                + efficiency;
        }

        @Override
        public String toString() {

            return "Sequential Pi: " + sequentialPi
                + "\nParallel Pi: " + parallelPi
                + "\nSequential Error: " + sequentialError
                + "\nParallel Error: " + parallelError
                + "\nSequential Time: " + sequentialTime + " ms"
                + "\nParallel Time: " + parallelTime + " ms"
                + "\nSpeedup: " + speedup
                + "\nEfficiency: " + efficiency;
        }
    }
}
