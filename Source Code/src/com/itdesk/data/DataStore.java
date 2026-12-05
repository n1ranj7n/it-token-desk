package com.itdesk.data;

import com.itdesk.model.Comment;
import com.itdesk.model.HistoryEntry;
import com.itdesk.model.Token;
import com.itdesk.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Persistence interface. Services depend only on this interface, never on how data is stored,
 * which keeps coupling between the service layer and the storage layer low.
 * Maps to the DFD data stores: D1 Users, D2 Tokens, D3 Token History, D4 Comments.
 */
public interface DataStore {
    List<User> getUsers();

    Optional<User> findUser(String userId);

    void saveUser(User user);

    List<Token> getTokens();

    Optional<Token> findToken(String tokenNo);

    void saveToken(Token token);

    /** Highest token sequence number already used in the given year (0 if none). */
    int lastTokenSequence(int year);

    List<HistoryEntry> getHistory(String tokenNo);

    void addHistory(HistoryEntry entry);

    List<Comment> getComments(String tokenNo);

    void addComment(Comment comment);
}
