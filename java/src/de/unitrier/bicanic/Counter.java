package de.unitrier.bicanic;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class Counter {

	public static void main(String[] args) throws IOException {
		String folder = "C:\\Users\\heide\\Documents\\My Games\\FarmingSimulator2025\\logs";
		String regex = ".+";

		// Sequential
		long t0 = System.nanoTime();
		long seq = countLinesInAllFiles(folder, regex);

		// Parallel
		long t1 = System.nanoTime();
		long par = countLinesInAllFilesParallel(folder, regex);
		long t2 = System.nanoTime();

		double seqMs = (t1 - t0) / 1_000_000.0;
		double parMs = (t2 - t1) / 1_000_000.0;

		System.out.printf("Sequential: %,d lines in %,.2f ms%n", seq, seqMs);
		System.out.printf("Parallel:   %,d lines in %,.2f ms%n", par, parMs);
	}
	public static long countLines(String fileName) throws IOException {
		try (Stream<String> lines = Files.lines(Paths.get(fileName))) {
			return lines.count();
		}
	}

	public static long countLinesInAllFiles(String folderPath, String regex) throws IOException {
		Pattern pattern = Pattern.compile(regex);
		try (Stream<Path> paths = Files.walk(Paths.get(folderPath))) {
			return paths.filter(Files::isRegularFile).filter(path -> pattern.matcher(path.toString()).matches())
					.mapToLong(path -> {
						try {
							return countLines(path.toString());
						} catch (IOException e) {
							throw new UncheckedIOException(e);
						}
					}).sum();
		}}

		public static long countLinesInAllFilesParallel(String folderPath, String regex) throws IOException {
			Pattern pattern = Pattern.compile(regex);
//			int nThreads = Math.max(1, Runtime.getRuntime().availableProcessors());
			int nThreads = Math.max(1, 6);
			System.out.println("Number of used Threads: " + nThreads);
			ExecutorService pool = Executors.newFixedThreadPool(nThreads);
			List<Future<Long>> futures = new ArrayList<>();

			try (Stream<Path> paths = Files.walk(Paths.get(folderPath))) {
				paths.filter(Files::isRegularFile)
						.filter(path -> pattern.matcher(path.toString()).matches())
						.forEach(path -> futures.add(pool.submit(() -> {
							try {
								return countLines(path.toString());
							} catch (IOException e) {
								throw new UncheckedIOException(e);
							}
						})));
			} finally {
				pool.shutdown();
			}

			long sum = 0L;
			for (Future<Long> f : futures) {
				try {
					sum += f.get();
				} catch (InterruptedException ie) {
					Thread.currentThread().interrupt();
					throw new IOException("Interrupted while waiting for results", ie);
				} catch (ExecutionException ee) {
					Throwable cause = ee.getCause();
					if (cause instanceof UncheckedIOException) {
						throw ((UncheckedIOException) cause).getCause();
					} else if (cause instanceof IOException) {
						throw (IOException) cause;
					} else {
						throw new IOException("Failed to count lines", cause);
					}
				}
			}
			return sum;
		}
	}


