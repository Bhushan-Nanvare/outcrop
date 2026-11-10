# Outcrop

Outcrop reads a Java repository and produces a map of how it is actually put
together: the dependency graph between its classes and packages, the layers it
falls into, the request flows that run from an endpoint down to the database,
and the places where the structure has drifted from its intended shape.

The analysis is static. Outcrop parses the source into an abstract syntax tree
and derives the graph from it, so the structure it reports is the structure that
exists. A language model is used only to name clusters and narrate flows that
have already been computed, never to decide what the architecture is, and every
statement it produces is anchored to a file and a line.

## Status

Stage 5 of 11. Running an analysis clones the repository, parses it, resolves
the dependencies between its own classes into a graph, and exposes that graph
over the API. Nothing detects cycles or infers layers yet.

## Stack

| Layer | Choice |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1 |
| Frontend | Angular 22, TypeScript 6 |
| Database | PostgreSQL, Flyway migrations |
| Parsing | JavaParser |
| Graph algorithms | JGraphT (stage 5) |
| Narration | Gemini (stage 9) |

## Running locally

Requires JDK 21, Node 20 or newer, and PostgreSQL.

Create the database once:

```
createdb -U postgres -p 5433 outcrop
```

The password is read from the environment and is never committed:

```
setx OUTCROP_DB_PASSWORD your-postgres-password
```

The datasource defaults to `jdbc:postgresql://localhost:5433/outcrop`, since this
PostgreSQL 18 install listens on 5433 rather than the usual 5432. Override the
whole URL with `OUTCROP_DB_URL` on a machine where that differs.

Backend, from `outcrop-api`:

```
./mvnw spring-boot:run
```

Listens on port 8080. Flyway applies migrations on startup.

| Endpoint | Purpose |
| --- | --- |
| `POST /api/analyses` | Create an analysis for a GitHub repository URL |
| `POST /api/analyses/{id}/run` | Clone the repository and record the result |
| `GET /api/analyses/{id}` | Fetch one analysis |
| `GET /api/analyses` | List analyses, newest first |
| `GET /api/analyses/{id}/graph` | Nodes and edges of the dependency graph |
| `GET /api/meta` | Service name and version |
| `GET /actuator/health` | Health check |

Cloning is bounded by `outcrop.clone` in `application.yml`: a working directory,
a Java file limit, a total size limit and a transport timeout. Clones are shallow
and the working copy is deleted as soon as the analysis finishes.

`run` is synchronous for now, so the request stays open for the length of the
clone and parse. Stage 7 moves it onto a background job with progress over SSE.

## What the parser extracts

For every `.java` file: the package, each top-level type with its kind (class,
interface, enum, record, annotation), the annotations on it, the file's imports,
and each declared method with its return type, parameter count and line number.

Two deliberate limits. Nested and inner types are not extracted, since they are
rarely separate nodes in a dependency graph. Imports are recorded per class
rather than per file, which duplicates them when one file holds several types.

A file that fails to parse is counted and skipped rather than failing the run,
and the count is reported as `parseFailureCount` on the analysis. A repository
that returns a high number there is telling you the parse is not trustworthy.

## How dependency edges are resolved

Imports alone are not enough. Classes in the same package reference each other
with no import at all, so an import-only graph silently loses every intra-package
edge, which in a layered codebase is most of them.

So the parser records every type named anywhere in a class body, and each name is
resolved in two steps:

1. If an import ends in that simple name, the edge points at that qualified name.
2. Otherwise the name is tried against the class's own package.

A name that matches neither belongs to the JDK or a third-party library and
becomes no edge, because the graph only contains classes the repository owns.

Four consequences worth knowing. Wildcard imports are not resolved, since
`com.acme.*` would mean guessing which type was meant, so a codebase that uses
them will show fewer edges than it has. Two classes with the same qualified name
in different modules collapse to the first one seen. Edges are deduplicated, so
the graph is unweighted and says nothing about how heavily one class uses
another. A reference inside a comment or a string is not a reference, but a
reference in dead code still counts.

Frontend, from `outcrop-web`:

```
npm install
npm start
```

Serves on port 4200 and proxies `/api` and `/actuator` to the backend, so the
two run same-origin during development and no CORS configuration is needed.

## Tests

```
cd outcrop-api && ./mvnw test
cd outcrop-web && npm test
```

Backend tests run against in-memory H2 in PostgreSQL mode, so they need no
running database. The trade-off is that the Flyway migrations themselves are not
exercised by the test suite; that arrives with the integration tests in stage 11.

## Roadmap

1. Project skeletons, both applications running and connected.
2. Analysis domain. Postgres, Flyway, the analysis record and its lifecycle.
3. Repository cloning with JGit, with a size guard.
4. Java source parsing. Classes, methods and annotations extracted to the database.
5. Dependency graph construction.
6. Cycle detection, layer inference and drift findings. The first useful output, and it costs no tokens.
7. Analysis moved onto background jobs with progress streamed over SSE.
8. Frontend: submit a repository, watch progress, read the findings.
9. Gemini client. Rate limiting, content-hash caching, token accounting, and narration of the computed architecture.
10. Interactive graph view and endpoint flow tracing.
11. Integration tests, load testing, containerisation and deployment.

## Why the model comes last

Stages 2 through 8 produce a working tool with no language model involved at
all. Cycles, layering violations and hotspots are computed from the syntax tree
and the commit history, so they are reproducible and verifiable. The model is
added in stage 9 to describe that output in prose. If its quota runs out or the
API is unavailable, every finding still stands.
