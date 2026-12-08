package br.com.alura.cinemate_api.service;

import br.com.alura.cinemate_api.integration.GeminiClient;
import br.com.alura.cinemate_api.model.ChatTurn;
import br.com.alura.cinemate_api.model.Movie;
import br.com.alura.cinemate_api.repository.ChatRepository;
import br.com.alura.cinemate_api.repository.MovieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private static final int CONTEXT_TURNS = 6;

    private final ChatRepository chats;
    private final MovieRepository movies;
    private final GeminiClient gemini;

    public ChatService(ChatRepository chats, MovieRepository movies, GeminiClient gemini) {
        this.chats = chats;
        this.movies = movies;
        this.gemini = gemini;
    }

    @Transactional
    public ChatResponse send(UUID conversationId, String message) {
        List<ChatTurn> context = List.of();
        if (conversationId == null) {
            conversationId = UUID.randomUUID();
            chats.createConversation(conversationId);
        } else {
            if (!chats.lockConversation(conversationId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversa não encontrada.");
            }
            context = chats.findRecentTurns(conversationId, CONTEXT_TURNS);
        }

        List<Movie> catalog = movies.findAll();
        String reply = catalog.isEmpty()
                ? "O catálogo ainda não tem filmes cadastrados."
                : gemini.recommend(message, catalog, context);
        chats.saveTurn(conversationId, message, reply);
        return new ChatResponse(conversationId, reply);
    }

    public List<ChatTurn> history(UUID conversationId) {
        List<ChatTurn> turns = chats.findHistory(conversationId);
        if (turns.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversa não encontrada.");
        }
        return turns;
    }

    public record ChatResponse(UUID conversationId, String reply) {
    }
}
