using System.ComponentModel;
using System.Diagnostics;
using System.Text;
using CodeExecutionApi.Exceptions;
using CodeExecutionApi.Models;
using CodeExecutionApi.Models.DTOs;
using CodeExecutionApi.Services.Interfaces;
using CodeExecutionApi.Utilities;

namespace CodeExecutionApi.Services;

/// <summary>
/// C# equivalent of service/DockerRunner.java, restructured from the Java version's single
/// "compile &amp;&amp; run" shell command into two independently-timed phases. This is the
/// component responsible for preventing an infinite loop — in either the compiler itself
/// (e.g. a pathological template-metaprogramming recursion) or in the submitted program's
/// `main` — from hanging a request or leaking a container forever.
///
/// Compared to the original Java DockerRunner (which called process.waitFor() with NO
/// timeout at all, and only ran a single combined "compile &amp;&amp; run" container):
///   - Compilation and execution now run as two SEPARATE `docker run` invocations, each
///     with its own timeout (Executor:CompileTimeoutSeconds / Executor:RunTimeoutSeconds),
///     so a hung compiler and a hung program are reported as distinct, clearly-labeled
///     outcomes (see ExecutionStatus) instead of one generic failure.
///   - If compilation fails or times out, the run phase is skipped entirely — no point
///     spinning up a second container to execute a binary that was never produced.
///   - Every phase kills its container by name via `docker kill` on timeout (not just the
///     local `docker` CLI process — see the KillContainerAsync note below for why that
///     distinction matters), so a killed request never leaves an orphaned container running.
/// </summary>
public class DockerRunner : IDockerRunner
{
    private readonly ILogger<DockerRunner> _logger;
    private readonly int _compileTimeoutSeconds;
    private readonly int _runTimeoutSeconds;

    public DockerRunner(ILogger<DockerRunner> logger, IConfiguration configuration)
    {
        _logger = logger;
        _compileTimeoutSeconds = configuration.GetValue<int?>("Executor:CompileTimeoutSeconds") ?? 10;
        _runTimeoutSeconds = configuration.GetValue<int?>("Executor:RunTimeoutSeconds") ?? 10;
    }

    public async Task<ExecuteResponse> ExecuteAsync(string workingDirectory, LanguageConfig config, CancellationToken cancellationToken)
    {
        var response = new ExecuteResponse();
        var stopwatch = Stopwatch.StartNew();

        try
        {
            if (!string.IsNullOrWhiteSpace(config.CompileCommand))
            {
                var compileResult = await RunPhaseAsync(
                    workingDirectory, config.Image, config.CompileCommand, "compile", _compileTimeoutSeconds, cancellationToken);

                if (compileResult.TimedOut)
                {
                    var message = $"Compilation timed out after {_compileTimeoutSeconds} second(s)";
                    response.Status = ExecutionStatus.CompileTimeout;
                    response.ExitCode = -1;
                    response.CompileOutput = message;
                    response.Stderr = message;
                    return response;
                }

                if (compileResult.ExitCode != 0)
                {
                    var error = FirstNonEmpty(compileResult.Stderr, compileResult.Stdout);
                    response.Status = ExecutionStatus.CompileError;
                    response.ExitCode = compileResult.ExitCode;
                    response.CompileOutput = error;
                    response.Stderr = error;
                    return response;
                }
            }

            var runResult = await RunPhaseAsync(
                workingDirectory, config.Image, $"{config.RunCommand} < input.txt", "run", _runTimeoutSeconds, cancellationToken);

            if (runResult.TimedOut)
            {
                var message = $"Execution timed out after {_runTimeoutSeconds} second(s)";
                response.Status = ExecutionStatus.RuntimeTimeout;
                response.ExitCode = -1;
                response.Stderr = message;
                response.CompileOutput = message;
                return response;
            }

            response.ExitCode = runResult.ExitCode;

            if (runResult.ExitCode == 0)
            {
                response.Status = ExecutionStatus.Success;
                response.Stdout = runResult.Stdout.Trim();
            }
            else
            {
                var error = FirstNonEmpty(runResult.Stderr, runResult.Stdout);
                response.Status = ExecutionStatus.RuntimeError;
                response.Stderr = error;
                response.CompileOutput = error;
            }
        }
        catch (DockerUnavailableException e)
        {
            _logger.LogError(e, "Docker is unavailable");
            response.Status = ExecutionStatus.DockerUnavailable;
            response.ExitCode = 1;
            response.Stderr = e.Message;
        }
        catch (Exception e)
        {
            _logger.LogError(e, "Unexpected failure while running code");
            response.Status = ExecutionStatus.InternalError;
            response.ExitCode = 1;
            response.Stderr = "An unexpected error occurred while executing the code.";
        }
        finally
        {
            stopwatch.Stop();
            response.Time = Math.Round(stopwatch.Elapsed.TotalSeconds, 3);
            response.Memory = 0; // never measured, same as the Java version
            FileUtil.DeleteDirectory(workingDirectory);
        }

        return response;
    }

