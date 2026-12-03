# Várzea API: gestão de campeonatos amadores

Projeto Final de Back-end (API REST), SATC, 2026/2.

API REST para organizar campeonatos amadores de futebol: inscrição de times,
elenco de jogadores, tabela de partidas e resultados.

> **Status:** E2 em andamento. Base do projeto Spring Boot pronta (estrutura
> em camadas, tratamento de erros, paginação e Swagger); os CRUDs das
> entidades entram a seguir.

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
| Bruno | Qualidade e documentação: testes, OpenAPI/Swagger, README e evidências |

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

### Regras de negócio iniciais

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

## UML inicial das entidades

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
```

### Relacionamentos

| Relação | Cardinalidade | Como fica no banco |
|---|---|---|
| Time → Jogador | 1:N | `jogador.time_id` (FK) |
| Campeonato ↔ Time | N:N | tabela `inscricao` (`campeonato_id`, `time_id`, único por par) |
| Campeonato → Partida | 1:N | `partida.campeonato_id` (FK) |
| Time → Partida (mandante/visitante) | 1:N (duas vezes) | `partida.mandante_id` e `partida.visitante_id` (FKs) |

## Tecnologias planejadas

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation) |
| Banco de dados | PostgreSQL |
| Migrations | Flyway |
| Build | Maven |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, Mockito e Spring Boot Test |

A API seguirá a arquitetura em camadas **Controller → Service → Repository**,
com DTOs de entrada e saída separados das entidades.

## Endpoints previstos

| Recurso | Rotas |
|---|---|
| Campeonatos | `GET/POST /campeonatos`, `GET/PUT/DELETE /campeonatos/{id}` |
| Times | `GET/POST /times`, `GET/PUT/DELETE /times/{id}` |
| Jogadores | `GET/POST /jogadores`, `GET/PUT/DELETE /jogadores/{id}` |
| Inscrições | `GET/POST /campeonatos/{id}/inscricoes`, `GET/PUT/DELETE /inscricoes/{id}` |
| Partidas | `GET/POST /partidas`, `GET/PUT/DELETE /partidas/{id}` |

Toda listagem (`GET` sem id) terá paginação (`page`, `size`) e ordenação
(`sort`). Exemplos de filtros previstos:

- `GET /jogadores?timeId=3&posicao=ATACANTE&sort=nome,asc`
- `GET /partidas?campeonatoId=1&rodada=2&status=FINALIZADA`
- `GET /campeonatos?status=INSCRICOES_ABERTAS&modalidade=SOCIETY&page=0&size=10`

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
Para usar outro banco, defina `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.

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
src/main/resources/db/migration   migrations do Flyway (V1__..., V2__...)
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
