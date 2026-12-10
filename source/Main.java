import java.util.*;

/**
 * Case Study 188: Persistent Version History
 * Baseline: full-copy snapshots using TreeMap.
 * Primary: immutable AVL tree using path copying.
 */
public class Main {
    static class FullCopy {
        private final Map<Integer, NavigableMap<String,String>> versions = new HashMap<>();
        private int nextId = 1;
        long entriesCopied = 0;

        FullCopy(Map<String,String> initial) {
            versions.put(0, new TreeMap<>(initial));
        }

        int update(int parentId, String key, String value) {
            NavigableMap<String,String> parent = versions.get(parentId);
            if (parent == null) throw new IllegalArgumentException("Unknown version: " + parentId);
            TreeMap<String,String> copy = new TreeMap<>(parent);
            entriesCopied += parent.size();
            copy.put(key, value);
            int id = nextId++;
            versions.put(id, copy);
            return id;
        }

        String get(int versionId, String key) {
            NavigableMap<String,String> version = versions.get(versionId);
            if (version == null) throw new IllegalArgumentException("Unknown version: " + versionId);
            return version.get(key);
        }

        Map<String,String> snapshot(int versionId) {
            NavigableMap<String,String> version = versions.get(versionId);
            if (version == null) throw new IllegalArgumentException("Unknown version: " + versionId);
            return Collections.unmodifiableMap(version);
        }

        int versionCount() { return versions.size(); }
    }

    static class PersistentAVL {
        static class Node {
            static long created = 0;
            final String key, value;
            final Node left, right;
            final int height;

            Node(String key, String value, Node left, Node right) {
                this.key = key;
                this.value = value;
                this.left = left;
                this.right = right;
                this.height = 1 + Math.max(height(left), height(right));
                created++;
            }
        }

        private final Map<Integer,Node> versions = new HashMap<>();
        private int nextId = 1;

        PersistentAVL(Map<String,String> initial) {
            Node root = null;
            for (Map.Entry<String,String> e : new TreeMap<>(initial).entrySet())
                root = put(root, e.getKey(), e.getValue());
            versions.put(0, root);
        }

        static int height(Node n) { return n == null ? 0 : n.height; }
        static int balanceFactor(Node n) { return n == null ? 0 : height(n.left)-height(n.right); }

        static Node rotateRight(Node y) {
            Node x = y.left, t2 = x.right;
            Node newY = new Node(y.key, y.value, t2, y.right);
            return new Node(x.key, x.value, x.left, newY);
        }

        static Node rotateLeft(Node x) {
            Node y = x.right, t2 = y.left;
            Node newX = new Node(x.key, x.value, x.left, t2);
            return new Node(y.key, y.value, newX, y.right);
        }

        static Node balance(Node n) {
            if (n == null) return null;
            int bf = balanceFactor(n);
            if (bf > 1) {
                if (balanceFactor(n.left) < 0) {
                    Node newLeft = rotateLeft(n.left);
                    n = new Node(n.key, n.value, newLeft, n.right);
                }
                return rotateRight(n);
            }
            if (bf < -1) {
                if (balanceFactor(n.right) > 0) {
                    Node newRight = rotateRight(n.right);
                    n = new Node(n.key, n.value, n.left, newRight);
                }
                return rotateLeft(n);
            }
            return n;
        }

        static Node put(Node root, String key, String value) {
            if (root == null) return new Node(key, value, null, null);
            int cmp = key.compareTo(root.key);
            if (cmp < 0) {
                Node newLeft = put(root.left, key, value);
                return balance(new Node(root.key, root.value, newLeft, root.right));
            } else if (cmp > 0) {
                Node newRight = put(root.right, key, value);
                return balance(new Node(root.key, root.value, root.left, newRight));
            } else {
                return new Node(key, value, root.left, root.right);
            }
        }

        int update(int parentId, String key, String value) {
            if (!versions.containsKey(parentId))
                throw new IllegalArgumentException("Unknown version: " + parentId);
            Node newRoot = put(versions.get(parentId), key, value);
            int id = nextId++;
            versions.put(id, newRoot);
            return id;
        }

        String get(int versionId, String key) {
            if (!versions.containsKey(versionId))
                throw new IllegalArgumentException("Unknown version: " + versionId);
            Node cur = versions.get(versionId);
            while (cur != null) {
                int cmp = key.compareTo(cur.key);
                if (cmp == 0) return cur.value;
                cur = cmp < 0 ? cur.left : cur.right;
            }
            return null;
        }

        Map<String,String> snapshot(int versionId) {
            if (!versions.containsKey(versionId))
                throw new IllegalArgumentException("Unknown version: " + versionId);
            TreeMap<String,String> out = new TreeMap<>();
            inorder(versions.get(versionId), out);
            return Collections.unmodifiableMap(out);
        }

        private static void inorder(Node n, Map<String,String> out) {
            if (n == null) return;
            inorder(n.left, out);
            out.put(n.key, n.value);
            inorder(n.right, out);
        }

        int versionCount() { return versions.size(); }

        static boolean validate(Node n, String min, String max) {
            if (n == null) return true;
            if (min != null && n.key.compareTo(min) <= 0) return false;
            if (max != null && n.key.compareTo(max) >= 0) return false;
            int bf = balanceFactor(n);
            if (Math.abs(bf) > 1) return false;
            if (n.height != 1 + Math.max(height(n.left), height(n.right))) return false;
            return validate(n.left, min, n.key) && validate(n.right, n.key, max);
        }

        boolean validateVersion(int id) {
            if (!versions.containsKey(id)) throw new IllegalArgumentException("Unknown version: " + id);
            return validate(versions.get(id), null, null);
        }
    }

    public static void main(String[] args) {
        Map<String,String> initial = new HashMap<>();
        initial.put("Database", "MySQL");
        initial.put("Port", "3306");
        initial.put("Theme", "Light");

        FullCopy full = new FullCopy(initial);
        PersistentAVL avl = new PersistentAVL(initial);

        int f1 = full.update(0, "Theme", "Dark");
        int f2 = full.update(f1, "Database", "PostgreSQL");
        int f3 = full.update(0, "Theme", "Blue");

        int p1 = avl.update(0, "Theme", "Dark");
        int p2 = avl.update(p1, "Database", "PostgreSQL");
        int p3 = avl.update(0, "Theme", "Blue");

        System.out.println("PERSISTENT VERSION HISTORY");
        System.out.println("V0 Theme = " + avl.get(0, "Theme"));
        System.out.println("V1 Theme = " + avl.get(p1, "Theme"));
        System.out.println("V2 Database = " + avl.get(p2, "Database"));
        System.out.println("Branch V3 Theme = " + avl.get(p3, "Theme"));
        System.out.println("Original V0 remains = " + avl.get(0, "Theme"));

        if (!"Light".equals(full.get(0, "Theme")) ||
            !"Light".equals(avl.get(0, "Theme")) ||
            !"Dark".equals(avl.get(p1, "Theme")) ||
            !"PostgreSQL".equals(avl.get(p2, "Database")) ||
            !"Blue".equals(avl.get(p3, "Theme")) ||
            !avl.validateVersion(0) || !avl.validateVersion(p1) ||
            !avl.validateVersion(p2) || !avl.validateVersion(p3)) {
            throw new AssertionError("Basic correctness test failed");
        }
        System.out.println("ALL BASIC TESTS PASSED");
    }
}
