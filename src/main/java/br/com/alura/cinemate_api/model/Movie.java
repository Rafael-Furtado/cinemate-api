package br.com.alura.cinemate_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "movies")
public class Movie {

    @Id
    private Integer id;
    private String name;
    private String description;

    @Column(name = "date_session")
    private LocalDateTime dateSession;

    @Column(name = "cinema_session")
    private String cinemaSession;

    @Column(name = "city_session")
    private String citySession;

    @Column(name = "distance_session")
    private String distanceSession;

    @Column(name = "is_at_streaming")
    private Boolean isAtStreaming;

    @Column(name = "ticket_link")
    private String ticketLink;

    @Column(name = "streaming_link")
    private String streamingLink;

    protected Movie() {
    }

    public Integer getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public LocalDateTime getDateSession() { return dateSession; }
    public String getCinemaSession() { return cinemaSession; }
    public String getCitySession() { return citySession; }
    public String getDistanceSession() { return distanceSession; }
    public Boolean getIsAtStreaming() { return isAtStreaming; }
    public String getTicketLink() { return ticketLink; }
    public String getStreamingLink() { return streamingLink; }
}
