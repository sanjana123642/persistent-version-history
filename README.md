# Case Study 188 – Persistent Version History

## Contents
- `Main.java`: full-copy baseline and immutable path-copying AVL implementation.
- `TestCases.java`: deterministic randomized differential tests against an independent TreeMap snapshot oracle.
- `Benchmark.java`: retained-version benchmark with median timings and logical allocation counts.
- `results/benchmark.csv`: measured output from the included benchmark, if compilation/execution was available.
- `documents/`: algorithm design and final report.
- `presentation/`: four-slide summary.

## Requirements
- Java JDK 17 or later
- Terminal / VS Code

## Run on macOS
From the `source` directory:
```bash
javac Main.java TestCases.java Benchmark.java
java Main
java TestCases
java Benchmark
```

## Model and semantics
- Keys are unique strings; values are strings.
- Version `0` is the initial configuration.
- Every successful update creates a new sequential version ID.
- An update may name any existing parent version.
- Updating an existing key replaces its value; inserting a new key adds it.
- Missing-key lookup returns `null`.
- Invalid version IDs throw `IllegalArgumentException`.
- Versions are retained in memory; persistence across process restarts is out of scope.

## Algorithms
1. Baseline: clone the parent `TreeMap`, then apply the update.
2. Primary: immutable AVL nodes; copy nodes along the search path and share unchanged subtrees. Rotations construct new nodes rather than mutating old ones.

## Complexity
For `n` keys and AVL height `h = O(log n)`:
- Lookup: `O(log n)` in both implementations.
- Full-copy update: `O(n)` copy work plus `O(log n)` TreeMap insertion.
- Path-copy update: `O(log n)` new path nodes, with a small constant-factor increase possible for AVL rotations.
- Version-root lookup: expected `O(1)` using HashMap.
- Retained full-copy storage: `O(Vn)` in the worst case.
- Retained path-copy storage: `O(n + V log n)` for point updates, ignoring map/version metadata.

## Benchmark interpretation
The benchmark retains all versions and branches each update from version 0. It reports median elapsed update time across seven repetitions after two warm-ups. It also reports logical entries copied (`n * updates`) and actual AVL node-constructor calls for a representative run. These are allocation/operation proxies, not bytes of heap memory. For rigorous heap measurements use JMH plus a profiler (JFR, async-profiler, or a heap profiler), and run multiple fresh JVM processes.

## Reproducibility
Record OS, CPU, RAM, Java version, JVM flags, and date on the machine used. Timings are machine- and JVM-dependent; do not generalize from one run.
