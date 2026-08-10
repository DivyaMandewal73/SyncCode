using CodeExecutionApi.Exceptions;
using CodeExecutionApi.Models;
using CodeExecutionApi.Models.DTOs;
using CodeExecutionApi.Services.Interfaces;
using CodeExecutionApi.Utilities;

namespace CodeExecutionApi.Services;

/// <summary>
/// C# equivalent of service/ExecuteService.java.
/// Orchestrates: create scratch dir -> resolve language -> write source + stdin ->
/// delegate to DockerRunner. This endpoint never throws back out to the controller in
/// normal operation — every failure is translated into a 200 response with a specific
/// ExecutionStatus so the caller can distinguish exactly what went wrong (see the
/// README's Error Taxonomy table for the full list).
/// </summary>
public class ExecuteService : IExecuteService
{
    private readonly IDockerRunner _dockerRunner;
    private readonly ILanguageService _languageService;
    private readonly ILogger<ExecuteService> _logger;

    public ExecuteService(IDockerRunner dockerRunner, ILanguageService languageService, ILogger<ExecuteService> logger)
    {
        _dockerRunner = dockerRunner;
        _languageService = languageService;
        _logger = logger;
    }

    public async Task<ExecuteResponse> ExecuteAsync(ExecuteRequest request, CancellationToken cancellationToken)
    {
        string? workingDirectory = null;

        try
        {
            workingDirectory = FileUtil.CreateTempDirectory();

            var config = _languageService.GetLanguage(request.Language!);

            await FileUtil.SaveSourceFileAsync(workingDirectory, config.FileName, request.SourceCode!, cancellationToken);
            await FileUtil.SaveInputFileAsync(workingDirectory, request.Stdin, cancellationToken);

            // From here on, DockerRunner owns cleanup of workingDirectory (it deletes it
            // in its own finally block once the Docker phases are done).
            return await _dockerRunner.ExecuteAsync(workingDirectory, config, cancellationToken);
        }
        catch (UnsupportedLanguageException e)
        {
            _logger.LogWarning("Unsupported language requested: {Language}", request.Language);
            CleanupIfDockerRunnerNeverTookOver(workingDirectory);

            return new ExecuteResponse
            {
                Status = ExecutionStatus.UnsupportedLanguage,
                ExitCode = 1,
                Stderr = e.Message,
                CompileOutput = e.Message,
            };
        }
        catch (Exception e)
        {
            _logger.LogError(e, "Execution request failed before reaching DockerRunner");
            CleanupIfDockerRunnerNeverTookOver(workingDirectory);

            return new ExecuteResponse
            {
                Status = ExecutionStatus.InternalError,
                ExitCode = 1,
                Stderr = "An unexpected error occurred while preparing the execution.",
            };
        }
    }

    /// <summary>
    /// If we created a temp directory but failed BEFORE handing off to DockerRunner (e.g.
    /// unsupported language, or a disk error while writing the source file), DockerRunner's
    /// own cleanup never runs, so we must delete it here instead — otherwise every rejected
    /// request would leak an empty folder under temp/.
    /// </summary>
    private static void CleanupIfDockerRunnerNeverTookOver(string? workingDirectory)
    {
        if (workingDirectory != null)
        {
            FileUtil.DeleteDirectory(workingDirectory);
        }
    }
}
