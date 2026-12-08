package br.com.alura.cinemate_api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cinemate-test;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:test-data.sql,classpath:chat-schema.sql",
        "gemini.api-key=test-key",
        "gemini.model=gemini-3.1-flash-lite"
})
@AutoConfigureMockMvc
class CinemateApiApplicationTests {

    private static final String GEMINI_PATH =
            "/v1beta/models/gemini-3.1-flash-lite:generateContent";

    private static final BlockingQueue<StubResponse> RESPONSES = new LinkedBlockingQueue<>();
    private static final BlockingQueue<GeminiRequest> REQUESTS = new LinkedBlockingQueue<>();
    private static final HttpServer GEMINI_SERVER = startGeminiServer();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper jsonMapper;

    @DynamicPropertySource
    static void setGeminiUrl(DynamicPropertyRegistry properties) {
        properties.add("gemini.base-url", () -> "http://127.0.0.1:" + GEMINI_SERVER.getAddress().getPort());
    }

    @AfterEach
    void clearGeminiStub() {
        REQUESTS.clear();
        RESPONSES.clear();
    }

    @AfterAll
    static void stopGeminiStub() {
        GEMINI_SERVER.stop(0);
    }

    @Test
    void listsMovies() throws Exception {
        mvc.perform(get("/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Filme de teste"))
                .andExpect(jsonPath("$[0].description").value("Sinopse do filme"))
                .andExpect(jsonPath("$[0].dateSession").value("2026-11-30T19:30:00"))
                .andExpect(jsonPath("$[0].cinemaSession").value("Cinema Central"))
                .andExpect(jsonPath("$[0].citySession").value("Barra Bonita"))
                .andExpect(jsonPath("$[0].distanceSession").value("2,5 km"))
                .andExpect(jsonPath("$[0].isAtStreaming").value(true))
                .andExpect(jsonPath("$[0].ticketLink").value("https://example.com/ingressos"))
                .andExpect(jsonPath("$[0].streamingLink").value("https://example.com/streaming"));
    }

    @Test
    void listsMovieSessionsWithCinemaAndCity() throws Exception {
        mvc.perform(get("/movie-sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].movieId").value(1))
                .andExpect(jsonPath("$[0].startsAt").value("2026-11-30T19:30:00"))
                .andExpect(jsonPath("$[0].cinema").value("Cinema Central"))
                .andExpect(jsonPath("$[0].city").value("Barra Bonita"))
                .andExpect(jsonPath("$[0].distanceKm").value(2.5))
                .andExpect(jsonPath("$[0].audio").value("Dublado"))
                .andExpect(jsonPath("$[0].ticketLink").value("https://example.com/ingressos"))
                .andExpect(jsonPath("$[0].sourceUrl").value("https://example.com/programacao"));
    }

    @Test
    void recommendsMoviesAndPersistsTheConversation() throws Exception {
        String firstMessage = "Quero ver um filme no cinema.";
        String firstReply = "Veja Filme de teste no Cinema Central.";
        enqueueReply(firstReply);

        String body = mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Quero ver um filme no cinema."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value(firstReply))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        UUID conversationId = UUID.fromString(jsonMapper.readTree(body).path("conversationId").asString());
        GeminiRequest firstRequest = REQUESTS.remove();
        assertEquals("POST", firstRequest.method());
        assertEquals("test-key", firstRequest.apiKey());
        var firstPayload = jsonMapper.readTree(firstRequest.body());
        String catalog = firstPayload.at("/systemInstruction/parts/1/text").asString();
        assertTrue(catalog.contains("Filme de teste"));
        assertTrue(catalog.contains("https://example.com/ingressos"));
        assertTrue(catalog.contains("https://example.com/streaming"));
        assertEquals(firstMessage, firstPayload.at("/contents/0/parts/0/text").asString());

        String nextMessage = "E em qual cidade fica?";
        String nextReply = "Fica em Barra Bonita.";
        enqueueReply(nextReply);
        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conversationId":"%s","message":"E em qual cidade fica?"}
                                """.formatted(conversationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value(conversationId.toString()))
                .andExpect(jsonPath("$.reply").value(nextReply));

        var nextPayload = jsonMapper.readTree(REQUESTS.remove().body());
        assertEquals("user", nextPayload.at("/contents/0/role").asString());
        assertEquals(firstMessage, nextPayload.at("/contents/0/parts/0/text").asString());
        assertEquals("model", nextPayload.at("/contents/1/role").asString());
        assertEquals(firstReply, nextPayload.at("/contents/1/parts/0/text").asString());
        assertEquals(nextMessage, nextPayload.at("/contents/2/parts/0/text").asString());

        mvc.perform(get("/chat/{conversationId}", conversationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].message").value(firstMessage))
                .andExpect(jsonPath("$[0].reply").value(firstReply))
                .andExpect(jsonPath("$[1].message").value(nextMessage))
                .andExpect(jsonPath("$[1].reply").value(nextReply));
    }

    @Test
    void reportsGeminiQuotaErrors() throws Exception {
        RESPONSES.add(new StubResponse(429, """
                {"error":{"code":429,"status":"RESOURCE_EXHAUSTED","message":"Quota exceeded"}}
                """));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Quero assistir uma comédia."}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value("Limite do Gemini atingido."));
    }

    @Test
    void rejectsBlankMessages() throws Exception {
        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":" "}
                                """))
                .andExpect(status().isBadRequest());
    }

    private static void enqueueReply(String reply) {
        RESPONSES.add(new StubResponse(200, """
                {"candidates":[{"content":{"role":"model","parts":[{"text":"%s"}]},"finishReason":"STOP"}]}
                """.formatted(reply)));
    }

    private static HttpServer startGeminiServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(GEMINI_PATH, exchange -> {
                try (exchange) {
                    REQUESTS.add(new GeminiRequest(
                            exchange.getRequestMethod(),
                            exchange.getRequestHeaders().getFirst("x-goog-api-key"),
                            new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
                    ));
                    StubResponse response = RESPONSES.poll();
                    if (response == null) {
                        response = new StubResponse(500, "{}");
                    }

                    byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(response.status(), body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("Falha ao iniciar o servidor de teste do Gemini.", exception);
        }
    }

    private record StubResponse(int status, String body) {
    }

    private record GeminiRequest(String method, String apiKey, String body) {
    }
}
