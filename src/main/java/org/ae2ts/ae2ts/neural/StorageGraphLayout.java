package org.ae2ts.ae2ts.neural;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.*;

/** Client-side coordinates in graph units, independent of screen scale and frame rate. */
public final class StorageGraphLayout {
    private static final double GAP = 104, REACH = 128, LENGTH = 168;
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private StorageGraph graph = StorageGraph.EMPTY;
    private double[][] positions = new double[0][];
    private double[] vx = {}, vy = {}, lengths = {};
    private int[][] neighbors = new int[0][];
    // One linked list per occupied grid cell. Zero is the end marker, node indices are offset by one.
    private final Long2IntOpenHashMap heads = new Long2IntOpenHashMap();
    private int[] nextInCell = {};
    private int remaining;

    public StorageGraph graph() { return graph; }
    public double[] position(int node) { return positions[node]; }
    public int degree(int node) { return neighbors[node].length; }
    public boolean moving() { return remaining > 0; }

    public void update(StorageGraph next) {
        if (sameTopology(next)) {
            graph = next;
            return;
        }
        Map<Object, Integer> old = new HashMap<>();
        for (int i = 0; i < positions.length; i++) old.put(graph.nodes().get(i).identity(), i);
        var oldPositions = positions;
        var oldX = vx;
        var oldY = vy;
        graph = next;
        int n = next.nodes().size();
        positions = new double[n][];
        vx = new double[n];
        vy = new double[n];
        nextInCell = new int[n];
        neighbors = new int[n][];
        int[] degree = new int[n];
        for (var edge : graph.links()) {
            degree[edge.storage()]++;
            degree[edge.resource()]++;
        }
        heads.clear();
        for (int i = 0; i < n; i++) {
            neighbors[i] = new int[degree[i]];
            Integer prior = old.get(graph.nodes().get(i).identity());
            if (prior != null) {
                positions[i] = oldPositions[prior];
                vx[i] = oldX[prior];
                vy[i] = oldY[prior];
                reserve(i);
            }
        }
        lengths = new double[graph.links().size()];
        int index = 0;
        Arrays.fill(degree, 0);
        for (var edge : graph.links()) {
            int a = edge.storage(), b = edge.resource();
            neighbors[a][degree[a]++] = b;
            neighbors[b][degree[b]++] = a;
            // Leave clearance between concentric rings, including when several disks share all their keys.
            lengths[index++] = Math.max(LENGTH, 86 * Math.sqrt(Math.max(degree(a), degree(b))));
        }
        seedComponents();
        remaining = n == 0 ? 0 : 180;
        // Settle small maps before fitting the camera. Never pre-step a live refresh or a large graph.
        if (old.isEmpty() && n <= 512 && lengths.length <= 2048) {
            for (int i = 0; i < 24 && moving(); i++) step(-1);
        }
    }

    private boolean sameTopology(StorageGraph next) {
        if (next.nodes().size() != positions.length || next.links().size() != graph.links().size()) return false;
        for (int i = 0; i < positions.length; i++) {
            if (!next.nodes().get(i).identity().equals(graph.nodes().get(i).identity())) return false;
        }
        for (int i = 0; i < next.links().size(); i++) {
            var a = next.links().get(i);
            var b = graph.links().get(i);
            if (a.storage() != b.storage() || a.resource() != b.resource()) return false;
        }
        return true;
    }

