package com.itdesk.data;

import com.itdesk.model.Comment;
import com.itdesk.model.HistoryEntry;
import com.itdesk.model.Token;
import com.itdesk.model.User;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Keeps everything in memory. Used directly by the unit tests and as the base of FileDataStore. */
public class InMemoryDataStore implements DataStore {
    protected final Map<String, User> users = new LinkedHashMap<>();
    protected final Map<String, Token> tokens = new LinkedHashMap<>();
    protected final List<HistoryEntry> history = new ArrayList<>();
    protected final List<Comment> comments = new ArrayList<>();

    @Override
    public List<User> getUsers() { return new ArrayList<>(users.values()); }

    @Override
    public Optional<User> findUser(String userId) {
        return Optional.ofNullable(userId == null ? null : users.get(userId.trim().toLowerCase()));
    }

    @Override
    public void saveUser(User user) { users.put(user.getUserId().toLowerCase(), user); }

    @Override
    public List<Token> getTokens() { return new ArrayList<>(tokens.values()); }

    @Override
    public Optional<Token> findToken(String tokenNo) { return Optional.ofNullable(tokens.get(tokenNo)); }

    @Override
    public void saveToken(Token token) { tokens.put(token.getTokenNo(), token); }

    @Override
    public int lastTokenSequence(int year) {
        String prefix = "TKN-" + year + "-";
        int max = 0;
        for (String no : tokens.keySet()) {
            if (no.startsWith(prefix)) {
                max = Math.max(max, Integer.parseInt(no.substring(prefix.length())));
            }
        }
        return max;
    }

    @Override
    public List<HistoryEntry> getHistory(String tokenNo) {
        List<HistoryEntry> result = new ArrayList<>();
        for (HistoryEntry h : history) {
            if (h.getTokenNo().equals(tokenNo)) {
                result.add(h);
            }
        }
        return result;
    }

    @Override
    public void addHistory(HistoryEntry entry) { history.add(entry); }

    @Override
    public List<Comment> getComments(String tokenNo) {
        List<Comment> result = new ArrayList<>();
        for (Comment c : comments) {
            if (c.getTokenNo().equals(tokenNo)) {
                result.add(c);
            }
        }
        return result;
    }

    @Override
    public void addComment(Comment comment) { comments.add(comment); }
}
