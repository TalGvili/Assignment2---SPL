# Linear Algebra Engine

A multithreaded matrix calculator in Java, written for Assignment 2 of the SPL (Systems Programming) course at Ben-Gurion University.

The engine reads a matrix expression from a JSON file, such as `(A + Bᵀ) * C * -D`, splits each operation into row-level tasks, and runs them in parallel on a custom thread pool. Most of the work is in concurrency: matrices are shared between threads with read-write locks, and the thread pool assigns each task to the worker that has done the least work so far.

## Supported operations

| Operator | Meaning | Operands |
|---|---|---|
| `+` | Addition | 2 or more |
| `*` | Multiplication | 2 or more |
| `-` | Negation | 1 |
| `T` | Transpose | 1 |

Operations with more than two operands are evaluated left to right: `A + B + C` is computed as `(A + B) + C`.

## How it works

**Parsing.** `InputParser` turns the JSON file into a tree of `ComputationNode`s. Matrices are the leaves and operations are the inner nodes.

**Evaluation.** `LinearAlgebraEngine` evaluates the tree from the bottom up. At each step it finds an operation whose operands are all matrices and creates one task per row of the result. It runs the tasks in parallel, waits for all of them to finish, and replaces the operation node with the resulting matrix. It repeats until only one matrix is left.

**Shared memory** (`memory` package):
- `SharedVector` is a row or column vector guarded by a `ReentrantReadWriteLock`. Many threads can read it at once, and a thread writing to it gets exclusive access. When an operation locks two vectors, it locks them in a fixed order so two threads can't deadlock waiting for each other.
- `SharedMatrix` is an array of `SharedVector`s, stored either row-major or column-major. Transposing a matrix just switches each vector's orientation; no data is copied.

**Scheduling** (`scheduling` package):
- `TiredThread` is a worker thread with a random *fatigue factor* between 0.5 and 1.5. Its fatigue is its fatigue factor multiplied by the total time it has spent working.
- `TiredExecutor` keeps the idle workers in a priority queue ordered by fatigue, so each new task goes to the least-tired worker. If every worker is busy, submitting a task waits until one becomes free. When the run finishes, the program prints a report of each worker's work time, idle time and fatigue.

## Building and running

You need Java 21+ and Maven.

```bash
mvn package
java -jar target/lga-1.0.jar <threads> <input.json> <output.json>
```

`mvn package` also runs the JUnit 5 tests. To run only the tests, use `mvn test`.

## Example

Input (`A + Aᵀ`):

```json
{
  "operator": "+",
  "operands": [
    [[1, 2], [3, 4]],
    { "operator": "T", "operands": [ [[1, 2], [3, 4]] ] }
  ]
}
```

Output:

```json
{
  "result" : [ [ 2.0, 5.0 ], [ 5.0, 8.0 ] ]
}
```

If the input is invalid (bad JSON, mismatched dimensions, wrong number of operands), the output file contains the reason instead:

```json
{
  "error" : "Computation failed during ADD: Vector length mismatch: this = 3, other = 2"
}
```

## Project structure

```
src/main/java/
  memory/       SharedVector, SharedMatrix, VectorOrientation
  parser/       InputParser, OutputWriter, ComputationNode
  scheduling/   TiredThread, TiredExecutor
  spl/lae/      LinearAlgebraEngine, Main
src/test/java/  JUnit tests for each package
```

## Authors

Omer Bukstein and Tal Gvili. Submitted 31/12/2025.
