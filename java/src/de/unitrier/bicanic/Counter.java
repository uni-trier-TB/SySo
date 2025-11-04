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

public class Counter {

	private static final ForkJoinPool threadPool = new ForkJoinPool(5);

	public static void main(String[] args) throws IOException, ExecutionException, InterruptedException {
		assert (args.length == 2);
		long startTime = System.currentTimeMillis();
		long lines = countLinesInAllFiles(args[0], args[1]);
		long duration = System.currentTimeMillis()-startTime;
		System.out.println("Anzahl Zeilen: " + lines);
		System.out.println("Dauer (ms): " + duration);
		threadPool.shutdown();
	}

	public static long countLines(String fileName) throws IOException {
		//System.out.println(Thread.currentThread().getName());
		try (Stream<String> lines = Files.lines(Paths.get(fileName))) {
			return lines.count();
		}
	}

	public static long countLinesInAllFiles(String folderPath, String regex) throws IOException, ExecutionException, InterruptedException {
		Pattern pattern = Pattern.compile(regex);
		try (Stream<Path> paths = Files.walk(Paths.get(folderPath))) {
			return threadPool.submit(() ->
					paths.parallel()
					.filter(Files::isRegularFile).filter(path -> pattern.matcher(path.toString()).matches())
					.mapToLong(path -> {
						try {
							return countLines(path.toString());
						} catch (IOException e) {
							throw new UncheckedIOException(e);
						}
					}).sum())
					.get();
		}
	}
}
