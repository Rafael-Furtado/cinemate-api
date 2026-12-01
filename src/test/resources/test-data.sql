CREATE TABLE movies (
    id INTEGER PRIMARY KEY,
    name VARCHAR(200),
    description TEXT,
    date_session TIMESTAMP,
    cinema_session VARCHAR(200),
    city_session VARCHAR(200),
    distance_session VARCHAR(30),
    is_at_streaming BOOLEAN,
    ticket_link TEXT,
    streaming_link TEXT
);

CREATE TABLE movies_sessions (
    id INTEGER PRIMARY KEY,
    movie_id INTEGER REFERENCES movies(id),
    starts_at TIMESTAMP,
    cinema VARCHAR(200),
    city VARCHAR(200),
    distance_km DOUBLE PRECISION,
    audio VARCHAR(100),
    ticket_link TEXT,
    source_url TEXT
);

INSERT INTO movies VALUES (
    1, 'Filme de teste', 'Sinopse do filme', '2026-11-30 19:30:00',
    'Cinema Central', 'Barra Bonita', '2,5 km', TRUE,
    'https://example.com/ingressos', 'https://example.com/streaming'
);

INSERT INTO movies_sessions VALUES (
    10, 1, '2026-11-30 19:30:00', 'Cinema Central', 'Barra Bonita', 2.5,
    'Dublado', 'https://example.com/ingressos', 'https://example.com/programacao'
);
