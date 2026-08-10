using CodeExecutionApi.Models.DTOs;
using CodeExecutionApi.Services.Interfaces;
using Microsoft.AspNetCore.Cors;
using Microsoft.AspNetCore.Mvc;

namespace CodeExecutionApi.Controllers;

/// <summary>
/// C# equivalent of controller/ExecuteController.java.
/// Route and verb preserved exactly: POST /api/execute.
/// </summary>
[ApiController]
[Route("api")]
[EnableCors("AllowAll")] // mirrors Java's @CrossOrigin(origins = "*") on this controller
public class ExecuteController : ControllerBase
{
    private readonly IExecuteService _executeService;

    public ExecuteController(IExecuteService executeService)
    {
        _executeService = executeService;
    }

    /// <summary>
    /// POST /api/execute
    /// Request body: { "language": string, "sourceCode": string, "stdin": string? }
    /// Response body: { "stdout", "stderr", "compileOutput", "exitCode", "time", "memory" }
    ///
    /// Note on status codes: like the Java controller (which returns the DTO directly,
    /// not a ResponseEntity), this always returns 200 OK when the request body itself is
    /// valid — compile errors, runtime errors, and unsupported languages are all reported
    /// *inside* the 200 response body (stderr/compileOutput/exitCode), not as HTTP error
    /// statuses. The only way to get a non-200 here is a validation failure (missing
    /// language/sourceCode), which both frameworks turn into an automatic 400 response
    /// before the controller method is even invoked.
    /// </summary>
    [HttpPost("execute")]
    public async Task<ActionResult<ExecuteResponse>> ExecuteCode(
        [FromBody] ExecuteRequest request,
        CancellationToken cancellationToken)
    {
        var result = await _executeService.ExecuteAsync(request, cancellationToken);
        return Ok(result);
    }
}
