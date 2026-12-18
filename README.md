# Scheduling API — Java / Spring Boot

[🇧🇷 Português](README.md) · [🇬🇧 English](README.en.md)

API REST de **agendamento** (salão, clínica, consultório, prestador de serviço), construída com **Java 21** e **Spring Boot 3**: cadastro de profissionais e serviços e agendamentos **sem conflito de horário**.

Projeto de portfólio de **Iran Vilacas** — Analista de Desenvolvimento Jr. | Sistemas de Informação.

## Funcionalidades

- **CRUD completo** de profissionais, serviços e agendamentos
- **Conflito de horário**: o mesmo profissional não pode ter dois agendamentos (não cancelados) sobrepostos. Agendamentos encostados (um termina 11:00, outro começa 11:00) são permitidos, e cancelar libera o horário
- **Fim calculado**: o cliente envia só o início; `endAt = startAt + duração do serviço`
- Regras de negócio: não agendar no passado, profissional/serviço inativo não recebe agendamento, e-mail de profissional único, profissional/serviço com agendamentos não pode ser excluído (desative com `active=false`)
- Ciclo de vida do agendamento: `SCHEDULED` → `CANCELLED` ou `COMPLETED`
- Filtros na listagem de agendamentos (profissional, status, período) e `activeOnly` em profissionais/serviços
- Validação com Bean Validation e erros em JSON padronizado, com mensagem por campo
- Endpoint de saúde (`GET /health`)

## Tecnologias

- Java 21, Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
- H2 em memória para desenvolvimento e testes
- PostgreSQL via perfil `postgres`, configurável por variáveis de ambiente
- Maven Wrapper, Docker / Docker Compose e GitHub Actions (build + testes a cada push/PR)

## Como rodar

Pré-requisitos: **JDK 21** (o Maven vem pelo wrapper `./mvnw`) ou Docker.

```bash
# testes (unitários + integração com MockMvc/H2)
./mvnw test

# subir a API (H2 em memória) em http://localhost:8080
./mvnw spring-boot:run
```

Com Docker:

```bash
docker build -t scheduling-api .
docker run -p 8080:8080 scheduling-api
```

Com PostgreSQL (API + banco via Docker Compose):

```bash
docker compose up --build
```

Para rodar localmente contra um PostgreSQL seu, ative o perfil e ajuste as variáveis:

```bash
SPRING_PROFILES_ACTIVE=postgres \
DB_URL=jdbc:postgresql://localhost:5432/scheduling \
DB_USERNAME=scheduling DB_PASSWORD=scheduling \
./mvnw spring-boot:run
```

> As senhas padrão do Compose são só para desenvolvimento local. Em produção, defina valores reais por variável de ambiente/secret e troque `ddl-auto: update` por migrações versionadas (Flyway/Liquibase).

## Endpoints

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/health` | Verifica se a API está no ar |
| GET | `/api/professionals` | Lista profissionais (`?activeOnly=true`) |
| POST | `/api/professionals` | Cria profissional (201 + `Location`) |
| GET | `/api/professionals/{id}` | Consulta um profissional |
| PUT | `/api/professionals/{id}` | Atualiza um profissional |
| DELETE | `/api/professionals/{id}` | Remove (204; 409 se tiver agendamentos) |
| GET | `/api/services` | Lista serviços (`?activeOnly=true`) |
| POST | `/api/services` | Cria serviço (201 + `Location`) |
| GET | `/api/services/{id}` | Consulta um serviço |
| PUT | `/api/services/{id}` | Atualiza um serviço |
| DELETE | `/api/services/{id}` | Remove (204; 409 se tiver agendamentos) |
| GET | `/api/appointments` | Lista agendamentos. Filtros: `professionalId`, `status`, `from`, `to` |
| POST | `/api/appointments` | Agenda (201; 409 se houver conflito de horário) |
| GET | `/api/appointments/{id}` | Consulta um agendamento |
| PUT | `/api/appointments/{id}` | Remarca/atualiza (só se `SCHEDULED`) |
| PATCH | `/api/appointments/{id}/cancel` | Cancela e libera o horário |
| PATCH | `/api/appointments/{id}/complete` | Marca como concluído |
| DELETE | `/api/appointments/{id}` | Remove (204) |

### Exemplos

```bash
# 1) profissional
curl -X POST http://localhost:8080/api/professionals \
  -H "Content-Type: application/json" \
  -d '{"name":"Ana Souza","email":"ana@example.com","specialty":"Cabeleireira"}'

