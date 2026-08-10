namespace CodeExecutionApi.Exceptions;

/// <summary>
/// Thrown when the `docker` process itself cannot be started (CLI not installed / not on
/// PATH — a Win32Exception from Process.Start gets wrapped into this) or when Docker
/// reports it cannot reach its daemon. Distinct from a program that ran INSIDE a container
/// and failed on its own — this means Docker never got the chance to run anything.
/// Caught in ExecuteService and reported as ExecutionStatus.DockerUnavailable.
/// </summary>
public class DockerUnavailableException : Exception
{
    public DockerUnavailableException(string message) : base(message) { }
    public DockerUnavailableException(string message, Exception inner) : base(message, inner) { }
}
