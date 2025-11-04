import os
import re
import argparse
from queue import Queue
from threading import Thread, Lock
import time

class LineCounter:
    def __init__(self, num_threads=4):
        self.num_threads = num_threads
        self.total_lines = 0
        self.lock = Lock()  
        self.file_queue = Queue()  
        
    def count_lines(self, file_path):
        with open(file_path, 'r', encoding='utf-8', errors='ignore') as file:
            line_count = sum(1 for line in file)
        
        with self.lock:
            self.total_lines += line_count
                

            

            
    def count_lines_in_all_files(self, folder_path, regex_str):
        regex = re.compile(regex_str)

        for root, _, files in os.walk(folder_path):
            for file_name in files:
                if regex.match(file_name):
                    self.file_queue.put(os.path.join(root, file_name))

        threads = []
        for _ in range(self.num_threads):
            thread = Thread(target=self.worker)
            thread.start()
            threads.append(thread)

        self.file_queue.join()

        for _ in range(self.num_threads):
            self.file_queue.put(None)

        for thread in threads:
            thread.join()
            
        return self.total_lines
    
    def worker(self):
        while True:
            file_path = self.file_queue.get()
            if file_path is None: 
                break
                
            self.count_lines(file_path)
            self.file_queue.task_done()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Count lines in all files matching regex in a directory tree.')
    parser.add_argument('folder_path', help='Path to the folder')
    parser.add_argument('regex_str', help='Regular expression string to match files')
    parser.add_argument('iterations', type=int, default=1,  help='Number of times to run the test (default: 1)')

    args = parser.parse_args()
    iterations = args.iterations

    print(f"Starte mit {iterations} iterations. In Pfad {args.folder_path} für {args.regex_str} - Parallel")
    total_time = 0
    for i in range(iterations):
        start_time = time.time() 
        counter = LineCounter()
        total_lines = counter.count_lines_in_all_files(args.folder_path, args.regex_str)
        elapsed_time = time.time() - start_time
        total_time += elapsed_time
        print(f'Iteration: {i+1} Total number of lines: {total_lines} in {elapsed_time:.3f} seconds')

    average_time = total_time / iterations
    print(f"Average execution time over {iterations} iterations: {average_time:.3f} seconds")