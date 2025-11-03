from concurrent.futures import ThreadPoolExecutor
import argparse
import os
import re
import time

def count_lines(file_path) -> int:
    with open(file_path, 'r', encoding='utf-8', errors='ignore') as file:
        line_count = sum(1 for line in file)
    return line_count

def count_lines_in_all_files(folder_path, regex_str, threads):
    regex = re.compile(regex_str)

    found_files = []
    for root, dirs, files in os.walk(folder_path):
        for file_name in files:
            if regex.match(file_name):
                found_files.append(os.path.join(root, file_name))

    futures = []
    with ThreadPoolExecutor(threads) as executor:
        counted_lines = executor.map(count_lines, found_files)

    return sum(counted_lines)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Count lines in all files matching regex in a directory tree.')
    parser.add_argument('folder_path',
                        type=str,
                        help='Path to the folder')
    parser.add_argument('regex_str',
                        type=str,
                        help='Regular expression string to match files')
    parser.add_argument('threads',
                        type=int,
                        help='Number of threads')

    args = parser.parse_args()
    total_lines = count_lines_in_all_files(args.folder_path,
                                           args.regex_str,
                                           args.threads)
    print(f'Total number of lines: {total_lines}')
