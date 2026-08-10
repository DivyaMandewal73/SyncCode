using System.Text.Json.Serialization;
using CodeExecutionApi.Models;

namespace CodeExecutionApi.Models.DTOs;

/// <summary>
/// C# equivalent of dto/ExecuteResponse.java, extended with one additive field.
/// Property names are camelCase on the wire (via Program.cs JSON options) to match
/// the Jackson-serialized JSON the Java service produced, so the Spring Boot caller's
/// deserialization code does not need to change.
/// </summary>
public class ExecuteResponse
{
    /// <summary>
    /// NEW field, not present in the original Java ExecuteResponse. Tells the caller
    /// exactly which of the outcomes in ExecutionStatus this response represents, instead
    /// of making them infer it from exitCode/stderr/compileOutput combinations. This is
    /// purely additive — Jackson ignores unknown JSON properties by default, so your
    /// existing Spring Boot ExecutorResponse class keeps working unmodified even if you
    /// don't add a matching field. Add a `private String status;` + getter/setter there
    /// whenever you want to start reading it.
    /// </summary>
    [JsonPropertyName("status")]
    public ExecutionStatus Status { get; set; } = ExecutionStatus.Success;

    /// <summary>Standard Output.</summary>
    [JsonPropertyName("stdout")]
    public string Stdout { get; set; } = string.Empty;

    /// <summary>Runtime Error.</summary>
    [JsonPropertyName("stderr")]
    public string Stderr { get; set; } = string.Empty;

    /// <summary>Compilation Error.</summary>
    [JsonPropertyName("compileOutput")]
    public string CompileOutput { get; set; } = string.Empty;

    /// <summary>Process Exit Code.</summary>
    [JsonPropertyName("exitCode")]
    public int ExitCode { get; set; }

    /// <summary>Execution Time (seconds).</summary>
    [JsonPropertyName("time")]
    public double Time { get; set; }

    /// <summary>Memory Used (KB). Always 0 today — see DockerRunner.cs notes.</summary>
    [JsonPropertyName("memory")]
    public double Memory { get; set; }
}
