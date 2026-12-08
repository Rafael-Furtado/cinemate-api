package br.com.alura.cinemate_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "movies_sessions")
public class MovieSession {

    @Id
    private Integer id;

    @Column(name = "movie_id")
    private Integer movieId;

    @Column(name = "starts_at")
    private LocalDateTime startsAt;

    private String cinema;
    private String city;

    @Column(name = "distance_km")
    private Double distanceKm;

    private String audio;

    @Column(name = "ticket_link")
    private String ticketLink;

    @Column(name = "source_url")
    private String sourceUrl;

    protected MovieSession() {
    }

    public Integer getId() { return id; }
    public Integer getMovieId() { return movieId; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public String getCinema() { return cinema; }
    public String getCity() { return city; }
    public Double getDistanceKm() { return distanceKm; }
    public String getAudio() { return audio; }
    public String getTicketLink() { return ticketLink; }
    public String getSourceUrl() { return sourceUrl; }
}
