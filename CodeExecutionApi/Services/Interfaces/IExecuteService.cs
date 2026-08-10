using CodeExecutionApi.Models.DTOs;

namespace CodeExecutionApi.Services.Interfaces;

public interface IExecuteService
{
    Task<ExecuteResponse> ExecuteAsync(ExecuteRequest request, CancellationToken cancellationToken);
}