    private static string FirstNonEmpty(string primary, string fallback) =>
        string.IsNullOrEmpty(primary) ? fallback : primary;

    private record PhaseResult(bool TimedOut, int ExitCode, string Stdout, string Stderr);

    /// <summary>
    /// Runs one shell command inside a fresh, uniquely-named container, capped at
    /// timeoutSeconds. Used for both the compile phase and the run phase — each call is a
    /// completely independent container and a completely independent clock.
    /// </summary>
    private async Task<PhaseResult> RunPhaseAsync(
        string workingDirectory, string image, string command, string phaseLabel, int timeoutSeconds, CancellationToken cancellationToken)
    {
        var containerName = $"exec-{phaseLabel}-{Guid.NewGuid():N}";

        var startInfo = new ProcessStartInfo
        {
            FileName = "docker",
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            UseShellExecute = false,
            CreateNoWindow = true,
        };
        startInfo.ArgumentList.Add("run");
        startInfo.ArgumentList.Add("--rm");
        startInfo.ArgumentList.Add("--name");
        startInfo.ArgumentList.Add(containerName);
        startInfo.ArgumentList.Add("-v");
        startInfo.ArgumentList.Add($"{workingDirectory}:/app");
        startInfo.ArgumentList.Add("-w");
        startInfo.ArgumentList.Add("/app");
        startInfo.ArgumentList.Add(image);
        startInfo.ArgumentList.Add("sh");
        startInfo.ArgumentList.Add("-c");
        startInfo.ArgumentList.Add(command);

        using var process = new Process { StartInfo = startInfo, EnableRaisingEvents = true };

        var stdout = new StringBuilder();
        var stderr = new StringBuilder();
        process.OutputDataReceived += (_, e) => { if (e.Data != null) stdout.AppendLine(e.Data); };
        process.ErrorDataReceived += (_, e) => { if (e.Data != null) stderr.AppendLine(e.Data); };

        try
        {
            process.Start();
        }
        catch (Win32Exception e)
        {
            // Thrown when the "docker" executable itself can't be found on PATH.
            throw new DockerUnavailableException(
                "Could not start the Docker CLI. Is Docker Desktop installed and is 'docker' on PATH?", e);
        }

        process.BeginOutputReadLine();
        process.BeginErrorReadLine();

        using var timeoutCts = new CancellationTokenSource(TimeSpan.FromSeconds(timeoutSeconds));
        using var linkedCts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken, timeoutCts.Token);

        bool timedOut = false;
        try
        {
            await process.WaitForExitAsync(linkedCts.Token);
        }
        catch (OperationCanceledException)
        {
            timedOut = timeoutCts.IsCancellationRequested;
            await KillContainerAsync(containerName);
            TryKillProcess(process);
            try { await process.WaitForExitAsync(CancellationToken.None); } catch { /* best effort */ }
        }

        if (timedOut)
        {
            return new PhaseResult(TimedOut: true, ExitCode: -1, Stdout: string.Empty, Stderr: string.Empty);
        }

        // A daemon-connectivity failure surfaces as a normal non-zero exit from the
        // `docker` CLI (not a .NET exception) — detect it by its well-known message so it's
        // reported as DockerUnavailable rather than a generic CompileError/RuntimeError.
        var errorText = stderr.ToString();
        if (process.ExitCode != 0 && errorText.Contains("Cannot connect to the Docker daemon", StringComparison.OrdinalIgnoreCase))
        {
            throw new DockerUnavailableException("Docker daemon is not running or not reachable.");
        }

        return new PhaseResult(TimedOut: false, ExitCode: process.ExitCode, Stdout: stdout.ToString(), Stderr: stderr.ToString());
    }

    /// <summary>
    /// Killing the local `docker run` CLI process alone does not reliably stop the
    /// container on the daemon side, so timeouts must target the container by name
    /// explicitly via `docker kill`.
    /// </summary>
    private async Task KillContainerAsync(string containerName)
    {
        try
        {
            using var killProcess = Process.Start(new ProcessStartInfo
            {
                FileName = "docker",
                ArgumentList = { "kill", containerName },
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                UseShellExecute = false,
            });

            if (killProcess != null)
            {
                await killProcess.WaitForExitAsync();
            }
        }
        catch (Exception e)
        {
            _logger.LogWarning(e, "Failed to docker kill container {ContainerName}", containerName);
        }
    }

    private void TryKillProcess(Process process)
    {
        try
        {
            if (!process.HasExited)
            {
                process.Kill(entireProcessTree: true);
            }
        }
        catch
        {
            // process may have already exited between the check and the kill; ignore
        }
    }
}
