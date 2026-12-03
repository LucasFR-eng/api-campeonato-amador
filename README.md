# Várzea API: gestão de campeonatos amadores

Projeto Final de Back-end (API REST), SATC, 2026/2.

API REST para organizar campeonatos amadores de futebol: inscrição de times,
elenco de jogadores, tabela de partidas e resultados.

> **Status:** E3 concluída. CRUD completo de Campeonato, Time, Jogador,
> Inscrição e Partida, com validação, tratamento de erros, paginação, filtros e
> ordenação, mais a carta-desafio (idempotência na inscrição, issue #1).

---

## Tema

**Esportes e Atividades Físicas.** A aplicação é um sistema de gestão de
campeonatos amadores (futebol de várzea, society e futsal de bairro).

## Integrantes

| Integrante | Papel (proposta inicial) |
|---|---|
| Kauã Guollo Mazon | Persistência: entidades JPA, mapeamentos, migrations e repositórios |
| Lucas Fernandes Rovaris | Regras de negócio: services, validações e tratamento de erros |
| Vitor Fernandes de Almeida | Camada web: controllers, DTOs, paginação, filtros e ordenação |
| Bruno Pavei Naspolini | Qualidade e documentação: testes, OpenAPI/Swagger, README e evidências |

Os papéis indicam quem lidera cada parte. Todos os integrantes vão commitar em
todas as camadas.

## Problema

Campeonatos amadores costumam ser organizados por grupos de WhatsApp e
planilhas. Os problemas mais comuns são:

- **Inscrições sem controle:** um jogador aparece em dois times do mesmo
  campeonato e ninguém percebe antes do jogo.
- **Tabela feita na mão:** o organizador lança placares numa planilha e erra a
  pontuação, o saldo de gols ou a ordem da classificação.
- **Informação espalhada:** datas, locais e resultados ficam perdidos em
  mensagens, e os times não têm um lugar único para consultar.

A Várzea API centraliza esses dados e aplica as regras do campeonato no
servidor. Assim, qualquer cliente HTTP (site, app ou bot) consulta a mesma
informação, já validada.

## Domínio

O domínio tem cinco conceitos:

- **Campeonato:** uma competição com nome, modalidade, temporada, datas e
  status. O status passa por `INSCRICOES_ABERTAS`, `EM_ANDAMENTO` e
  `ENCERRADO`.
- **Time:** uma equipe amadora com nome, cidade e responsável. Um time pode
  disputar vários campeonatos.
- **Jogador:** uma pessoa que pertence a um time, com CPF, data de nascimento,
  posição e número da camisa.
- **Inscrição:** a participação de um time num campeonato. Liga Campeonato e
  Time (N:N) e guarda a data e a situação da inscrição.
- **Partida:** um jogo entre dois times inscritos no mesmo campeonato, com
  rodada, data, local, placar e status.

### Regras de negócio

1. Nome de time e CPF de jogador são únicos. Uma duplicata retorna `409 Conflict`.
2. Um jogador pertence a um único time por vez.
3. Um time só se inscreve em campeonato com status `INSCRICOES_ABERTAS` e não
   passa do limite de times (`maxTimes`).
4. Uma partida só envolve times inscritos no campeonato dela, e o mandante tem
   que ser diferente do visitante.
5. O placar só é lançado em partida `AGENDADA`, que passa a `FINALIZADA`. Gols
   não podem ser negativos.
6. Não se exclui um time que tenha partidas registradas, para não perder o
   histórico. Nesse caso a API retorna `409 Conflict`.

Regras adicionadas durante a implementação:

7. **Campeonato:** `dataFim` não pode ser anterior a `dataInicio` (`422`); o
   nome é único por temporada (`409`); o status só avança
   (`INSCRICOES_ABERTAS → EM_ANDAMENTO → ENCERRADO`, voltar dá `422`); o
   `maxTimes` não pode ficar menor que o número de inscritos (`422`); campeonato
   com inscrições ou partidas não é excluído (`409`).
8. **Inscrição:** nasce `PENDENTE`; pode ir para `CONFIRMADA` ou `CANCELADA`, e
   `CONFIRMADA` só para `CANCELADA` (outras transições dão `422`). Inscrições
   não canceladas ocupam vaga no `maxTimes`. A regra 4 exige inscrição
   **`CONFIRMADA`** dos dois times.
9. **Jogador:** a camisa é única dentro do time (`409`); trocar o `timeId`
   transfere o jogador.
10. **Time:** não é excluído se tiver jogadores ou inscrições (`409`).
11. **Partida:** só partida `AGENDADA` é remarcada, cancelada ou recebe placar;
    partida `FINALIZADA` não é excluída (`409`).

## Diagrama UML

```mermaid
classDiagram
    direction LR

    class Campeonato {
        Long id
        String nome
        Modalidade modalidade
        Integer temporada
        LocalDate dataInicio
        LocalDate dataFim
        Integer maxTimes
        StatusCampeonato status
    }

    class Time {
        Long id
        String nome
        String cidade
        String responsavel
        String telefoneContato
        LocalDate dataFundacao
    }

    class Jogador {
        Long id
        String nome
        String cpf
        LocalDate dataNascimento
        Posicao posicao
        Integer numeroCamisa
    }

    class Inscricao {
        Long id
        LocalDateTime dataInscricao
        StatusInscricao status
    }

    class Partida {
        Long id
        Integer rodada
        LocalDateTime dataHora
        String local
        Integer golsMandante
        Integer golsVisitante
        StatusPartida status
    }

    class IdempotenciaInscricao {
        Long id
        String chave
        Long timeId
        Long campeonatoId
        String payloadHash
        String resposta
        Long inscricaoId
        LocalDateTime criadoEm
        LocalDateTime expiraEm
    }

    class Modalidade {
        <<enumeration>>
        CAMPO
        SOCIETY
        FUTSAL
    }

    class StatusCampeonato {
        <<enumeration>>
        INSCRICOES_ABERTAS
        EM_ANDAMENTO
        ENCERRADO
    }

    class StatusInscricao {
        <<enumeration>>
        PENDENTE
        CONFIRMADA
        CANCELADA
    }

    class StatusPartida {
        <<enumeration>>
        AGENDADA
        FINALIZADA
        CANCELADA
    }

    class Posicao {
        <<enumeration>>
        GOLEIRO
        DEFENSOR
        MEIO_CAMPO
        ATACANTE
    }

    Time "1" --> "0..*" Jogador : elenco
    Campeonato "1" --> "0..*" Inscricao : recebe
    Time "1" --> "0..*" Inscricao : faz
    Campeonato "1" --> "0..*" Partida : tem
    Time "1" --> "0..*" Partida : mandante
    Time "1" --> "0..*" Partida : visitante
    Inscricao ..> IdempotenciaInscricao : resposta guardada
```

`IdempotenciaInscricao` é a entidade de apoio da carta-desafio. A ligação é
tracejada porque ela não tem FK: guarda só os ids, por ser um registro técnico
que expira.

### Relacionamentos

| Relação | Cardinalidade | Como fica no banco |
|---|---|---|
| Time → Jogador | 1:N | `jogador.time_id` (FK) |
| Campeonato ↔ Time | N:N | tabela `inscricao` (`campeonato_id`, `time_id`, único por par) |
| Campeonato → Partida | 1:N | `partida.campeonato_id` (FK) |
| Time → Partida (mandante/visitante) | 1:N (duas vezes) | `partida.mandante_id` e `partida.visitante_id` (FKs) |
| Inscrição ⇢ IdempotenciaInscricao | apoio, sem FK | `idempotencia_inscricao` (único por `chave`, `time_id`) |

## Tecnologias utilizadas

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5 (Spring Web, Spring Data JPA, Bean Validation) |
| Banco de dados | PostgreSQL 16 (via Docker Compose) |
| Migrations | Flyway |
| Build | Maven |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, Mockito e Spring Boot Test |

A API segue a arquitetura em camadas **Controller → Service → Repository**,
com DTOs de entrada e saída separados das entidades.

## Endpoints

A documentação interativa (Swagger UI) fica em `http://localhost:8080/swagger-ui.html`.

| Recurso | Método e rota | Sucesso | Erros possíveis |
|---|---|---|---|
| **Campeonatos** | `GET /campeonatos` | 200 | 400 |
| | `GET /campeonatos/{id}` | 200 | 404 |
| | `POST /campeonatos` | 201 | 400, 409, 422 |
| | `PUT /campeonatos/{id}` | 200 | 400, 404, 409, 422 |
| | `DELETE /campeonatos/{id}` | 204 | 404, 409 |
| **Times** | `GET /times` | 200 | 400 |
| | `GET /times/{id}` | 200 | 404 |
| | `POST /times` | 201 | 400, 409 |
| | `PUT /times/{id}` | 200 | 400, 404, 409 |
| | `DELETE /times/{id}` | 204 | 404, 409 |
| **Jogadores** | `GET /jogadores` | 200 | 400 |
| | `GET /jogadores/{id}` | 200 | 404 |
| | `POST /jogadores` | 201 | 400, 404, 409 |
| | `PUT /jogadores/{id}` | 200 | 400, 404, 409 |
| | `DELETE /jogadores/{id}` | 204 | 404 |
| **Inscrições** | `GET /campeonatos/{id}/inscricoes` | 200 | 400, 404 |
| | `POST /campeonatos/{id}/inscricoes` (cabeçalho opcional `Idempotency-Key`) | 201 | 400, 404, 409, 422 |
| | `GET /inscricoes/{id}` | 200 | 404 |
| | `PUT /inscricoes/{id}` | 200 | 400, 404, 422 |
| | `DELETE /inscricoes/{id}` | 204 | 404, 409 |
| **Partidas** | `GET /partidas` | 200 | 400 |
| | `GET /partidas/{id}` | 200 | 404 |
| | `POST /partidas` | 201 | 400, 404, 422 |
| | `PUT /partidas/{id}` | 200 | 400, 404, 422 |
| | `PATCH /partidas/{id}/placar` | 200 | 400, 404, 422 |
| | `PATCH /partidas/{id}/cancelar` | 200 | 404, 422 |
| | `DELETE /partidas/{id}` | 204 | 404, 409 |

O `POST` devolve o cabeçalho `Location` com a URL do recurso criado. Qualquer
rota pode retornar `500` em erro inesperado (corpo padrão, sem stack trace).

## DTOs de entrada e saída

As entidades JPA nunca saem na API. Cada recurso tem um `record` de entrada
(`XxxRequest`, com as validações) e um de saída (`XxxResponse`, montado pelo
método estático `de(entidade)`). Nos relacionamentos, a entrada recebe só o
**id** (`timeId`, `campeonatoId`) e a saída devolve o **id e o nome**, para o
cliente não precisar de outra chamada.

| Recurso | Entrada | Saída |
|---|---|---|
| Campeonato | `CampeonatoRequest`: `nome`, `modalidade`, `temporada`, `dataInicio`, `dataFim`, `maxTimes`, `status` (opcional) | `CampeonatoResponse`: `id` + os mesmos campos |
| Time | `TimeRequest`: `nome`, `cidade`, `responsavel`, `telefoneContato`, `dataFundacao` | `TimeResponse`: `id` + os mesmos campos |
| Jogador | `JogadorRequest`: `nome`, `cpf`, `dataNascimento`, `posicao`, `numeroCamisa`, `timeId` | `JogadorResponse`: `id`, os campos, `timeId`, `timeNome` |
| Inscrição | `InscricaoRequest`: `timeId` (o campeonato vem na rota); `InscricaoStatusRequest`: `status` | `InscricaoResponse`: `id`, `campeonatoId`, `campeonatoNome`, `timeId`, `timeNome`, `dataInscricao`, `status` |
| Partida | `PartidaRequest`: `campeonatoId`, `mandanteId`, `visitanteId`, `rodada`, `dataHora`, `local`; `PlacarRequest`: `golsMandante`, `golsVisitante` | `PartidaResponse`: `id`, campeonato, mandante e visitante (id e nome), `rodada`, `dataHora`, `local`, gols e `status` |

Exemplo de entrada e saída de campeonato:

```jsonc
// POST /campeonatos
{ "nome": "Copa da Várzea", "modalidade": "CAMPO", "temporada": 2026,
  "dataInicio": "2026-03-01", "dataFim": "2026-06-30", "maxTimes": 8 }

// 201 Created, Location: http://localhost:8080/campeonatos/1
{ "id": 1, "nome": "Copa da Várzea", "modalidade": "CAMPO", "temporada": 2026,
  "dataInicio": "2026-03-01", "dataFim": "2026-06-30", "maxTimes": 8,
  "status": "INSCRICOES_ABERTAS" }
```

## Validação de dados e erros HTTP

A validação acontece em duas etapas:

1. **Formato (Bean Validation nos DTOs, `@Valid` no controller) → `400`.**
   Campos obrigatórios, tamanhos, faixas e padrões:

   | DTO | Regras |
   |---|---|
   | `CampeonatoRequest` | `nome` obrigatório (até 120); `modalidade`, `temporada` (2000 a 2100), `dataInicio` e `maxTimes` (mínimo 2) obrigatórios |
   | `TimeRequest` | `nome`, `cidade` e `responsavel` obrigatórios (até 100); `telefoneContato` até 20; `dataFundacao` não pode ser futura |
   | `JogadorRequest` | `nome` obrigatório (até 120); `cpf` com 11 dígitos; `dataNascimento` no passado; `posicao` e `timeId` obrigatórios; `numeroCamisa` de 1 a 99 |
   | `InscricaoRequest` / `InscricaoStatusRequest` | `timeId` / `status` obrigatórios |
   | `PartidaRequest` / `PlacarRequest` | ids, `rodada` (mínimo 1) e `dataHora` obrigatórios; `local` até 120; gols obrigatórios e não negativos |

   JSON malformado, enum inexistente (ex.: `"modalidade": "BASQUETE"`), tipo
   errado num parâmetro e campo de ordenação inexistente também retornam `400`.

2. **Regras de negócio (nos services) → `404`, `409` ou `422`.** Veja as
   [regras de negócio](#regras-de-negócio).

Todos os erros têm o mesmo corpo (`ApiErro`). Exemplos reais da API:

```jsonc
// 400: POST /campeonatos com {"nome":"","modalidade":"CAMPO","temporada":2026,"maxTimes":1}
{ "status": 400, "erro": "Bad Request", "mensagem": "Um ou mais campos são inválidos.",
  "caminho": "/campeonatos",
  "campos": [
    { "campo": "maxTimes",   "mensagem": "must be greater than or equal to 2" },
    { "campo": "nome",       "mensagem": "must not be blank" },
    { "campo": "dataInicio", "mensagem": "must not be null" } ] }

// 400: GET /campeonatos?sort=inexistente
{ "status": 400, "erro": "Bad Request", "mensagem": "Campo de ordenação inválido: 'inexistente'." }

// 404: GET /campeonatos/99
{ "status": 404, "erro": "Not Found", "mensagem": "Campeonato com id 99 não encontrado(a)." }

// 409: POST /times com um nome que já existe (sem diferenciar maiúsculas)
{ "status": 409, "erro": "Conflict", "mensagem": "Já existe um time com o nome 'unidos da vila'." }

// 422: POST /campeonatos com dataFim antes de dataInicio
{ "status": 422, "erro": "Unprocessable Entity",
  "mensagem": "A data de fim não pode ser anterior à data de início." }

// 422: POST /campeonatos/3/inscricoes num campeonato encerrado
{ "status": 422, "erro": "Unprocessable Entity",
  "mensagem": "O campeonato 'Taça Futsal' não está com inscrições abertas (status atual: ENCERRADO)." }
```

(Os exemplos omitem `timestamp` e, quando repetido, `caminho`.)

## Paginação, filtros e ordenação

Toda listagem devolve uma página. Os parâmetros são os do Spring Data:

| Parâmetro | Padrão | Exemplo |
|---|---|---|
| `page` (começa em 0) | `0` | `page=2` |
| `size` | `10` (máximo `100`) | `size=20` |
| `sort` (campo e direção, pode repetir) | depende do recurso | `sort=nome,asc&sort=temporada,desc` |

Filtros e ordenação padrão de cada listagem (os filtros são opcionais e se
combinam com "e"; os de texto ignoram maiúsculas e aceitam parte do nome):

| Rota | Filtros | Ordenação padrão |
|---|---|---|
| `GET /campeonatos` | `nome`, `modalidade`, `status`, `temporada` | `dataInicio,desc` |
| `GET /times` | `nome`, `cidade` | `nome,asc` |
| `GET /jogadores` | `timeId`, `posicao`, `nome` | `nome,asc` |
| `GET /campeonatos/{id}/inscricoes` | `status` | `dataInscricao,asc` |
| `GET /partidas` | `campeonatoId`, `rodada`, `status` | `rodada,asc`, `dataHora,asc` |

Exemplo real:

```http
GET /campeonatos?status=INSCRICOES_ABERTAS&modalidade=SOCIETY&page=0&size=10&sort=nome,asc
```

```json
{
  "content": [
    { "id": 2, "nome": "Liga Society do Bairro", "modalidade": "SOCIETY", "temporada": 2026,
      "dataInicio": "2026-04-05", "dataFim": null, "maxTimes": 6, "status": "INSCRICOES_ABERTAS" }
  ],
  "page": { "size": 10, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

Outros exemplos:

- `GET /jogadores?timeId=1&posicao=ATACANTE&sort=numeroCamisa,asc`
- `GET /partidas?campeonatoId=1&rodada=2&status=FINALIZADA`
- `GET /times?cidade=crici&size=5&page=1` (casa com "Criciúma")

## Como executar

Pré-requisitos: JDK 21 e Docker (para o PostgreSQL). Não precisa instalar o
Maven: o projeto usa o Maven Wrapper (`mvnw`).

```bash
# 1. Sobe o PostgreSQL (banco varzea, usuário varzea, senha varzea)
docker compose up -d

# 2. Roda a API em http://localhost:8080
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run

# Testes
./mvnw test
```

A documentação interativa fica em `http://localhost:8080/swagger-ui.html`.
As migrations (V1 a V5) rodam sozinhas pelo Flyway quando a API sobe.

Variáveis de ambiente (todas opcionais; os padrões batem com o `docker-compose.yml`):

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/varzea` | URL JDBC do banco |
| `DB_USERNAME` | `varzea` | Usuário do banco |
| `DB_PASSWORD` | `varzea` | Senha do banco |
| `PORT` | `8080` | Porta HTTP da API |
| `IDEMPOTENCIA_TTL` | `PT24H` | Validade de uma `Idempotency-Key` (formato ISO-8601) |

Para mudar o banco do Docker, copie `.env.example` para `.env` (o Compose lê
`DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` e `DB_PORT`) e exporte as mesmas
credenciais para a API.

### Estrutura do código

```
src/main/java/br/edu/satc/varzea
├── config/       OpenAPI e serialização da paginação
├── controller/   endpoints REST (sem regra de negócio)
├── dto/          records de entrada (XxxRequest) e saída (XxxResponse)
├── entity/       entidades JPA e enums
├── exception/    exceções da aplicação + GlobalExceptionHandler
├── repository/   interfaces Spring Data JPA
└── service/      regras de negócio
src/main/resources/db/migration   migrations do Flyway (V1__... a V5__...)
```

### Padrão de erros

Toda resposta de erro tem o mesmo formato:

```json
{
  "timestamp": "2026-11-26T19:00:00-03:00",
  "status": 404,
  "erro": "Not Found",
  "mensagem": "Time com id 7 não encontrado(a).",
  "caminho": "/times/7"
}
```

Nos services, lance a exceção que corresponde ao caso:

| Exceção | Status | Quando usar |
|---|---|---|
| `RecursoNaoEncontradoException` | 404 | id que não existe |
| `ConflitoException` | 409 | duplicata (nome de time, CPF), exclusão bloqueada |
| `RegraNegocioException` | 422 | regra do campeonato violada (inscrições fechadas, mandante = visitante) |
| `RequisicaoInvalidaException` | 400 | entrada inválida fora do Bean Validation (ex.: `Idempotency-Key` vazia) |

Erros de validação (`@Valid`) retornam 400 com a lista `campos`.

## Carta-desafio: idempotência na inscrição

Issue [#1](https://github.com/LucasFR-eng/api-campeonato-amador/issues/1), implementada na branch
`feature/idempotencia-inscricao`.

### História de usuário

> Como organizador do campeonato, quero reenviar a inscrição de um time sem correr o risco de criá-la
> duas vezes, para que uma falha de rede ou um clique duplo não gere vaga ocupada nem retrabalho.

### Critérios de aceite e como foram atendidos

| Critério | Implementação |
|---|---|
| Mesma `Idempotency-Key` + mesmo payload → mesma resposta, sem segunda inscrição | A primeira resposta (JSON) fica guardada; o reenvio devolve a mesma resposta, com `201`, o mesmo `Location` e o cabeçalho `Idempotent-Replayed: true` |
| Mesma chave + payload diferente → `409` sem alterar o original | O payload (campeonato da rota + `timeId`) vira um hash SHA-256; hash diferente para a mesma chave → `409 Conflict` |
| Chave isolada por time | Unique `(chave, time_id)`: o mesmo valor de chave pode ser usado por times diferentes |
| Chave expira | TTL configurável em `varzea.idempotencia.ttl` (variável `IDEMPOTENCIA_TTL`, padrão `PT24H`); chaves vencidas são apagadas e a chave volta a valer como nova |
| Sem o cabeçalho, comportamento normal | O controller só passa pelo fluxo de idempotência quando o cabeçalho é enviado |

Cabeçalho vazio ou com mais de 100 caracteres retorna `400`. Se a inscrição falhar (ex.: `422` por
limite de times), a chave **não** é guardada, e o cliente pode reenviar depois de corrigir o problema.

### Implementação

- **Migration `V5__idempotenciaInscricao.sql`:** tabela `idempotencia_inscricao` (entidade de apoio
  `IdempotenciaInscricao`), sem FKs de propósito, por ser um registro técnico que expira e não pode
  impedir a exclusão de times ou inscrições.
- **`IdempotenciaInscricaoService`:** remove as chaves vencidas, procura a chave do time, compara o hash
  e, se for uma chave nova, chama o `InscricaoService` e grava a resposta, tudo na mesma transação.
- **`InscricaoController`:** `POST /campeonatos/{id}/inscricoes` recebe o cabeçalho opcional
  `Idempotency-Key`.

### Exemplo

```bash
# 1ª chamada: cria a inscrição
curl -i -X POST localhost:8080/campeonatos/1/inscricoes \
     -H 'Content-Type: application/json' -H 'Idempotency-Key: pedido-123' -d '{"timeId":1}'
# HTTP/1.1 201  Location: /inscricoes/1  {"id":1, ... "status":"PENDENTE"}

# reenvio idêntico: mesma resposta, nenhuma inscrição nova
# HTTP/1.1 201  Location: /inscricoes/1  Idempotent-Replayed: true  {"id":1, ...}

# mesma chave para outro campeonato
curl -i -X POST localhost:8080/campeonatos/2/inscricoes \
     -H 'Content-Type: application/json' -H 'Idempotency-Key: pedido-123' -d '{"timeId":1}'
# HTTP/1.1 409  {"mensagem":"A Idempotency-Key 'pedido-123' já foi usada para este time com outro conteúdo (campeonato 1). Use uma chave nova."}
```

## Entregas

| Entrega | Data | Conteúdo |
|---|---|---|
| E1 | 19/11 | Repositório, tema, integrantes, problema, domínio e UML inicial |
| E2 | 26/11 | API base com CRUD e requisitos obrigatórios |
| E3 | 03/12 | Carta-desafio integrada por PR, extras, documentação final e slides |
