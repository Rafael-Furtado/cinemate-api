package br.com.alura.cinemate_api.controller;

import br.com.alura.cinemate_api.integration.GeminiClient;
import br.com.alura.cinemate_api.model.Movie;
import br.com.alura.cinemate_api.repository.MovieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final MovieRepository movies;
    private final GeminiClient gemini;

    public ChatController(MovieRepository movies, GeminiClient gemini) {
        this.movies = movies;
        this.gemini = gemini;
    }

    @PostMapping
    public ChatResponse recommend(@RequestBody ChatRequest request) {
        String message = request.message();
        if (message == null || message.isBlank() || message.length() > 1500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie uma mensagem de até 1500 caracteres.");
        }

        List<Movie> catalog = movies.findAll();
        if (catalog.isEmpty()) {
            return new ChatResponse("O catálogo ainda não tem filmes cadastrados.");
        }

        return new ChatResponse(gemini.recommend(message.strip(), catalog));
    }

    public record ChatRequest(String message) {
    }

    public record ChatResponse(String reply) {
    }
}
