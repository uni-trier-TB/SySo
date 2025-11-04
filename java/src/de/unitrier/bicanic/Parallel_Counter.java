package de.unitrier.bicanic;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Parallel_Counter {

    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException {
        if (args.length < 3) {
            System.out.println("Usage: java ParallelCounter <folderPath> <regex> <numThreads>");
            return;
        }
        String folderPath = args[0];
        String regex = args[1];
        int numThreads = Integer.parseInt(args[2]);

        long start = System.currentTimeMillis();
        long result = countLinesInAllFilesParallel(folderPath, regex, numThreads);
        long duration = System.currentTimeMillis() - start;

        System.out.printf("Total lines: %d (Threads: %d, Time: %d ms)%n", result, numThreads, duration);
    }

    public static long countLinesInAllFilesParallel(String folderPath, String regex, int numThreads)
            throws IOException, InterruptedException, ExecutionException {
        Pattern pattern = Pattern.compile(regex);

        List<Path> paths;
        try (Stream<Path> walk = Files.walk(Paths.get(folderPath))) {
            paths = walk
                    .filter(Files::isRegularFile)
                    .filter(path -> pattern.matcher(path.toString()).matches())
                    .collect(Collectors.toList());
        }

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        List<Future<Long>> futures = new ArrayList<>();

        for (Path path : paths) {
            futures.add(executor.submit(() -> countLinesSafe(path)));
        }

        long total = 0;
        for (Future<Long> f : futures) {
            total += f.get();
        }

        executor.shutdown();
        return total;
    }

    private static long countLinesSafe(Path path) {
        try (Stream<String> lines = Files.lines(path)) {
            return lines.count();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
