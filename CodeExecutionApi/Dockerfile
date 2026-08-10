# ---------------------------------------------------------------------------
# Build stage
# ---------------------------------------------------------------------------
FROM mcr.microsoft.com/dotnet/sdk:8.0 AS build
WORKDIR /src

COPY CodeExecutionApi.csproj ./
RUN dotnet restore

COPY . .
RUN dotnet publish -c Release -o /app/publish

# ---------------------------------------------------------------------------
# Runtime stage
# ---------------------------------------------------------------------------
FROM mcr.microsoft.com/dotnet/aspnet:8.0 AS runtime
WORKDIR /app

# IMPORTANT: this API shells out to the `docker` CLI (DockerRunner.cs) to run
# submitted code inside per-request containers, exactly like the Java service did.
# That means this container needs the Docker CLI installed AND access to a Docker
# daemon socket at runtime (typically by bind-mounting the host's
# /var/run/docker.sock — "Docker outside of Docker"). This mirrors whatever
# arrangement the original Java service relied on; it was not solved by the Java
# Dockerfile either, since none was included in the uploaded project — you must
# provide the socket mount yourself when you containerize this API. See the
# docker-compose.yml in the README for a working example.
RUN apt-get update \
    && apt-get install -y --no-install-recommends docker.io \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/publish .

ENV ASPNETCORE_URLS=http://+:8085
EXPOSE 8085

ENTRYPOINT ["dotnet", "CodeExecutionApi.dll"]
