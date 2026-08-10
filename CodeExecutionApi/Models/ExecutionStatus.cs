using System.Text.Json.Serialization;

namespace CodeExecutionApi.Models;

/// <summary>
/// Every distinct outcome ExecuteResponse.Status can carry. This is the single source
/// of truth for "all the errors and exceptions" this API can produce for a request that
/// reaches ExecuteService — see ExecuteResponse.Status doc comment and the README's
/// Error Taxonomy section for the exact meaning, HTTP status, and populated fields for
/// each value.
///
/// Serialized as the string name (not a number) so it reads clearly on the wire and in
/// Spring Boot logs without needing a lookup table, e.g. "status": "CompileTimeout".
/// </summary>
[JsonConverter(typeof(JsonStringEnumConverter))]
public enum ExecutionStatus
{
    /// <summary>Code compiled (if applicable) and ran to completion with exit code 0.</summary>
    Success,

    /// <summary>Compiler ran and exited non-zero before the compile timeout elapsed.</summary>
    CompileError,

    /// <summary>Compilation did not finish within Executor:CompileTimeoutSeconds — killed.</summary>
    CompileTimeout,

    /// <summary>Program compiled (if applicable) but exited non-zero at runtime.</summary>
    RuntimeError,

    /// <summary>Program did not finish within Executor:RunTimeoutSeconds — killed. This is
    /// the case that specifically prevents an infinite loop from hanging the server.</summary>
    RuntimeTimeout,

    /// <summary>Requested `language` value has no entry in LanguageService's table.</summary>
    UnsupportedLanguage,

    /// <summary>The `docker` CLI could not be started at all (not installed / not on PATH),
    /// or the Docker daemon refused the connection. Distinct from a program that ran inside
    /// Docker and failed — this means Docker itself couldn't be reached.</summary>
    DockerUnavailable,

    /// <summary>Anything else unexpected (disk I/O failure creating the temp folder, etc.).
    /// Full detail is logged server-side via ILogger; the client only sees a safe summary.</summary>
    InternalError,
}