    // Start at the busiest node in each component. Branches spread outwards from their parent.
    private void seedComponents() {
        int n = positions.length;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, Comparator.<Integer>comparingInt(this::degree).reversed());
        boolean[] seen = new boolean[n];
        int[] queue = new int[n];
        double[] direction = new double[n];
        double x = 0, y = 0, rowBottom = 0;
        for (int root : order) {
            if (seen[root]) continue;
            int end = 1;
            queue[0] = root;
            seen[root] = true;
            if (positions[root] == null) place(root, x, y);
            double right = x;
            for (int i = 0; i < end; i++) {
                int a = queue[i], start = end;
                right = Math.max(right, positions[a][0]);
                rowBottom = Math.max(rowBottom, positions[a][1]);
                for (int b : neighbors[a]) {
                    if (seen[b]) continue;
                    seen[b] = true;
                    queue[end++] = b;
                }
                int count = end - start;
                for (int j = 0; j < count; j++) {
                    int b = queue[start + j];
                    double angle = a == root ? 2 * Math.PI * j / count
                            : direction[a] + (j - (count - 1) * .5) * Math.min(.98, 4.6 / count);
                    double radius = LENGTH;
                    if (count > 9) {
                        angle = j * GOLDEN_ANGLE;
                        // Reserve the inner ring for additional drives sharing a large set of resources.
                        double inner = count > 64 ? LENGTH * 2.25 : LENGTH;
                        radius = Math.sqrt(inner * inner + 5600.0 * j);
                    }
                    if (positions[b] == null) {
                        place(b, positions[a][0] + Math.cos(angle) * radius,
                                positions[a][1] + Math.sin(angle) * radius);
                    }
                    direction[b] = Math.atan2(positions[b][1] - positions[a][1], positions[b][0] - positions[a][0]);
                }
            }
            x = right + (end == 1 ? 150 : 225);
            if (x > Math.max(660, Math.sqrt(n) * 200)) {
                x = 0;
                y = rowBottom + 200;
            }
        }
    }

    private void place(int i, double x, double y) {
        double px = x, py = y;
        for (int k = 1; occupied(px, py); k++) {
            // Probe the spaces between spokes before expanding beyond a dense component.
            double distance = 44 * Math.sqrt(k);
            px = x + Math.cos(k * GOLDEN_ANGLE) * distance;
            py = y + Math.sin(k * GOLDEN_ANGLE) * distance;
        }
        positions[i] = new double[]{px, py};
        reserve(i);
    }

    private static long cell(int x, int y) { return ((long) x << 32) | (y & 0xffffffffL); }
    private static int grid(double value) { return (int) Math.floor(value / REACH); }
    private void reserve(int i) {
        var p = positions[i];
        nextInCell[i] = heads.put(cell(grid(p[0]), grid(p[1])), i + 1);
    }
    private boolean occupied(double px, double py) {
        int x = grid(px), y = grid(py);
        for (int a = x - 1; a <= x + 1; a++) for (int b = y - 1; b <= y + 1; b++) {
            for (int h = heads.get(cell(a, b)); h != 0; h = nextInCell[h - 1]) {
                var p = positions[h - 1];
                double dx = px - p[0], dy = py - p[1];
                if (dx * dx + dy * dy < GAP * GAP) return true;
            }
        }
        return false;
    }

    public void move(int node, double dx, double dy) {
        if (node < 0 || node >= positions.length || !Double.isFinite(dx) || !Double.isFinite(dy)) return;
        positions[node][0] += dx;
        positions[node][1] += dy;
        vx[node] = vy[node] = 0;
        // Transfer some sideways motion too, even if the length of a link hasn't changed yet.
        for (int other : neighbors[node]) {
            vx[other] += dx * .115;
            vy[other] += dy * .115;
        }
        remaining = 180;
    }

    /** One 1/60 s step. The dragged node is kinematic and must stay under the cursor. */
    public void step(int pinned) {
        if (!moving()) return;
        int index = 0;
        for (var edge : graph.links()) {
            int a = edge.storage(), b = edge.resource();
            double dx = positions[b][0] - positions[a][0], dy = positions[b][1] - positions[a][1];
            double length = lengths[index++], distance = Math.sqrt(dx * dx + dy * dy);
            if (distance < .001) continue;
            // Hubs with many spokes have room for several rings, instead of pulling all leaves onto one circle.
            double stretch = distance - Math.clamp(distance, LENGTH, length);
            double spring = .055 * stretch / distance;
            vx[a] += dx * spring / degree(a);
            vy[a] += dy * spring / degree(a);
            vx[b] -= dx * spring / degree(b);
            vy[b] -= dy * spring / degree(b);
        }
        double speed = 0;
        heads.clear();
        if (pinned >= 0) {
            vx[pinned] = vy[pinned] = 0;
            reserve(pinned);
        }
        for (int i = 0; i < positions.length; i++) {
            if (i == pinned) continue;
            vx[i] = Math.clamp(vx[i] * .79, -28, 28);
            vy[i] = Math.clamp(vy[i] * .79, -28, 28);
            positions[i][0] += vx[i];
            positions[i][1] += vy[i];
            separate(i, pinned);
            reserve(i);
            speed = Math.max(speed, Math.abs(vx[i]) + Math.abs(vy[i]));
        }
        if (speed < .025 || --remaining == 0) {
            remaining = 0;
            Arrays.fill(vx, 0);
            Arrays.fill(vy, 0);
        }
    }

    private void separate(int i, int pinned) {
        var p = positions[i];
        int x = grid(p[0]), y = grid(p[1]);
        for (int a = x - 1; a <= x + 1; a++) for (int b = y - 1; b <= y + 1; b++) {
            for (int h = heads.get(cell(a, b)); h != 0; h = nextInCell[h - 1]) {
                int j = h - 1;
                var q = positions[j];
                double dx = p[0] - q[0], dy = p[1] - q[1];
                double square = dx * dx + dy * dy;
                if (square >= REACH * REACH) continue;
                double d = Math.sqrt(square);
                if (d < .001) { dx = 1; dy = 0; d = 1; }
                double share = j == pinned ? 1 : .5;
                double push = Math.max(0, GAP - d) * share / d;
                double repel = (REACH - d) * .045 * share / d;
                p[0] += dx * push;
                p[1] += dy * push;
                vx[i] += dx * repel;
                vy[i] += dy * repel;
                if (j != pinned) {
                    q[0] -= dx * push;
                    q[1] -= dy * push;
                    vx[j] -= dx * repel;
                    vy[j] -= dy * repel;
                }
            }
        }
    }

    public void reset() {
        var current = graph;
        graph = StorageGraph.EMPTY;
        positions = new double[0][];
        update(current);
    }
}
