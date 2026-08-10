using System.ComponentModel.DataAnnotations;
using System.Text.Json.Serialization;

namespace CodeExecutionApi.Models.DTOs;

/// <summary>
/// C# equivalent of dto/ExecuteRequest.java.
///
/// Java used @NotBlank (fails on null, "", and whitespace-only strings).
/// The closest single built-in .NET attribute is [Required], which only rejects
/// null (and, with AllowEmptyStrings = false, empty string) but NOT "   " (whitespace).
/// To match @NotBlank exactly we add a custom NotBlankAttribute below instead of
/// silently accepting whitespace-only input that the Java service would have rejected.
/// </summary>
public class ExecuteRequest
{
    [NotBlank(ErrorMessage = "Language is required")]
    [JsonPropertyName("language")]
    public string? Language { get; set; }

    [NotBlank(ErrorMessage = "Source code is required")]
    [JsonPropertyName("sourceCode")]
    public string? SourceCode { get; set; }

    /// <summary>Optional input for Scanner/System.in equivalent stdin redirection.</summary>
    [JsonPropertyName("stdin")]
    public string? Stdin { get; set; }
}

/// <summary>
/// Validation attribute matching Jakarta Bean Validation's @NotBlank semantics:
/// rejects null, empty string, and strings containing only whitespace.
/// </summary>
public class NotBlankAttribute : ValidationAttribute
{
    protected override ValidationResult? IsValid(object? value, ValidationContext validationContext)
    {
        if (value is not string s || string.IsNullOrWhiteSpace(s))
        {
            return new ValidationResult(ErrorMessage ?? $"{validationContext.MemberName} must not be blank");
        }

        return ValidationResult.Success;
    }
}
