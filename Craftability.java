package com.gearchecklist.view;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Decide si una receta se puede fabricar con lo que hay en el inventario.
 * Cada ingrediente necesita un ítem de su conjunto, y cada ítem del inventario se gasta una vez por cantidad.
 * Se resuelve como flujo máximo, así que no falla por el orden en que se revisan los ingredientes. Pura.
 */
public final class Craftability {

    private Craftability() {
    }

    /**
     * @param slots     por cada ingrediente de la receta, los ids que sirven para ese ingrediente
     * @param inventory cantidad de cada id que tiene el jugador
     */
    public static boolean canCraft(List<Set<String>> slots, Map<String, Integer> inventory) {
        int n = slots.size();
        if (n == 0) {
            return false;
        }
        List<String> items = new ArrayList<>();
        Map<String, Integer> index = new HashMap<>();
        for (Set<String> slot : slots) {
            for (String id : slot) {
                if (inventory.getOrDefault(id, 0) > 0 && !index.containsKey(id)) {
                    index.put(id, items.size());
                    items.add(id);
                }
            }
        }
        int m = items.size();
        int nodes = n + m + 2;
        int source = 0;
        int sink = nodes - 1;
        int[][] capacity = new int[nodes][nodes];
        for (int i = 0; i < n; i++) {
            capacity[source][1 + i] = 1;
            for (String id : slots.get(i)) {
                Integer j = index.get(id);
                if (j != null) {
                    capacity[1 + i][1 + n + j] = 1;
                }
            }
        }
        for (int j = 0; j < m; j++) {
            capacity[1 + n + j][sink] = inventory.get(items.get(j));
        }

        int flow = 0;
        while (true) {
            int[] parent = new int[nodes];
            Arrays.fill(parent, -1);
            parent[source] = source;
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(source);
            while (!queue.isEmpty() && parent[sink] == -1) {
                int u = queue.poll();
                for (int v = 0; v < nodes; v++) {
                    if (parent[v] == -1 && capacity[u][v] > 0) {
                        parent[v] = u;
                        queue.add(v);
                    }
                }
            }
            if (parent[sink] == -1) {
                break;
            }
            int bottleneck = Integer.MAX_VALUE;
            for (int v = sink; v != source; v = parent[v]) {
                bottleneck = Math.min(bottleneck, capacity[parent[v]][v]);
            }
            for (int v = sink; v != source; v = parent[v]) {
                capacity[parent[v]][v] -= bottleneck;
                capacity[v][parent[v]] += bottleneck;
            }
            flow += bottleneck;
        }
        return flow == n;
    }
}
