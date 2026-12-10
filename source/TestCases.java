import java.util.*;

/** Randomized differential tests: TreeMap snapshots are the independent oracle. */
public class TestCases {
    public static void main(String[] args) {
        Random random = new Random(188);
        Map<String,String> initial = new HashMap<>();
        Main.FullCopy full = new Main.FullCopy(initial);
        Main.PersistentAVL avl = new Main.PersistentAVL(initial);
        List<Map<String,String>> oracle = new ArrayList<>();
        oracle.add(new TreeMap<>());

        // Empty input and first insertion
        int f = full.update(0, "alpha", "one");
        int p = avl.update(0, "alpha", "one");
        Map<String,String> first = new TreeMap<>(oracle.get(0));
        first.put("alpha", "one");
        oracle.add(first);
        check(full, avl, oracle, f, p);

        // Deterministic branching and randomized operations
        for (int i = 0; i < 1000; i++) {
            int parent = random.nextInt(oracle.size());
            String key = "key" + random.nextInt(80);
            String value = "value" + random.nextInt(20);
            int fullId = full.update(parent, key, value);
            int avlId = avl.update(parent, key, value);

            Map<String,String> expected = new TreeMap<>(oracle.get(parent));
            expected.put(key, value);
            oracle.add(expected);

            if (fullId != oracle.size()-1 || avlId != oracle.size()-1)
                throw new AssertionError("Version IDs are not sequential");
            check(full, avl, oracle, fullId, avlId);
            if (!avl.validateVersion(avlId))
                throw new AssertionError("AVL invariant failure at version " + avlId);
        }

        // Invalid parent and missing key
        try { avl.update(999999, "x", "y"); throw new AssertionError("Invalid parent accepted"); }
        catch (IllegalArgumentException expected) { }
        if (avl.get(0, "not-present") != null)
            throw new AssertionError("Missing key should return null");

        System.out.println("PASS: empty configuration");
        System.out.println("PASS: first insertion");
        System.out.println("PASS: 1000 randomized branching updates vs independent TreeMap oracle");
        System.out.println("PASS: all historical versions checked");
        System.out.println("PASS: AVL ordering, height and balance invariants");
        System.out.println("PASS: invalid parent and missing-key cases");
        System.out.println("ALL TESTS PASSED");
    }

    static void check(Main.FullCopy full, Main.PersistentAVL avl,
                      List<Map<String,String>> oracle, int fId, int pId) {
        Map<String,String> expected = oracle.get(oracle.size()-1);
        if (!full.snapshot(fId).equals(expected) || !avl.snapshot(pId).equals(expected))
            throw new AssertionError("Oracle mismatch at version " + (oracle.size()-1));
        // Check every prior version remains unchanged.
        for (int v = 0; v < oracle.size(); v++) {
            if (!full.snapshot(v).equals(oracle.get(v)) ||
                !avl.snapshot(v).equals(oracle.get(v)))
                throw new AssertionError("Historical version corrupted: " + v);
        }
    }
}
