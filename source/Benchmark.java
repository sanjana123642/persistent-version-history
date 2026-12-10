import java.util.*;

/**
 * Reproducible microbenchmark.
 * Retains every version; measures update construction time and logical allocations.
 * Use multiple fresh JVM runs for stronger evidence.
 */
public class Benchmark {
    static final int UPDATES = 100;
    static final int REPEATS = 7;

    static Map<String,String> data(int n) {
        Map<String,String> m = new HashMap<>();
        for (int i=0; i<n; i++) m.put(String.format(Locale.ROOT, "key%08d", i), "value"+i);
        return m;
    }

    static long fullRun(int n) {
        Main.FullCopy f = new Main.FullCopy(data(n));
        List<Integer> ids = new ArrayList<>();
        ids.add(0);
        long start = System.nanoTime();
        for (int i=0; i<UPDATES; i++) {
            int parent = 0; // branch every update from the same historical root
            ids.add(f.update(parent, "key00000000", "updated"+i));
        }
        long elapsed = System.nanoTime()-start;
        if (f.versionCount() != UPDATES+1 || !"value0".equals(f.get(0,"key00000000")))
            throw new AssertionError("Full-copy benchmark correctness failure");
        return elapsed;
    }

    static long pathRun(int n) {
        Main.PersistentAVL.Node.created = 0;
        Main.PersistentAVL p = new Main.PersistentAVL(data(n));
        long initialNodes = Main.PersistentAVL.Node.created;
        long before = System.nanoTime();
        for (int i=0; i<UPDATES; i++)
            p.update(0, "key00000000", "updated"+i);
        long elapsed = System.nanoTime()-before;
        if (p.versionCount() != UPDATES+1 || !"value0".equals(p.get(0,"key00000000")))
            throw new AssertionError("Path-copy benchmark correctness failure");
        long allocated = Main.PersistentAVL.Node.created-initialNodes;
        if (allocated <= 0) throw new AssertionError("No path-copy nodes counted");
        return elapsed;
    }

    static long median(long[] a) { Arrays.sort(a); return a[a.length/2]; }

    public static void main(String[] args) {
        int[] sizes = {100, 1000, 5000, 10000};
        System.out.println("n,updates,repeats,full_copy_median_ms,path_copy_median_ms,full_copy_entries_copied,path_copy_nodes_allocated,versions,correctness");
        for (int n : sizes) {
            long[] ft = new long[REPEATS], pt = new long[REPEATS];
            for (int r=0; r<2; r++) { fullRun(n); pathRun(n); } // warm-up
            for (int r=0; r<REPEATS; r++) {
                ft[r]=fullRun(n);
                pt[r]=pathRun(n);
            }
            long fullEntries = (long)n*UPDATES;
            // A representative retained run counts actual persistent AVL node allocations.
            Main.PersistentAVL.Node.created = 0;
            Main.PersistentAVL countTree = new Main.PersistentAVL(data(n));
            long initial = Main.PersistentAVL.Node.created;
            for (int i=0; i<UPDATES; i++) countTree.update(0,"key00000000","updated"+i);
            long pathNodes = Main.PersistentAVL.Node.created-initial;
            System.out.printf(Locale.ROOT,"%d,%d,%d,%.3f,%.3f,%d,%d,%d,PASS%n",
                n,UPDATES,REPEATS,median(ft)/1e6,median(pt)/1e6,
                fullEntries,pathNodes,UPDATES+1);
        }
    }
}
