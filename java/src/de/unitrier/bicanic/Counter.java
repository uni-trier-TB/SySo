package de.unitrier.bicanic;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class Counter
{
    private static final int THREADS = 12;

    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException
    {
        long start = System.nanoTime();

        ForkJoinPool forkJoinPool = new ForkJoinPool(THREADS);

        long lines;
        assert (args.length == 2);
        lines = forkJoinPool.submit(() -> countLinesInAllFiles(args[0], args[1])).get();
        forkJoinPool.shutdown();
        forkJoinPool.close();

        long elapsed_nanoseconds = System.nanoTime() - start;
        double elapsed_seconds = (double)elapsed_nanoseconds / 1000_000_000;
        System.out.println("Counted " + lines + " lines");
        System.out.println("Took " + elapsed_seconds + " seconds with " + THREADS + " threads.");
    }

    public static long countLines(String fileName) throws IOException
    {
        try {
            try (Stream<String> lines = Files.lines(Paths.get(fileName))) {
                return lines.count();
            }
        } catch (java.io.UncheckedIOException e) {
            return 0;
        }
    }

    public static long countLinesInAllFiles(String folderPath, String regex) throws IOException
    {
        Pattern pattern = Pattern.compile(regex);
        try (Stream<Path> paths = Files.walk(Paths.get(folderPath))) {
            return paths.parallel()
                .filter(Files::isRegularFile)
                .filter(path -> pattern.matcher(path.toString()).matches())
                .mapToLong(path -> {
                    try {
                        return countLines(path.toString());
                    } catch (IOException e) {
                        System.out.println(e);
                        throw new UncheckedIOException(e);
                    }
                })
                .sum();
        }
    }
}
