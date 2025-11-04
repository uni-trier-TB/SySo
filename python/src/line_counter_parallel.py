import os
import re
import argparse
import threading
import time

def count_lines(file_path):
    with open(file_path, 'r', encoding='utf-8', errors='ignore') as file:
        return sum(1 for line in file)

def worker(file_list, results, index):
    total = 0
    for file_path in file_list:
        total += count_lines(file_path)
    results[index] = total

def get_files(folder_path, regex_str):
    regex = re.compile(regex_str)
    matched_files = []
    for root, dirs, files in os.walk(folder_path):
        for file_name in files:
            if regex.match(file_name):
                matched_files.append(os.path.join(root, file_name))
    return matched_files

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Count lines in all files matching regex in a directory tree.')
    parser.add_argument('folder_path', help='Path to the folder')
    parser.add_argument('regex_str', help='Regular expression string to match files')
    parser.add_argument('--threads', type=int, default=1, help='Number of threads to use')
    
    args = parser.parse_args()

    files = get_files(args.folder_path, args.regex_str)
    num_threads = args.threads
    chunks = [files[i::num_threads] for i in range(num_threads)]
    results = [0] * num_threads
    threads = []

    start_time = time.time()

    for i in range(num_threads):
        t = threading.Thread(target=worker, args=(chunks[i], results, i))
        threads.append(t)
        t.start()

    for t in threads:
        t.join()

    total_lines = sum(results)
    end_time = time.time()

    print(f'Total number of lines: {total_lines}')
    print(f'Time taken with {num_threads} threads: {end_time - start_time:.4f} seconds')