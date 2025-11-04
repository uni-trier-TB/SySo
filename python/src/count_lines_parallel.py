import os
import re
import argparse
from concurrent.futures import ThreadPoolExecutor, as_completed


def count_lines(file_path):
    """Zählt Zeilen in einer einzelnen Datei."""
    try:
        with open(file_path, 'r', encoding='utf-8', errors='ignore') as file:
            return sum(1 for _ in file)
    except Exception as e:
        print(f"Fehler beim Lesen von {file_path}: {e}")
        return 0


def get_matching_files(folder_path, regex_str):
    """Sammelt alle Dateipfade, die auf den Regex passen."""
    regex = re.compile(regex_str)
    matching_files = []
    for root, _, files in os.walk(folder_path):
        for file_name in files:
            if regex.match(file_name):
                matching_files.append(os.path.join(root, file_name))
    return matching_files


def count_lines_in_all_files_threaded(folder_path, regex_str, max_workers=None):
    """Zählt Zeilen in allen passenden Dateien parallel mit Threads."""
    matching_files = get_matching_files(folder_path, regex_str)
    total_lines = 0

    with ThreadPoolExecutor(max_workers=max_workers) as executor:
        future_to_file = {executor.submit(count_lines, f): f for f in matching_files}
        for future in as_completed(future_to_file):
            total_lines += future.result()

    return total_lines


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Zählt Zeilen in allen Dateien (Thread-basiert) mit Regex-Filter.')
    parser.add_argument('folder_path', help='Pfad zum Ordner')
    parser.add_argument('regex_str', help='Regex für Dateinamen')
    parser.add_argument('--workers', type=int, default=None, help='Anzahl paralleler Threads (optional)')

    args = parser.parse_args()

    total_lines = count_lines_in_all_files_threaded(args.folder_path, args.regex_str, args.workers)
    print(f'Total number of lines: {total_lines}')