# 2) serviço de 60 minutos
curl -X POST http://localhost:8080/api/services \
  -H "Content-Type: application/json" \
  -d '{"name":"Corte de cabelo","durationMinutes":60,"price":80.00}'

# 3) agendamento das 10:00 às 11:00 (endAt calculado)
curl -X POST http://localhost:8080/api/appointments \
  -H "Content-Type: application/json" \
  -d '{"professionalId":1,"serviceId":1,"clientName":"Cliente Teste",
       "clientEmail":"cliente@example.com","startAt":"2030-01-10T10:00:00"}'

# tentar 10:30 para o mesmo profissional -> 409 conflito de horário
# 11:00 (encostado) -> 201
```

### Erros

```json
{
  "timestamp": "2030-01-10T09:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "conflito de horário: o profissional já tem agendamento nesse intervalo (...)",
  "path": "/api/appointments",
  "fieldErrors": {}
}
```

Códigos: `400` validação/JSON inválido (com `fieldErrors`), `404` não encontrado, `409` conflito (horário, e-mail duplicado, exclusão bloqueada), `422` regra de negócio (passado, inativo, transição inválida).

## Como o conflito é detectado

Dois intervalos `[início, fim)` se sobrepõem quando `novoInício < fimExistente AND novoFim > inícioExistente`. A consulta no `AppointmentRepository` aplica isso só para agendamentos **não cancelados** do mesmo profissional e, na atualização, ignora o próprio agendamento (`excludeId`) — remarcar mantendo o horário não conflita consigo mesmo.

## Estrutura

```
src/main/java/com/iranvilacas/scheduling/
├── controller/   # REST (profissionais, serviços, agendamentos, health)
├── service/      # regras de negócio e conflito de horário
├── repository/   # Spring Data JPA (+ consulta de sobreposição)
├── entity/       # Professional, ServiceOffering, Appointment
├── dto/          # requests validados e responses (records)
└── exception/    # erros padronizados (400/404/409/422)
src/test/java/... # unitários (Mockito) + integração (MockMvc/H2)
```

## Testes

```bash
./mvnw test
```

Cobrem: cálculo do `endAt`, conflito e horário encostado, cancelamento liberando o slot, atualização sem autoconflito, passado/inativo/inexistente, validação por campo, e-mail duplicado e exclusão bloqueada.

## Próximos passos

- Autenticação/autorização (Spring Security + JWT) e papéis (admin/profissional/cliente)
- Horário de trabalho do profissional e busca de horários livres
- Migrações com Flyway, paginação nas listagens e documentação OpenAPI/Swagger
- Lembretes (e-mail/WhatsApp) e fuso horário explícito (`OffsetDateTime`)

---
<!-- marca-iran-vilacas -->
### ✦ Marca do autor

<p align="center"><img src="https://raw.githubusercontent.com/IranVilacas/IranVilacas/main/assets/marca-iran.jpg" alt="Marca de Iran Vilacas" width="420"></p>

**Iran Vilacas** — Analista de Desenvolvimento Jr. | Sistemas de Informação  
[GitHub](https://github.com/IranVilacas) · [LinkedIn](https://www.linkedin.com/in/iran-vilacas-0ba99320a/) · Rio das Ostras/RJ, Brasil

> Construído com curiosidade, código e persistência. — **Iran Vilacas**
