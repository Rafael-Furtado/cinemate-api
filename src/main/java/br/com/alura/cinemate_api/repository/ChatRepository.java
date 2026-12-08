package br.com.alura.cinemate_api.repository;

import br.com.alura.cinemate_api.model.ChatTurn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ChatRepository {

    private final JdbcClient jdbc;

    public ChatRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void createConversation(UUID conversationId) {
        jdbc.sql("INSERT INTO chat_conversations (id) VALUES (:id)")
                .param("id", conversationId)
                .update();
    }

    public boolean lockConversation(UUID conversationId) {
        return jdbc.sql("SELECT id FROM chat_conversations WHERE id = :id FOR UPDATE")
                .param("id", conversationId)
                .query(UUID.class)
                .optional()
                .isPresent();
    }

    public List<ChatTurn> findRecentTurns(UUID conversationId, int limit) {
        return jdbc.sql("""
                        SELECT message, reply FROM chat_turns
                        WHERE conversation_id = :id ORDER BY id DESC LIMIT :limit
                        """)
                .param("id", conversationId)
                .param("limit", limit)
                .query(ChatTurn.class)
                .list()
                .reversed();
    }

    public List<ChatTurn> findHistory(UUID conversationId) {
        return jdbc.sql("SELECT message, reply FROM chat_turns WHERE conversation_id = :id ORDER BY id")
                .param("id", conversationId)
                .query(ChatTurn.class)
                .list();
    }

    public void saveTurn(UUID conversationId, String message, String reply) {
        jdbc.sql("""
                        INSERT INTO chat_turns (conversation_id, message, reply)
                        VALUES (:id, :message, :reply)
                        """)
                .param("id", conversationId)
                .param("message", message)
                .param("reply", reply)
                .update();
    }
}
