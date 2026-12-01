# Cinemate API

API Spring Boot para listar filmes e sessões do Cinemate e recomendar filmes com o Gemini. Requer JDK 25 e usa o PostgreSQL do projeto original, com as tabelas `movies` e `movies_sessions` já existentes. A aplicação lê essas tabelas e deixa o esquema sob controle do banco.

## Executar no Windows

No PowerShell, dentro da pasta `cinemate-api`, ajuste os valores conforme a configuração do seu PostgreSQL.

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/cinemate"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "sua-senha"
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS, exporte as mesmas variáveis e execute `./mvnw spring-boot:run`.

Abra o [Swagger UI](http://localhost:8080/swagger-ui/index.html) para testar as rotas.

| Método | Rota | Tabela |
| --- | --- | --- |
| GET | `/movies` | `movies` |
| GET | `/movie-sessions` | `movies_sessions` |
| POST | `/chat` | `movies` |

## Testar o chat no Swagger

Configure a chave em uma variável de ambiente antes de iniciar a API.

```powershell
$env:GEMINI_API_KEY = "sua-chave"
```

No Swagger UI, abra `POST /chat`, clique em **Try it out** e envie, por exemplo:

```json
{
  "message": "Quero ver um filme de ação com comédia de super-heróis no cinema."
}
```

A API devolve a recomendação no campo `reply`. Cada requisição é independente, então inclua os critérios relevantes na mensagem. A API consulta o catálogo e envia ao Gemini título, sinopse, cinema, cidade, horário e disponibilidade no streaming de cada filme. Ela faz uma chamada a `generateContent` com até 512 tokens de saída e devolve HTTP 429 se a cota do Gemini for atingida.

O modelo padrão é `gemini-3.1-flash-lite`. Para usar outro modelo compatível, defina `GEMINI_MODEL`. [Documentação da API Gemini](https://ai.google.dev/api/generate-content) · [Preços do Gemini](https://ai.google.dev/gemini-api/docs/pricing?hl=pt-br)

## Código e testes

Em `src/main/java/br/com/alura/cinemate_api`, os controllers recebem as requisições, os repositories fazem as consultas com Spring Data JPA e os models mapeiam as colunas do banco. O `GeminiClient` monta a requisição e interpreta a resposta do Gemini.

Execute `.\mvnw.cmd test` no Windows ou `./mvnw test` no Linux ou macOS. Os testes usam H2 em memória e conferem as respostas JSON das rotas. A chamada ao Gemini é simulada nos testes.
