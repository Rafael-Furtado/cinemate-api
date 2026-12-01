package br.com.alura.cinemate_api.repository;

import br.com.alura.cinemate_api.model.Movie;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface MovieRepository extends Repository<Movie, Integer> {

    List<Movie> findAll();
}
