import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Remember every answer (app/Store.java): one JSON line per answer in a file. The JDK has no database built in; at work
 *  the same three methods talk to PostgreSQL through JDBC or Spring Data, and the rest of the app does not change. */
public class Store {
    private final Path file;
    private long next;

    public Store(String path) throws IOException {
        file = Path.of(path);
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        if (!Files.exists(file)) Files.createFile(file);
        next = Files.readAllLines(file, StandardCharsets.UTF_8).size() + 1;
    }

    /** The folder of this store (other files of the app, like the webhook events, live next to it). */
    public Path dir() { return file.toAbsolutePath().getParent(); }

    /** Save one answer: the checked input, the output and the time. Returns its id. */
    public synchronized long add(Map<String, Object> in, Map<String, Object> out) throws IOException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", next); row.put("at", System.currentTimeMillis()); row.put("input", in); row.put("output", out);
        row.put("label", String.valueOf(out.get("label")));
        Files.writeString(file, Json.str(row) + "\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        return next++;
    }

    /** The newest n answers, newest first. */
    @SuppressWarnings("unchecked")
    public synchronized List<Map<String, Object>> recent(int n) throws IOException {
        List<String> l = Files.readAllLines(file, StandardCharsets.UTF_8); List<Map<String, Object>> out = new ArrayList<>();
        for (int i = l.size() - 1; i >= 0 && out.size() < n; i--) out.add((Map<String, Object>) Json.parse(l.get(i)));
        return out;
    }

    /** How many answers were saved (label null = all). */
    public synchronized long count(String label) throws IOException {
        if (label == null) return Files.readAllLines(file, StandardCharsets.UTF_8).size();
        long n = 0;
        for (Map<String, Object> r : recent(Integer.MAX_VALUE)) if (label.equals(r.get("label"))) n++;   // plain text: a label is never a pattern
        return n;
    }
}
