# 💳 ToolsChallenge — API de Pagamentos

[![CI](https://github.com/joaoalbuquerq/ToolsChallenge/actions/workflows/ci.yml/badge.svg)](https://github.com/joaoalbuquerq/ToolsChallenge/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791?logo=postgresql)
![Cobertura](https://img.shields.io/badge/cobertura-%E2%89%A5%2090%25-brightgreen)

API REST para **pagamento**, **consulta** e **estorno** de transações de cartão de crédito.

| Operação | Descrição |
|---|---|
| **Pagamento** | Autoriza uma transação e retorna NSU e código de autorização |
| **Consulta** | Busca uma transação pelo id ou lista todas, com paginação |
| **Estorno** | Cancela uma transação autorizada |

---

## 📚 Sumário

- [Stack](#-stack)
- [Como rodar](#-como-rodar)
- [Como testar](#-como-testar)
- [Endpoints](#️-endpoints)
- [Erros](#-erros)
- [Regras de negócio](#-regras-de-negócio)
- [Decisões de projeto](#️-decisões-de-projeto)
- [Estrutura do projeto](#️-estrutura-do-projeto)
- [Commits](#-commits)

---

## 🧰 Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Banco de dados | PostgreSQL 17 (alpine), com migrations versionadas pelo **Flyway** |
| Documentação | springdoc-openapi 3 (Swagger UI) |
| Testes | JUnit 5, AssertJ, Mockito, MockMvc, **Testcontainers** |
| Cobertura | JaCoCo (mínimo de **90%** de linhas; abaixo disso o build falha) |
| Build | Maven (wrapper incluso) |

---

## 🚀 Como rodar

### Pré-requisitos

- **Java 21**
- **Docker** (para o PostgreSQL e para os testes)

### Execução rápida (recomendada)

```bash
./mvnw spring-boot:run
```

O `spring-boot-docker-compose` lê o `docker-compose.yml`, sobe o PostgreSQL, aguarda o healthcheck e
conecta a aplicação a ele. Ao encerrar a aplicação, o container também é parado. O Flyway cria a
tabela na primeira execução.

### Execução manual

```bash
docker compose up -d
./mvnw spring-boot:run
```

### Variáveis de ambiente

Todas possuem valor padrão, portanto nenhuma é obrigatória:

| Variável | Padrão |
|---|---|
| `POSTGRES_DB` | `toolschallenge` |
| `POSTGRES_USER` | `tools` |
| `POSTGRES_PASSWORD` | `tools` |

### Endereços

- API: `http://localhost:8080/pagamentos`
- Swagger UI: **http://localhost:8080/swagger-ui.html**
- OpenAPI (JSON): `http://localhost:8080/v3/api-docs`

Para remover os dados do banco de desenvolvimento: `docker compose down -v`.

---

## 🧪 Como testar

```bash
./mvnw verify
```

> É necessário ter o Docker em execução: os testes de banco utilizam um PostgreSQL real via Testcontainers.

O `verify` executa todos os testes e, ao final, o **JaCoCo verifica se ao menos 90% das linhas estão
cobertas**. Caso contrário, o build falha.

Relatório de cobertura: `target/site/jacoco/index.html`

### Pirâmide de testes

| Tipo | Classes | O que garante |
|---|---|---|
| Unitários (sem Spring) | `TransacaoTest`, `TipoPagamentoTest`, `*StrategyTest`, `FormaPagamentoResolverTest`, `PagamentoMapperTest`, `PagamentoServiceTest` | Regras de negócio, conversões, Strategy e orquestração do service (Mockito apenas no repository) |
| Slice JPA | `TransacaoRepositoryTest` | Mapeamento da entidade contra o schema real, `UNIQUE` do id, `@Version` |
| Slice Web | `PagamentoControllerTest` | Status HTTP, headers, JSON e **todo o tratamento de erros** |
| Integração ponta a ponta | `PagamentoIntegrationTest` | HTTP até o banco sem mocks: ciclo completo, paginação e **dois estornos simultâneos** |

---

## 🛣️ Endpoints

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| `POST` | `/pagamentos` | Realiza um pagamento | `201` novo · `200` reenvio |
| `GET` | `/pagamentos/{id}` | Consulta pelo id | `200` |
| `GET` | `/pagamentos` | Lista paginada | `200` |
| `POST` | `/pagamentos/{id}/estorno` | Estorna | `200` |

### Pagamento

```bash
curl -i -X POST http://localhost:8080/pagamentos \
  -H 'Content-Type: application/json' \
  -d '{
    "transacao": {
      "cartao": "4444********1234",
      "id": "100023568900001",
      "descricao": {
        "valor": "500.50",
        "dataHora": "01/05/2021 18:30:00",
        "estabelecimento": "PetShop Mundo cão"
      },
      "formaPagamento": {
        "tipo": "AVISTA",
        "parcelas": "1"
      }
    }
  }'
```

```http
HTTP/1.1 201
Location: http://localhost:8080/pagamentos/100023568900001
Content-Type: application/json
```

```json
{
  "transacao": {
    "cartao": "4444********1234",
    "id": "100023568900001",
    "descricao": {
      "valor": "500.50",
      "dataHora": "01/05/2021 18:30:00",
      "estabelecimento": "PetShop Mundo cão",
      "nsu": "1166788019",
      "codigoAutorizacao": "161344925",
      "status": "AUTORIZADO"
    },
    "formaPagamento": {
      "tipo": "AVISTA",
      "parcelas": "1"
    }
  }
}
```

**Reenvio do mesmo `id`:** a resposta é `200 OK` com **a mesma transação** (mesmo NSU e mesmo código
de autorização). Nenhum registro é duplicado.

Tipos aceitos: `AVISTA`, `PARCELADO LOJA` e `PARCELADO EMISSOR` (com espaço, conforme o enunciado).

### Consulta por id

```bash
curl http://localhost:8080/pagamentos/100023568900001
```

Retorna o mesmo formato do pagamento, com o status atual.

### Listagem

```bash
curl 'http://localhost:8080/pagamentos?page=0&size=20&sort=dataHora,desc'
```

Padrão: **20 itens por página**, da mais recente para a mais antiga (`dataHora` desc). O tamanho
máximo é **100**; valores maiores em `size` são limitados a 100.

```json
{
  "content": [
    { "transacao": { "...": "mesmo formato do pagamento" } }
  ],
  "page": {
    "size": 20,
    "number": 0,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### Estorno

```bash
curl -X POST http://localhost:8080/pagamentos/100023568900001/estorno
```

Retorna `200` com a transação e `"status": "CANCELADO"`. Uma nova tentativa de estorno da mesma
transação retorna `422`.

---

## 🚨 Erros

Todos os erros seguem o formato **ProblemDetail** ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)),
com `Content-Type: application/problem+json`. Stack traces e detalhes de SQL não são expostos.

| Status | Quando ocorre |
|---|---|
| `400` | Campo inválido ou ausente, JSON malformado, data inexistente (ex.: `31/02/2021`), ordenação por campo inexistente (`?sort=foo`) |
| `404` | Transação não encontrada |
| `409` | Conflito de concorrência: dois estornos simultâneos, ou o mesmo `id` enviado em requisições simultâneas |
| `422` | Regra de negócio: parcelas inválidas para o tipo, ou estorno de transação que não está `AUTORIZADO` |

**400 — campos inválidos** (uma mensagem por campo, identificado pelo caminho no JSON):

```json
{
  "status": 400,
  "title": "Requisição inválida",
  "detail": "Um ou mais campos estão inválidos",
  "erros": {
    "transacao.id": "id é obrigatório",
    "transacao.descricao.valor": "valor é obrigatório",
    "transacao.cartao": "cartao deve estar mascarado no formato 4444********1234 (4 dígitos, 8 asteriscos, 4 dígitos)"
  }
}
```

**422 — regra de negócio:**

```json
{
  "status": 422,
  "title": "Regra de negócio violada",
  "detail": "Pagamento PARCELADO LOJA deve ter 2 ou mais parcelas, mas recebeu 1"
}
```

---

## 📏 Regras de negócio

- **Idempotência pelo `id`.** O `id` da transação é informado pelo cliente e é único no banco.
  Primeiro envio: `201 Created` com `Location`. Reenvio: `200 OK` com a transação original.
- **Parcelas por tipo.** `AVISTA` exige exatamente **1** parcela; `PARCELADO LOJA` e
  `PARCELADO EMISSOR` exigem **2 ou mais**. Violações retornam `422`.
  O enunciado não define essa regra: trata-se de uma **decisão de projeto**, para que cada forma de
  pagamento tenha um comportamento próprio e o padrão Strategy tenha uma responsabilidade real.
- **Estorno apenas de transação `AUTORIZADO`.** O status passa a `CANCELADO` e a data do estorno é
  registrada. Transações já canceladas ou negadas retornam `422`.
- **NSU (10 dígitos) e código de autorização (9 dígitos)** são gerados aleatoriamente na autorização
  e podem começar com zero.
- **Cartão apenas mascarado.** A API aceita somente o formato `4444********1234`; o número completo é
  rejeitado.
- **Fuso horário fixo `America/Sao_Paulo`** para a data do estorno, coerente com a `dataHora` enviada
  pelo cliente (sem fuso). Dessa forma, o resultado independe do fuso do servidor.
- O status `NEGADO` existe no modelo e no banco, mas as regras atuais não negam pagamentos: toda
  requisição válida é autorizada.

---

## 🏗️ Decisões de projeto

### Camadas organizadas por feature

Os componentes da feature `pagamento` ficam agrupados e separados por camada:

```
pagamento/
├── api/          HTTP: controller, DTOs, mapper, tratamento de erros
├── service/      orquestração e Strategy de forma de pagamento
├── domain/       entidade Transacao e enums (onde ficam as regras)
├── repository/   Spring Data JPA
└── exception/    exceções de negócio
```

O domínio não depende de HTTP, e o controller não contém regras de negócio.

### Strategy e resolver

Cada forma de pagamento é um `@Component` que implementa `FormaPagamentoStrategy`. O
`FormaPagamentoResolver` recebe todas as implementações, monta um `EnumMap` e **falha na
inicialização da aplicação** se faltar estratégia para algum tipo ou se houver duas para o mesmo.
Um novo tipo de pagamento exige apenas uma nova classe, sem `if`/`switch` no service. As duas
estratégias parceladas compartilham a regra em uma classe abstrata.

### Regra no domínio

A decisão sobre o estorno pertence à própria `Transacao` (`estornar()`), e não ao service. Status e
data são alterados juntos e somente após a validação, de modo que o objeto nunca fica em estado
inconsistente.

### Id técnico e id de negócio

A tabela possui um `id` técnico (`BIGSERIAL`) e o `id_transacao` informado pelo cliente, com
restrição `UNIQUE`. A API expõe apenas o id de negócio; a restrição `UNIQUE` garante a idempotência
mesmo em requisições simultâneas.

### Lock otimista

A entidade utiliza `@Version`. Em dois estornos simultâneos, um é concluído e o outro recebe `409`
(ou `422`, caso chegue após a conclusão do primeiro). O teste de integração valida esse cenário com
duas threads concorrentes.

### ProblemDetail

Um único `@RestControllerAdvice`, estendendo o `ResponseEntityExceptionHandler` do Spring, converte
cada exceção no status adequado, com mensagens em português.

### DTOs com campos `String` e Bean Validation

No JSON do desafio, `valor`, `dataHora` e `parcelas` são strings. Os DTOs mantêm esse formato e o
validam com Bean Validation: um valor mal formatado resulta em uma mensagem de validação clara (com
todos os erros de uma vez), e não em um erro de desserialização do Jackson. A conversão para
`BigDecimal`, `LocalDateTime` e enum ocorre no mapper (data em modo `STRICT`: `31/02` é rejeitada).

### Paginação com `PagedModel`

A listagem retorna `PagedModel`, o formato estável recomendado pelo Spring Data, em vez de serializar
o `PageImpl` diretamente.

### `Clock` injetado

A data do estorno é obtida de um `Clock` registrado como bean, o que permite controlar o tempo nos
testes com `Clock.fixed`.

### Flyway e `ddl-auto: validate`

O schema é criado pelo Flyway (`V1__create_transacao.sql`, com `CHECK`s e constraints nomeadas). O
Hibernate apenas **valida** que a entidade corresponde ao banco.

> **Por que PostgreSQL?** O enunciado não exigia banco de dados. A escolha por um PostgreSQL real
> (com Testcontainers nos testes) permite demonstrar persistência, idempotência garantida pelo banco
> e controle de concorrência de ponta a ponta.

---

## 🗂️ Estrutura do projeto

```
src/main/java/com/joao/toolschallenger/api/
├── ApiApplication.java
├── config/
│   ├── ClockConfig.java              Clock com fuso America/Sao_Paulo
│   └── OpenApiConfig.java            metadados do Swagger
└── pagamento/
    ├── api/
    │   ├── PagamentoController.java
    │   ├── dto/request/              PagamentoRequest, TransacaoRequest, ...
    │   ├── dto/response/             PagamentoResponse, TransacaoResponse, ...
    │   ├── exception/                ApiExceptionHandler, DataHoraInvalidaException
    │   └── mapper/PagamentoMapper.java
    ├── domain/                       Transacao, StatusTransacao, TipoPagamento
    ├── exception/                    EstornoNaoPermitido, ParcelasInvalidas, TransacaoNaoEncontrada
    ├── repository/TransacaoRepository.java
    └── service/
        ├── PagamentoService.java
        ├── dto/                      NovoPagamento, ResultadoPagamento
        └── strategy/                 AVista, ParceladoLoja, ParceladoEmissor e resolver

src/main/resources/
├── application.yml                   perfis dev e test
└── db/migration/V1__create_transacao.sql
```

---

## 📝 Commits

O histórico segue o padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/)
(`feat`, `test`, `refactor`, `docs`, `chore`...), em passos pequenos: estrutura, comportamento e
testes em commits separados, o que permite acompanhar a evolução do projeto pelo `git log`.
