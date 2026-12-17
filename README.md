# DentalSaaS · API de citas para clínicas dentales

API REST en **Java + Spring Boot** para gestionar la agenda de clínicas dentales: pacientes, doctores, especialidades, citas y lista de espera. Es multi-clínica, tiene seguridad con **JWT y roles** e incluye un **harness de agente de IA** con herramientas, permisos, guardarraíles y auditoría.

Frontend (Angular): [dentalsaas-frontend](https://github.com/DarllanAlmeida/dentalsaas-frontend)

> 🇬🇧 *REST API (Java/Spring Boot) for dental clinics: appointments, patients, doctors, waitlist, multi-tenant, JWT auth with roles, plus an AI agent harness (tool registry, permissions, guardrails, audit log). See the English summary at the end.*

---

## ✨ Funcionalidades

- **Citas**: creación con validación de solapamientos, estados y edición.
- **Pacientes, doctores y especialidades**: CRUD completo con borrado lógico (*soft delete*).
- **Lista de espera** ("Radar de huecos"): registra pacientes que quieren un hueco antes. Es la base para avisarles automáticamente cuando se cancele una cita.
- **Solicitudes de demo**: endpoint público para captar clínicas interesadas. Solo el rol ADMIN puede consultarlas.
- **Multi-clínica (multi-tenancy)**: cada clínica solo ve sus propios datos.

## 🔐 Seguridad

- Autenticación con **JWT** (*access token* + *refresh token*).
- **Control de acceso por roles** (ADMIN, recepción, doctor…).
- **Límite de intentos de login** (*rate limiting*).
- Configuración de **CORS** y **perfil de producción** separado.
- Ninguna credencial en el código: todo se lee de **variables de entorno** (ver `.env.example`).

## 🤖 Harness de agente de IA

Capa preparada para que un agente de IA (por WhatsApp o por voz) trabaje sobre la API de forma segura:

- **Registro de herramientas** (`ToolRegistry`) con esquemas de argumentos.
- **Políticas de permisos** por herramienta y **puerta de aprobación** para acciones sensibles.
- **Guardarraíles y validación** de argumentos antes de ejecutar.
- **Auditoría y observabilidad** de cada llamada a herramienta.
- **Memoria** del agente y gestión de contexto.
- Interfaz `LlmClient` desacoplada, con un cliente falso determinista para los tests. Está preparada para conectar un LLM real.

## 🛠️ Tecnologías

Java · Spring Boot · Spring Security · JWT · Spring Data JPA · MySQL · Flyway (migraciones) · JUnit · H2 (tests) · Maven

## 🧪 Tests

Más de 200 tests automáticos: reglas de citas, seguridad, roles, aislamiento entre clínicas, borrado lógico, lista de espera y el harness del agente.

```bash
./mvnw test
```

## 🚀 Cómo arrancarlo

**Requisitos:** JDK (versión indicada en `pom.xml`) y MySQL.

1. Crea la base de datos `dentalsaas_db` y un usuario de MySQL con acceso a ella.
2. Copia `.env.example` a `.env` y rellena los valores:
   ```
   DENTALSAAS_DB_USERNAME=...
   DENTALSAAS_DB_PASSWORD=...
   JWT_SECRET=...   # al menos 32 caracteres
   ```
3. Arranca la API (Flyway crea las tablas automáticamente):
   ```bash
   ./mvnw spring-boot:run
   ```
   En Windows: `mvnw.cmd spring-boot:run`

La API queda disponible en `http://localhost:8081`.

## 📁 Estructura

```
src/main/java/medical_appointments_api/
├── controller/   # Endpoints REST
├── service/      # Lógica de negocio
├── repository/   # Acceso a datos (JPA)
├── entity/       # Entidades
├── dto/ mapper/  # Entrada/salida de la API
├── security/     # JWT, filtros, roles, rate limiting
├── exception/    # Errores y manejador global
├── agent/        # Runtime del agente y cliente LLM
└── harness/      # Herramientas, permisos, guardarraíles, auditoría, memoria
src/main/resources/db/migration/   # Migraciones Flyway (V1–V8)
```

## 🗺️ Próximos pasos

- Avisar automáticamente a la lista de espera cuando se libere un hueco.
- Servidor **MCP** para que un asistente de IA consulte y reserve citas.
- Despliegue con Docker y demo online.

---

## 🇬🇧 English summary

REST API built with **Java and Spring Boot** for dental clinics: patients, doctors, specialties, appointments (with overlap validation) and a waitlist. It is **multi-tenant**, secured with **JWT and role-based access control**, has login rate limiting, Flyway migrations and 200+ automated tests. It also includes an **AI agent harness**: tool registry, permission policies, approval gate, argument guardrails, audit logging, observability and agent memory, with a pluggable `LlmClient`.

Run it: copy `.env.example` to `.env`, create the MySQL database, then `./mvnw spring-boot:run`.

---

**Autor:** Darllan Almeida da Silva · [Portfolio](https://darllanalmeida.github.io/portfolio) · [GitHub](https://github.com/DarllanAlmeida)
