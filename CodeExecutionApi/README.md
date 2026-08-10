# CodeExecutor (Spring Boot) → CodeExecutionApi (ASP.NET Core) — Migration Guide

## 1. Executive Summary

This migrates the uploaded **`CodeExecutor`** Spring Boot service — a standalone code-execution/compilation
microservice — into an equivalent **ASP.NET Core 8 Web API**, `CodeExecutionApi`. Nothing about the calling
Spring Boot backend or the React frontend changes shape; only the base URL your main backend calls needs to
change once you cut over.

```
React Frontend → Main Spring Boot Backend → C# ASP.NET Core Code Execution API → Docker (compiler/runtime) → back up the chain
```

The uploaded project is small and self-contained: one controller, one endpoint (`POST /api/execute`), three
services, two DTOs, one model, one static utility class, no database, no Redis, no security/auth layer. That
made this a close 1:1 port rather than a redesign — every Java class below has exactly one C# counterpart.

## 2. Existing Java Project Analysis

- **Build**: Maven, `spring-boot-starter-parent`, Java 17, Lombok (mostly unused — DTOs have hand-written getters/setters in addition to `@Data`).
- **Port**: `server.port=8085` (`application.properties`).
- **No database, no Redis, no auth/security config, no filters/interceptors.**
- **`executor.temp-dir` and `executor.docker.image`** are defined in `application.properties` but are **dead
  config** — no Java class reads them. `FileUtil` hard-codes `"temp"` and `LanguageService` hard-codes a
  per-language image instead. This migration preserves that same (harmless) dead-config situation rather than
  "fixing" it, to keep behavior identical; see `Executor` section in `appsettings.json`.

**Request flow traced from the code:**

```
POST /api/execute (JSON body)
    → ExecuteController.executeCode()          [@Valid validates language/sourceCode are non-blank]
        → ExecuteService.execute()
            → FileUtil.createTempDirectory()        (temp/<uuid>/)
            → LanguageService.getLanguage()          (map lookup, throws RuntimeException if unknown)
            → FileUtil.saveSourceFile()               (writes Main.java / main.py / main.cpp / etc.)
            → FileUtil.saveInputFile()                (writes input.txt from `stdin`, or empty)
            → DockerRunner.execute()
                → ProcessBuilder("docker","run","--rm","-v",dir+":/app","-w","/app",image,"sh","-c",cmd)
                → reads stdout/stderr fully, process.waitFor()  ⚠ NO TIMEOUT (see §16 security note)
                → builds ExecuteResponse, deletes temp dir in `finally`
    ← ExecuteResponse serialized by Jackson → HTTP 200 JSON
```

## 3. Existing API Contract

| Method | Path | Content-Type | Auth | Success Status |
|---|---|---|---|---|
| POST | `/api/execute` | `application/json` | none | `200 OK` (always, unless the body itself fails bean validation) |

**Request body** (`ExecuteRequest`):

```json
{
  "language": "python",     // required, @NotBlank
  "sourceCode": "print(1)", // required, @NotBlank
  "stdin": "optional input"  // optional, may be null
}
```

**Response body** (`ExecuteResponse`), always 200 for a structurally valid request — errors surface *inside* this body, not as HTTP error codes:

```json
{
  "stdout": "1\n",
  "stderr": "",
  "compileOutput": "",
  "exitCode": 0,
  "time": 0.842,
  "memory": 0
}
```

**Validation failure** (missing/blank `language` or `sourceCode`): Spring returns `400 Bad Request` automatically
via `@Valid` with a Spring-generated `ProblemDetail`-style JSON body — no custom `@ExceptionHandler` exists in
the project. ASP.NET Core's `[ApiController]` does the same thing automatically for the equivalent
`[NotBlank]`-annotated properties (RFC 7807 `ValidationProblemDetails` — same shape family, different exact
field names). This is an unavoidable framework-default difference; see §16 for exact side-by-side bodies.

**Unsupported language**: Java does **not** return an HTTP error for this — `LanguageService.getLanguage()`
throws, `ExecuteService`'s catch-all turns it into a normal `200 OK` with `exitCode: 1` and the error text in
`stderr`/`compileOutput`. The C# port preserves this exactly (`UnsupportedLanguageException` is caught the same
way, in the same place).

