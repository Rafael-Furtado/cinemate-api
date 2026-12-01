package br.com.alura.cinemate_api.controller;

import br.com.alura.cinemate_api.model.MovieSession;
import br.com.alura.cinemate_api.repository.MovieSessionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/movie-sessions")
public class MovieSessionController {

    private final MovieSessionRepository repository;

    public MovieSessionController(MovieSessionRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<MovieSession> listMovieSessions() {
        return repository.findAll();
    }
}
