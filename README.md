# Cinemate API

API Spring Boot para listar filmes e sessões do Cinemate e recomendar filmes com o Gemini. Requer JDK 25 e usa o PostgreSQL do projeto original, com as tabelas `movies` e `movies_sessions` já existentes. A aplicação lê essas tabelas. Na inicialização, ela prepara as tabelas do chat com o SQL de `src/main/resources/chat-schema.sql`. Se o usuário do banco não puder criar tabelas, execute esse SQL com uma conta autorizada e defina `SPRING_SQL_INIT_MODE=never` ao iniciar a API.

## Executar no Windows

No PowerShell, dentro da pasta `cinemate-api`, ajuste os valores conforme a configuração do seu PostgreSQL.

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/cinemate"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "sua-senha"
$env:GEMINI_API_KEY = "sua-chave"
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS, exporte as mesmas variáveis e execute `./mvnw spring-boot:run`.

Abra [http://localhost:8080/](http://localhost:8080/) para conversar com o CineMate. O Spring Boot serve o frontend a partir de `src/main/resources/static`. O JavaScript chama a própria API em `/chat`.

Clique em **Novo chat** para iniciar uma conversa. **Enter** envia e **Shift+Enter** quebra a linha. A conversa entra no histórico do navegador após a primeira resposta. Os títulos e os identificadores ficam no navegador atual. As mensagens ficam no PostgreSQL e são recuperadas pela API ao abrir uma conversa salva.

Abra o [Swagger UI](http://localhost:8080/swagger-ui/index.html) para testar as rotas.

| Método | Rota | Tabela |
| --- | --- | --- |
| GET | `/movies` | `movies` |
| GET | `/movie-sessions` | `movies_sessions` |
| POST | `/chat` | `movies`, `chat_conversations`, `chat_turns` |
| GET | `/chat/{conversationId}` | `chat_turns` |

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

A primeira resposta traz `reply` e um `conversationId`. Guarde esse ID no front-end. Na próxima mensagem, envie o mesmo ID em `POST /chat`.

```json
{
  "conversationId": "a68ae5af-ec17-46cc-8ec1-d5e03582e123",
  "message": "E qual fica mais perto de Barra Bonita?"
}
```

Troque o UUID do exemplo pelo ID retornado pela sua API. Use `GET /chat/{conversationId}` para carregar o histórico em ordem, com `message` e `reply` em cada item. Na versão sem login, o UUID dá acesso à conversa e deve ser mantido privado.

O Cinemate salva cada pergunta com sua resposta no PostgreSQL. A cada envio, o SDK Java do Gemini recebe o catálogo atual, incluindo os links de ingresso e streaming, e até seis pares anteriores da conversa. O histórico completo fica disponível pela rota de leitura. Se a cota do Gemini for atingida, a API devolve HTTP 429.

O modelo padrão é `gemini-3.1-flash-lite`. Para usar outro modelo compatível, defina `GEMINI_MODEL`. [Documentação da API Gemini](https://ai.google.dev/api/generate-content) · [Preços do Gemini](https://ai.google.dev/gemini-api/docs/pricing?hl=pt-br)

## Código e testes

Em `src/main/java/br/com/alura/cinemate_api`, os controllers recebem as requisições, os repositories fazem as consultas com Spring Data JPA e os models mapeiam as colunas do banco. O `GeminiClient` monta a requisição e interpreta a resposta do Gemini.

Execute `.\mvnw.cmd test` no Windows ou `./mvnw test` no Linux ou macOS. Os testes usam H2 em memória e conferem as respostas JSON das rotas. A chamada ao Gemini é simulada nos testes.