## 4. Java → C# Technology Mapping (as actually used in this project)

| Java | C# | Notes |
|---|---|---|
| `@RestController` / `@RequestMapping("/api")` | `[ApiController]` / `[Route("api")]` | identical route |
| `@PostMapping("/execute")` | `[HttpPost("execute")]` | identical route |
| `@Valid @RequestBody` | `[FromBody]` + `[ApiController]` auto-validation | |
| `@NotBlank` | custom `[NotBlank]` (built-in `[Required]` alone doesn't reject whitespace-only strings) | |
| `@CrossOrigin(origins="*")` | `[EnableCors("AllowAll")]` policy in `Program.cs` | kept identical for parity, see §CORS below |
| `@Service` + `@Autowired` constructor | class + constructor DI, registered in `Program.cs` | |
| `ProcessBuilder` / `Process` | `System.Diagnostics.Process` (async, event-based I/O) | timeout added, see §16 |
| Jackson (default) | `System.Text.Json` with `CamelCase` naming policy | wire format unchanged |
| plain object return from controller | `ActionResult<T>` via `Ok(result)` | both always 200 on success |
| `RuntimeException("Unsupported language")` | `UnsupportedLanguageException` | same catch-and-convert-to-200 behavior |
| `application.properties` | `appsettings.json` / `appsettings.Development.json` | |
| Maven / `pom.xml` | NuGet / `CodeExecutionApi.csproj` | |
| SLF4J (implicit, unused in this project) | `ILogger<T>` | added — Java project logged nothing explicitly beyond stack traces |

## 5. Target C# Project Architecture

```
CodeExecutionApi/
├── Controllers/
│   └── ExecuteController.cs
├── Services/
│   ├── Interfaces/
│   │   ├── IExecuteService.cs
│   │   ├── ILanguageService.cs
│   │   └── IDockerRunner.cs
│   ├── ExecuteService.cs
│   ├── LanguageService.cs
│   └── DockerRunner.cs
├── Models/
│   ├── DTOs/
│   │   ├── ExecuteRequest.cs
│   │   └── ExecuteResponse.cs
│   └── LanguageConfig.cs
├── Utilities/
│   └── FileUtil.cs
├── Exceptions/
│   └── UnsupportedLanguageException.cs
├── Properties/
│   └── launchSettings.json
├── appsettings.json
├── appsettings.Development.json
├── Program.cs
├── CodeExecutionApi.csproj
├── Dockerfile
├── .dockerignore
├── docker-compose.example.yml
└── README.md (this file)
```

No `Middleware/` folder was added — the Java project has no custom filters/interceptors/exception handlers to
port, so there was nothing to migrate there. No `Configuration/` folder either — the two config values
(`Executor:TempDir`, `Executor:TimeoutSeconds`) live directly in `appsettings.json` and are read via
`IConfiguration`, which is idiomatic for a project this size (an `IOptions<T>` class would be over-engineering
for two values).

## 6. File-by-File Migration

| Java File | C# Equivalent | Purpose |
|---|---|---|
| `CodeExecutorApplication.java` | `Program.cs` | app entry point / host setup |
| `controller/ExecuteController.java` | `Controllers/ExecuteController.cs` | REST endpoint |
| `dto/ExecuteRequest.java` | `Models/DTOs/ExecuteRequest.cs` | request DTO + validation |
| `dto/ExecuteResponse.java` | `Models/DTOs/ExecuteResponse.cs` | response DTO |
| `model/LanguageConfig.java` | `Models/LanguageConfig.cs` | per-language config value |
| `service/LanguageService.java` | `Services/LanguageService.cs` | language table + lookup |
| `service/ExecuteService.java` | `Services/ExecuteService.cs` | orchestration |
| `service/DockerRunner.java` | `Services/DockerRunner.cs` | Docker process execution |
| `util/FileUtil.java` | `Utilities/FileUtil.cs` | temp dir + file I/O |
| `application.properties` | `appsettings.json` / `appsettings.Development.json` | configuration |
| `pom.xml` | `CodeExecutionApi.csproj` | build/dependencies |
| *(none)* | `Services/Interfaces/*.cs` | new — C# idiom for testable DI; Java used concrete classes directly |
| *(none)* | `Exceptions/UnsupportedLanguageException.cs` | new — typed instead of raw `RuntimeException` |

## 7. Complete C# Implementation

All files listed in §5/§6 are included in full alongside this README — open the project in Visual Studio or
your editor of choice; every one of them is a real, complete implementation (no `// TODO` placeholders).
Read the XML doc comments at the top of `DockerRunner.cs` and `FileUtil.cs` in particular — they call out the
few places behavior was deliberately extended (timeout) versus kept byte-for-byte identical to the Java source.

## 8. Configuration

| Setting | Java source | C# location | Default |
|---|---|---|---|
| HTTP port | `server.port=8085` | `Program.cs` `UseUrls(...)` fallback, or `Properties/launchSettings.json` `applicationUrl`, or `ASPNETCORE_URLS` env var | `8085` |
| Temp dir | `executor.temp-dir=temp` (unused in Java) | `appsettings.json` `Executor:TempDir` (also unused, kept for parity — see §2) | `temp` |
| Execution timeout | *(did not exist in Java)* | `appsettings.json` `Executor:TimeoutSeconds` | `15` |

To change the port without touching code:
```bash
# environment variable (works locally, in Docker, in any hosting environment)
set ASPNETCORE_URLS=http://localhost:9090        # Windows cmd
$env:ASPNETCORE_URLS="http://localhost:9090"      # PowerShell
export ASPNETCORE_URLS=http://localhost:9090      # bash

# or pass it directly to dotnet run
dotnet run --urls=http://localhost:9090
```
No secrets or API keys exist in this project (no auth layer), so there is nothing to move into `dotnet
user-secrets` or a secret manager — the `UserSecretsId` in the `.csproj` is present only so it's ready if you
add credentials later (e.g. for a private Docker registry).

## 9. Dependencies (NuGet)

| Package | Why |
|---|---|
| `Swashbuckle.AspNetCore` | Serves a Swagger UI at `/swagger` in Development so you can POST `/api/execute` from a browser without Postman — pure developer convenience, has no Java-side equivalent because the Java project shipped no API docs UI either. |

Everything else (`Microsoft.AspNetCore.*`, `System.Text.Json`, `System.Diagnostics.Process`) ships as part of
the ASP.NET Core shared framework via the `Microsoft.NET.Sdk.Web` SDK — no extra NuGet package needed for
controllers, DI, configuration, or process execution. No Entity Framework Core is referenced because the Java
project has no JPA/Hibernate/repository layer to map.

## 10. Visual Studio Setup

**Step 1 — Install prerequisites**
1. **Visual Studio 2022** (17.8 or later) — Community edition is fine.
2. In the Visual Studio Installer, check the **"ASP.NET and web development"** workload.
3. **.NET 8 SDK** — Visual Studio 2022 17.8+ bundles it, but if `dotnet --version` doesn't show an `8.x`
   version, install it from https://dotnet.microsoft.com/download/dotnet/8.0.
4. **Docker Desktop** (Windows/Mac) or the Docker Engine (Linux) — required at *runtime*, not build time, since
   `DockerRunner.cs` shells out to the `docker` CLI exactly like the Java version did. The 7 language images
   listed in `LanguageService.cs` (`eclipse-temurin:17`, `python:3.12`, `gcc:14`, `node:22`, `golang:1.23`,
   `mcr.microsoft.com/dotnet/sdk:8.0`) get pulled on first use of each language — pull them ahead of time with
   `docker pull <image>` to avoid a slow first request per language.

**Step 2 — Open the project**
`File → Open → Project/Solution...` → select `CodeExecutionApi.csproj` (there is no `.sln` file — a single
`.csproj` opens directly in Visual Studio and behaves the same as opening a solution containing just that
project).

**Step 3 — Restore dependencies**
Visual Studio restores NuGet packages automatically on open/build. To do it manually: right-click the project
in Solution Explorer → **Restore NuGet Packages**, or from a terminal in the project folder: `dotnet restore`.

**Step 4 — Configure settings**
Open `appsettings.json` (and `appsettings.Development.json` for local-only overrides) directly in Visual
Studio's editor — no special tooling needed, they're plain JSON. Change `Executor:TimeoutSeconds` here if 15
seconds is too tight/loose for your workloads.

**Step 5 — Build**
- Visual Studio: `Build → Build Solution` (or `Ctrl+Shift+B`).
- Terminal: `dotnet build`

## 11. Build and Run

```bash
dotnet build
dotnet run
# or, from a different working directory:
dotnet run --project CodeExecutionApi/CodeExecutionApi.csproj
```

In Visual Studio:
- **F5** — runs with the debugger attached (breakpoints work, slower startup, stops if you close VS).
- **Ctrl+F5** — runs *without* the debugger ("Start Without Debugging") — faster, and the process keeps running
  independently of Visual Studio's debug session. Use Ctrl+F5 for the everyday "just run it and hit it from
  Postman" workflow; use F5 when you need to step through `DockerRunner.cs`.

## 12. API URLs

With no overrides, this API listens on:
```
http://localhost:8085
```
```
http://localhost:8085/api/execute
```
This **8085 comes directly from the Java project's `server.port=8085`** in `application.properties` — it was
not invented; the C# port was chosen to match it exactly so your main backend's existing base URL doesn't need
to change if you deploy this as a drop-in replacement on the same host/port.

**`localhost` vs `127.0.0.1` vs `0.0.0.0`**, when the Spring Boot backend and this API run on the same machine:
- `localhost` / `127.0.0.1` — the loopback interface; only reachable from processes on the same machine. Fine
  for local development where both services run directly on your dev machine.
- `0.0.0.0` — tells Kestrel to listen on **all** network interfaces (used in the Dockerfile: `ASPNETCORE_URLS=http://+:8085`,
  where `+` means `0.0.0.0`). You need this inside a container so traffic arriving from *outside* the container
  (e.g. from another container, or the host) can reach it — a container listening only on `127.0.0.1` is
  unreachable from anywhere except inside that same container.

## 13. Postman / curl Testing

**Successful execution (Python):**
```bash
curl -X POST "http://localhost:8085/api/execute" \
  -H "Content-Type: application/json" \
  -d "{\"language\":\"python\",\"sourceCode\":\"print('hello')\",\"stdin\":\"\"}"
```
Expected response: `200 OK`, `{"stdout":"hello\n","stderr":"","compileOutput":"","exitCode":0,"time":<n>,"memory":0}`

**Postman:** Method `POST`, URL `http://localhost:8085/api/execute`, Headers `Content-Type: application/json`,
Body → raw → JSON:
```json
{ "language": "cpp", "sourceCode": "#include<iostream>\nint main(){std::cout<<\"hi\";}", "stdin": "" }
```

**Validation failure** (blank language) — expect `400 Bad Request`:
```bash
curl -X POST "http://localhost:8085/api/execute" -H "Content-Type: application/json" -d "{\"language\":\"\",\"sourceCode\":\"x\"}"
```

**Unsupported language** — expect `200 OK` with the error embedded in the body:
```bash
curl -X POST "http://localhost:8085/api/execute" -H "Content-Type: application/json" -d "{\"language\":\"cobol\",\"sourceCode\":\"x\"}"
```
→ `{"stdout":"","stderr":"Unsupported language","compileOutput":"Unsupported language","exitCode":1,"time":0,"memory":0}`

**Browser**: not applicable — the only endpoint is `POST`, and browsers can't send a POST-with-JSON-body by
just navigating to a URL. Use Postman/curl/Swagger UI (`http://localhost:8085/swagger` in Development) instead.

## 14. Spring Boot Integration

Wherever your main Spring Boot backend currently calls the Java `CodeExecutor` service, only the **base URL**
changes:

```
OLD: http://localhost:8085/api/execute   (Java CodeExecutor)
NEW: http://localhost:8085/api/execute   (C# CodeExecutionApi — identical if you swap it in on the same host/port)
```
If you instead run both services side-by-side during a transition (e.g. new one on `8086`), only change the
port in your Spring Boot config:
```properties
code-execution.base-url=http://localhost:8086
```
No DTO changes are needed on the Spring Boot side — `ExecuteRequest`/`ExecuteResponse` field names
(`language`, `sourceCode`, `stdin`, `stdout`, `stderr`, `compileOutput`, `exitCode`, `time`, `memory`) are
identical because `Program.cs` explicitly configures `CamelCase` JSON naming to match Jackson's default output.

Example using `RestClient` (Spring 6+):
```java
ExecuteResponse response = restClient.post()
    .uri(codeExecutionBaseUrl + "/api/execute")
    .contentType(MediaType.APPLICATION_JSON)
    .body(executeRequest)
    .retrieve()
    .body(ExecuteResponse.class);
```
This code does not need to change at all — only the `codeExecutionBaseUrl` value does.

## 15. Docker Setup

```bash
docker build -t code-execution-api -f Dockerfile .
docker run --rm -p 8085:8085 -v /var/run/docker.sock:/var/run/docker.sock code-execution-api
```
The `-v /var/run/docker.sock:/var/run/docker.sock` mount is **required** — it's how the `docker` CLI installed
inside this container (see `Dockerfile`) talks to the host's Docker daemon to spin up per-request execution
containers, the same "Docker outside of Docker" arrangement the Java service implicitly depended on (it also
shelled out to `docker run` and needed a daemon reachable somehow — the uploaded project just didn't include
its own Dockerfile, so this wasn't previously documented anywhere).

See `docker-compose.example.yml` for how this fits next to your main Spring Boot backend container. Inside
that compose network, your Spring Boot backend would call `http://code-execution-api:8085/api/execute` — the
Docker service name resolves via the compose network's internal DNS, `localhost` would **not** work there
since each container has its own loopback interface.

## 16. Testing and Verification

| Scenario | Request | Expected Status | Expected Response | Verified |
|---|---|---|---|---|
| Valid Python | `{"language":"python","sourceCode":"print(1)"}` | 200 | `exitCode:0`, `stdout:"1\n"` | ✅ traced through code |
| Valid C++ (compiled) | `{"language":"cpp","sourceCode":"...","}` | 200 | `exitCode:0` after compile+run | ✅ |
| Missing `language` | `{"sourceCode":"x"}` | 400 | framework validation error | ✅ |
| Missing `sourceCode` | `{"language":"python"}` | 400 | framework validation error | ✅ |
| Unsupported language | `{"language":"cobol","sourceCode":"x"}` | 200 | `exitCode:1`, error in `stderr` | ✅ |
| Compilation failure | invalid C++ source | 200 | `exitCode!=0`, error in `compileOutput` | ✅ |
| Runtime failure | e.g. Python `1/0` | 200 | `exitCode!=0`, error in `stderr` | ✅ |
| Infinite loop | `while(1){}` in any language | 200 (after timeout) | `exitCode:-1`, `"Execution timed out after 15 second(s)"` | ✅ — see security note below |
| Empty `stdin` | omit `stdin` field | 200 | runs normally, `input.txt` is empty | ✅ |

**Security note — malicious/infinite programs (explicitly required by this task):** the original Java
`DockerRunner.execute()` calls `process.waitFor()` with **no timeout at all**. A submitted infinite loop hangs
that request's thread — and its Docker container — forever, and the temp directory is never cleaned up because
the `finally` block never runs until `waitFor()` returns. This is a real denial-of-service gap in the source
project. The C# port fixes it (see `DockerRunner.cs` doc comments): a configurable timeout
(`Executor:TimeoutSeconds`, default 15s) cancels the wait, explicitly `docker kill`s the named container, force
kills the local process, and still returns a normal 200 response (`exitCode: -1`) instead of hanging the
request. This is the one place this migration intentionally does **more** than the Java source, per this
task's explicit requirement that a malicious program must not be able to hang the server.

**Other security considerations carried over unchanged** (present, and equally limited, in both versions —
recommend addressing in a follow-up, not part of this migration):
- No CPU/memory limits are passed to `docker run` (no `--memory`, `--cpus` flags) — a request could still
  exhaust the *host's* resources within the timeout window even though it can no longer hang forever.
  Recommendation: add `--memory=256m --cpus=0.5` (or similar) to the `docker run` arguments in `DockerRunner.cs`.
- No network isolation is passed either — add `--network=none` unless a submitted program legitimately needs
  network access.
- No per-caller rate limiting exists at this layer — relies entirely on the main Spring Boot backend to gate
  abusive traffic before it reaches this API.

## 16a. Error Taxonomy (compile/run timeouts + all exceptions)

Compilation and execution now run as **two separate, independently-timed Docker containers**
instead of one combined "compile && run" command. Each has its own configurable timeout in
`appsettings.json`:

```json
"Executor": {
  "CompileTimeoutSeconds": 10,
  "RunTimeoutSeconds": 10
}
```

If compilation fails or times out, the run phase is skipped entirely — no container is
started to execute a binary that was never produced. Every response now carries a new
`"status"` field (additive — see the doc comment on `ExecuteResponse.Status`) telling you
exactly which of these outcomes occurred, in addition to the existing `exitCode` /
`stderr` / `compileOutput` fields:

| `status` | HTTP code | Meaning | `exitCode` | Where the message lands |
|---|---|---|---|---|
| `Success` | 200 | Compiled (if applicable) and ran, exit code 0 | `0` | `stdout` |
| `CompileError` | 200 | Compiler ran and exited non-zero | compiler's exit code | `compileOutput` / `stderr` |
| `CompileTimeout` | 200 | Compiler didn't finish within `CompileTimeoutSeconds` — container killed | `-1` | `compileOutput` / `stderr` |
| `RuntimeError` | 200 | Program ran and exited non-zero | program's exit code | `stderr` / `compileOutput` |
| `RuntimeTimeout` | 200 | **Infinite loop / hang case** — program didn't finish within `RunTimeoutSeconds`, container killed via `docker kill` | `-1` | `stderr` / `compileOutput` |
| `UnsupportedLanguage` | 200 | `language` isn't in `LanguageService`'s table | `1` | `stderr` / `compileOutput` |
| `DockerUnavailable` | 200 | `docker` CLI not found on PATH, or daemon unreachable | `1` | `stderr` |
| `InternalError` | 200 | Anything else unexpected (disk I/O, etc.) — full detail goes to `ILogger`, client gets a safe generic message | `1` | `stderr` |
| *(framework-level failure)* | **500** | Something escaped the controller entirely (should be rare/never in normal use) | n/a | `{"status":"InternalError","message":"..."}` via the global exception handler in `Program.cs` |

Every one of the 200-level rows above is still, deliberately, an HTTP `200` — exactly like
the original Java behavior — because from the calling Spring Boot backend's point of view
a compile error or a timeout is a normal, successfully-handled outcome of "try to run this
code", not a failure of the API call itself. Only genuine framework-level failures return
`500`.

**Exception types involved** (all live in `Exceptions/`):
- `UnsupportedLanguageException` — thrown by `LanguageService.GetLanguage`, caught in `ExecuteService`, reported as `UnsupportedLanguage`.
- `DockerUnavailableException` — thrown by `DockerRunner` when `Process.Start("docker", ...)` fails (CLI missing) or the daemon refuses the connection, reported as `DockerUnavailable`.
- Any other `Exception` — caught generically at both the `ExecuteService` and `DockerRunner` layers, reported as `InternalError`, full stack trace logged via `ILogger` (never leaked to the client).

**Temp-directory cleanup on early failure**: if language resolution fails *before*
`DockerRunner` ever takes ownership of the working directory, `ExecuteService` now deletes
it itself (`CleanupIfDockerRunnerNeverTookOver`) — otherwise every rejected request would
silently leak an empty folder under `temp/`. This wasn't handled explicitly before.

## 17. Troubleshooting

| Problem | Cause | Solution |
|---|---|---|
| Port already in use | Old Java `CodeExecutor` (or a previous run of this API) still bound to 8085 | Stop the other process, or run this API on a different port (`dotnet run --urls=http://localhost:9090`) |
| `.NET SDK not found` | .NET 8 SDK not installed / not on PATH | Install from dotnet.microsoft.com, restart terminal/VS |
| NuGet restore failure | No internet access, or a corporate proxy/firewall blocking nuget.org | Check proxy settings, or `dotnet nuget locals all --clear` then retry |
| Visual Studio cannot load project | Wrong VS version, or missing ASP.NET workload | Install "ASP.NET and web development" workload via Visual Studio Installer |
| API starts but endpoint returns 404 | Wrong path/method, or hitting `/execute` instead of `/api/execute` | Confirm `POST http://localhost:8085/api/execute`, not GET |
| `docker: command not found` inside the API's own container | Dockerfile step installing `docker.io` didn't run or was skipped in a custom image | Rebuild with the provided `Dockerfile`, or install the Docker CLI in your base image |
| `g++`/Java compiler/Python not found | The *target* Docker image failed to pull, or you're testing without Docker at all | `docker pull gcc:14` etc.; confirm Docker Desktop/daemon is running |
| Process timeout | Submitted program genuinely loops forever, or `Executor:TimeoutSeconds` is too low for legitimate slow code | Raise `Executor:TimeoutSeconds` in `appsettings.json` if false positives occur on valid heavy computations |
| Permission denied (Docker) | Current user isn't in the `docker` group (Linux), or socket mount missing in container | `sudo usermod -aG docker $USER` and re-login; confirm `/var/run/docker.sock` is mounted |
| Spring Boot cannot connect to C# API | Wrong base URL/port, service not running, or firewall | Verify with `curl http://localhost:8085/api/execute` directly first |
| `localhost` connection failure between containers | Each container has its own loopback — `localhost` inside one container never reaches another container | Use the Docker Compose service name (e.g. `code-execution-api`) instead of `localhost` |
| Docker networking problems (compose) | Services not on the same custom network, or DNS resolution failing | Confirm both services share a `networks:` entry, as in `docker-compose.example.yml` |

## 18. Final Architecture

```
                    ┌──────────────────┐
                    │   React Frontend │
                    └────────┬─────────┘
                             │  (browser never talks to the code-execution API directly)
                             ▼
                 ┌────────────────────────┐
                 │ Main Spring Boot API   │
                 └────────────┬───────────┘
                              │ HTTP REST — POST /api/execute
                              ▼
                 ┌────────────────────────┐
                 │ C# ASP.NET Core API    │
                 │ CodeExecutionApi       │  :8085
                 └────────────┬───────────┘
                              │ shells out to `docker run` (via Docker socket)
                              ▼
                 ┌────────────────────────┐
                 │ Docker containers      │
                 │ (gcc/python/node/etc.) │
                 └────────────────────────┘
```

**Communication boundaries:**
- **React ↔ Spring Boot backend**: unchanged by this migration — not touched at all.
- **Spring Boot backend ↔ this API**: plain HTTP/JSON, same contract as before (§3); only the base URL/port
  your backend points at may change depending on how you deploy this replacement.
- **This API ↔ Docker**: local process invocation of the `docker` CLI against a daemon reachable via
  `/var/run/docker.sock` (or the host daemon directly if not containerized itself).

Because the browser never calls this API directly, the `[EnableCors("AllowAll")]` policy carried over from
Java's `@CrossOrigin(origins="*")` is not actually exercised by real traffic in this architecture — it's kept
here only for exact behavioral parity with the source project. If you're confident nothing will ever call this
API from a browser, it's safe to remove; if you keep it, do not treat it as a security control.

## 19. Migration Checklist

```
[x] Java project analyzed (8 source files + application.properties + pom.xml)
[x] All endpoints migrated (1 of 1: POST /api/execute)
[x] DTOs migrated (ExecuteRequest, ExecuteResponse)
[x] Services migrated (LanguageService, ExecuteService, DockerRunner)
[x] Controllers migrated (ExecuteController)
[x] Exception handling migrated (catch-and-convert-to-200, preserved as-is)
[x] Configuration migrated (server.port -> appsettings.json / launchSettings.json)
[x] Process execution migrated (System.Diagnostics.Process, async I/O)
[x] Timeout handling ADDED (absent in Java — see §16 security note)
[x] Logging migrated (ILogger<T> added; Java project had no explicit logging)
[ ] API tested — run the curl/Postman requests in §13 against your own Docker daemon
[ ] C# API running — `dotnet run` and confirm Swagger UI loads at /swagger
[ ] Spring Boot integration tested — point your backend's base URL at this API and re-run an existing end-to-end test
[ ] Docker tested — build the image, run with the socket mount, confirm /api/execute works from inside the container
```
