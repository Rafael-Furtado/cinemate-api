package br.com.alura.cinemate_api.repository;

import br.com.alura.cinemate_api.model.MovieSession;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface MovieSessionRepository extends Repository<MovieSession, Integer> {

    List<MovieSession> findAll();
}
