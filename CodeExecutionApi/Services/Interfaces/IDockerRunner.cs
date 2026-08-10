using CodeExecutionApi.Models;
using CodeExecutionApi.Models.DTOs;

namespace CodeExecutionApi.Services.Interfaces;

public interface IDockerRunner
{
    /// <summary>
    /// Runs the given language's compile+run command inside a Docker container,
    /// mounting workingDirectory as /app. Cleans up workingDirectory when done.
    /// </summary>
    Task<ExecuteResponse> ExecuteAsync(string workingDirectory, LanguageConfig config, CancellationToken cancellationToken);
}
