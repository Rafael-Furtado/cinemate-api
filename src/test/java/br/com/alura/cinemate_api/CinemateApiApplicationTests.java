package br.com.alura.cinemate_api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cinemate-test;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:test-data.sql",
        "gemini.api-key=test-key",
        "gemini.model=gemini-3.1-flash-lite"
})
@AutoConfigureMockMvc
class CinemateApiApplicationTests {

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MockRestServiceServer geminiServer;

    @AfterEach
    void resetGeminiServer() {
        geminiServer.reset();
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
    void recommendsMoviesUsingTheCatalog() throws Exception {
        geminiServer.expect(requestTo(GEMINI_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.contents[0].parts[0].text").value(containsString("Filme de teste")))
                .andExpect(MockRestRequestMatchers.jsonPath("$.contents[0].parts[0].text").value(not(containsString("https://example.com"))))
                .andExpect(MockRestRequestMatchers.jsonPath("$.contents[0].parts[1].text").value(containsString("filme no cinema")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"Veja Filme de teste no Cinema Central."}]}}]}
                        """, MediaType.APPLICATION_JSON));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Quero ver um filme no cinema."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Veja Filme de teste no Cinema Central."));
        geminiServer.verify();
    }

    @Test
    void reportsGeminiQuotaErrors() throws Exception {
        geminiServer.expect(requestTo(GEMINI_URL))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Quero assistir uma comédia."}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value("Limite do Gemini atingido."));
        geminiServer.verify();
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

    @TestConfiguration(proxyBeanMethods = false)
    static class GeminiTestConfiguration {

        private final RestClient.Builder builder = RestClient.builder();
        private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        @Bean
        RestClient.Builder geminiTestRestClientBuilder() {
            return builder;
        }

        @Bean
        MockRestServiceServer geminiServer() {
            return server;
        }
    }
}
