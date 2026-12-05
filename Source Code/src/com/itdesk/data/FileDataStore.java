package com.itdesk.data;

import com.itdesk.model.Category;
import com.itdesk.model.Comment;
import com.itdesk.model.Department;
import com.itdesk.model.Employee;
import com.itdesk.model.HistoryEntry;
import com.itdesk.model.ITManager;
import com.itdesk.model.Priority;
import com.itdesk.model.Role;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Stores data as tab-separated text files in a "data" folder next to the application:
 * users.tsv, tokens.tsv, history.tsv and comments.tsv. Every change is written straight to disk.
 * No database driver or external library is needed.
 */
public class FileDataStore extends InMemoryDataStore {
    private final Path dir;

    public FileDataStore(Path dir) {
        this.dir = dir;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        load();
    }

    public boolean isEmpty() { return users.isEmpty(); }

    @Override
    public void saveUser(User user) {
        super.saveUser(user);
        writeUsers();
    }

    @Override
    public void saveToken(Token token) {
        super.saveToken(token);
        writeTokens();
    }

    @Override
    public void addHistory(HistoryEntry entry) {
        super.addHistory(entry);
        List<String> lines = new ArrayList<>();
        for (HistoryEntry h : history) {
            lines.add(join(h.getTokenNo(), str(h.getTimestamp()), h.getActorId(),
                    h.getFromStatus() == null ? "" : h.getFromStatus().name(),
                    h.getToStatus().name(), h.getRemark()));
        }
        write("history.tsv", lines);
    }

    @Override
    public void addComment(Comment comment) {
        super.addComment(comment);
        List<String> lines = new ArrayList<>();
        for (Comment c : comments) {
            lines.add(join(c.getTokenNo(), c.getAuthorId(), str(c.getTimestamp()), c.getText()));
        }
        write("comments.tsv", lines);
    }

    // ---------- writing ----------

    private void writeUsers() {
        List<String> lines = new ArrayList<>();
        for (User u : users.values()) {
            String skills = "";
            if (u instanceof Technician) {
                List<String> names = new ArrayList<>();
                for (Category c : ((Technician) u).getSkills()) {
                    names.add(c.name());
                }
                skills = String.join(",", names);
            }
            lines.add(join(u.getRole().name(), u.getUserId(), u.getName(), u.getDepartment().name(),
                    u.getPasswordHash(), u.getSalt(), String.valueOf(u.getFailedAttempts()),
                    String.valueOf(u.isLocked()), String.valueOf(u.isActive()), skills));
        }
        write("users.tsv", lines);
    }

    private void writeTokens() {
        List<String> lines = new ArrayList<>();
        for (Token t : tokens.values()) {
            lines.add(join(t.getTokenNo(), t.getTitle(), t.getDescription(), t.getCategory().name(),
                    t.getDepartment().name(), t.getRaisedBy(), String.valueOf(t.getImpact()),
                    String.valueOf(t.getUrgency()), str(t.getCreatedAt()), t.getPriority().name(),
                    t.getStatus().name(), t.getAssignedTo(), str(t.getSlaDeadline()), str(t.getResolvedAt()),
                    str(t.getClosedAt()), String.valueOf(t.isEscalated()), t.getResolutionNote(),
                    t.getHoldReason(), String.valueOf(t.getRating()), String.valueOf(t.getReopenCount())));
        }
        write("tokens.tsv", lines);
    }

    private void write(String file, List<String> lines) {
        try {
            Files.write(dir.resolve(file), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save " + file, e);
        }
    }

    // ---------- reading ----------

    private void load() {
        for (String[] f : read("users.tsv")) {
            Role role = Role.valueOf(f[0]);
            User u;
            if (role == Role.TECHNICIAN) {
                Set<Category> skills = EnumSet.noneOf(Category.class);
                if (!f[9].isEmpty()) {
                    for (String s : f[9].split(",")) {
                        skills.add(Category.valueOf(s));
                    }
                }
                u = new Technician(f[1], f[2], skills);
            } else if (role == Role.IT_MANAGER) {
                u = new ITManager(f[1], f[2]);
            } else {
                u = new Employee(f[1], f[2], Department.valueOf(f[3]));
            }
            u.setCredentials(f[4], f[5]);
            u.setFailedAttempts(Integer.parseInt(f[6]));
            u.setLocked(Boolean.parseBoolean(f[7]));
            u.setActive(Boolean.parseBoolean(f[8]));
            users.put(u.getUserId().toLowerCase(), u);
        }
        for (String[] f : read("tokens.tsv")) {
            Token t = new Token(f[0], f[1], f[2], Category.valueOf(f[3]), Department.valueOf(f[4]), f[5],
                    Integer.parseInt(f[6]), Integer.parseInt(f[7]), time(f[8]));
            t.setPriority(Priority.valueOf(f[9]));
            t.setStatus(TokenStatus.valueOf(f[10]));
            t.setAssignedTo(nullIfEmpty(f[11]));
            t.setSlaDeadline(time(f[12]));
            t.setResolvedAt(time(f[13]));
            t.setClosedAt(time(f[14]));
            t.setEscalated(Boolean.parseBoolean(f[15]));
            t.setResolutionNote(nullIfEmpty(f[16]));
            t.setHoldReason(nullIfEmpty(f[17]));
            t.setRating(Integer.parseInt(f[18]));
            t.setReopenCount(Integer.parseInt(f[19]));
            tokens.put(t.getTokenNo(), t);
        }
        for (String[] f : read("history.tsv")) {
            history.add(new HistoryEntry(f[0], time(f[1]), f[2],
                    f[3].isEmpty() ? null : TokenStatus.valueOf(f[3]), TokenStatus.valueOf(f[4]), f[5]));
        }
        for (String[] f : read("comments.tsv")) {
            comments.add(new Comment(f[0], f[1], f[3], time(f[2])));
        }
    }

    private List<String[]> read(String file) {
        List<String[]> rows = new ArrayList<>();
        Path p = dir.resolve(file);
        if (!Files.exists(p)) {
            return rows;
        }
        try {
            for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                if (line.isEmpty()) {
                    continue;
                }
                String[] raw = line.split("\t", -1);
                for (int i = 0; i < raw.length; i++) {
                    raw[i] = unescape(raw[i]);
                }
                rows.add(raw);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        return rows;
    }

    // ---------- helpers ----------

    private static String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append('\t');
            }
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n");
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String str(LocalDateTime t) { return t == null ? "" : t.toString(); }

    private static LocalDateTime time(String s) { return s == null || s.isEmpty() ? null : LocalDateTime.parse(s); }

    private static String nullIfEmpty(String s) { return s == null || s.isEmpty() ? null : s; }
}
