package ru.saydov.task;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Solution {

    private static final String OUTPUT_PATH = "output.txt";

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            throw new IOException("Использование: java -jar solution.jar <путь к файлу>");
        }

        var start = System.currentTimeMillis();
        var groups = groupLines(Path.of(args[0]));

        var multiCount = (int) groups.stream().filter(g -> g.size() > 1).count();
        groups.sort(Comparator.<List<String>>comparingInt(List::size).reversed());

        writeOutput(groups, multiCount);

        System.out.println("Число групп с более чем одним элементом: " + multiCount);
        System.out.println("Время выполнения: " + (System.currentTimeMillis() - start) + " мс");
    }

    private static List<List<String>> groupLines(Path path) throws IOException {
        var uf = new UnionFind();
        var seen = new HashSet<String>();
        var validLines = new ArrayList<String>();
        var columnIndex = new HashMap<Integer, Map<String, Integer>>();

        try (var reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!seen.add(line)) {
                    continue;
                }
                if (!isValidLine(line)) {
                    continue;
                }

                var lineIdx = validLines.size();
                validLines.add(line);

                var columns = line.split(";", -1);
                for (var col = 0; col < columns.length; col++) {
                    var raw = columns[col];
                    if (raw.isEmpty()) {
                        continue;
                    }

                    var value = raw.charAt(0) == '"' ? raw.substring(1, raw.length() - 1) : raw;
                    if (value.isEmpty()) {
                        continue;
                    }

                    var prev = columnIndex.computeIfAbsent(col, k -> new HashMap<>())
                            .putIfAbsent(value, lineIdx);

                    if (prev != null) {
                        uf.union(lineIdx, prev);
                    }
                }
            }
        }

        seen.clear();
        columnIndex.clear();

        return collectGroups(uf, validLines);
    }

    private static boolean isValidLine(String line) {
        var pos = 0;
        while (pos <= line.length()) {
            var sep = line.indexOf(';', pos);
            if (sep < 0) sep = line.length();

            if (sep > pos) {
                if (line.charAt(pos) == '"') {
                    if (sep - pos < 2 || line.charAt(sep - 1) != '"') return false;
                    for (var i = pos + 1; i < sep - 1; i++) {
                        if (line.charAt(i) == '"') return false;
                    }
                } else {
                    for (var i = pos; i < sep; i++) {
                        if (line.charAt(i) == '"') return false;
                    }
                }
            }

            pos = sep + 1;
        }
        return true;
    }

    private static List<List<String>> collectGroups(UnionFind uf, List<String> lines) {
        var groups = new HashMap<Integer, List<String>>();

        for (var i = 0; i < lines.size(); i++) {
            groups.computeIfAbsent(uf.find(i), k -> new ArrayList<>()).add(lines.get(i));
        }

        return new ArrayList<>(groups.values());
    }

    private static void writeOutput(List<List<String>> groups, int multiCount) throws IOException {
        try (var writer = Files.newBufferedWriter(Path.of(OUTPUT_PATH))) {
            writer.write("Число групп с более чем одним элементом: " + multiCount);
            writer.newLine();

            var groupNumber = 1;
            for (var group : groups) {
                writer.newLine();
                writer.write("Группа " + groupNumber++);
                writer.newLine();

                for (var line : group) {
                    writer.write(line);
                    writer.newLine();
                }
            }
        }
    }

    private static final class UnionFind {

        private static final int DEFAULT_CAPACITY = 1024;

        private int[] parent;

        private int[] rank;

        UnionFind() {
            this(DEFAULT_CAPACITY);
        }

        UnionFind(int initialCapacity) {
            parent = new int[initialCapacity];
            rank = new int[initialCapacity];
            for (var i = 0; i < initialCapacity; i++) {
                parent[i] = i;
            }
        }

        int find(int x) {
            ensureCapacity(x + 1);
            while (parent[x] != x) {
                parent[x] = parent[parent[x]];
                x = parent[x];
            }
            return x;
        }

        /**
         * Объединяет множества, содержащие элементы {@code a} и {@code b}.
         *
         * <p>Меньшее по рангу дерево подвешивается к большему,
         * что гарантирует логарифмическую высоту.
         *
         * @param a индекс первого элемента
         * @param b индекс второго элемента
         */
        void union(int a, int b) {
            var rootA = find(a);
            var rootB = find(b);
            if (rootA == rootB) {
                return;
            }

            if (rank[rootA] < rank[rootB]) {
                var temp = rootA;
                rootA = rootB;
                rootB = temp;
            }

            parent[rootB] = rootA;
            if (rank[rootA] == rank[rootB]) rank[rootA]++;
        }

        private void ensureCapacity(int minCapacity) {
            if (minCapacity <= parent.length) {
                return;
            }

            var newCapacity = Math.max(minCapacity, parent.length + (parent.length >> 1));
            var oldLength = parent.length;

            parent = Arrays.copyOf(parent, newCapacity);
            rank = Arrays.copyOf(rank, newCapacity);

            for (var i = oldLength; i < newCapacity; i++) {
                parent[i] = i;
            }
        }
    }
}
