using CodeExecutionApi.Models;

namespace CodeExecutionApi.Services.Interfaces;

public interface ILanguageService
{
    /// <summary>
    /// Looks up the LanguageConfig for a language key (case-insensitive).
    /// Throws UnsupportedLanguageException if the language is not configured.
    /// </summary>
    LanguageConfig GetLanguage(string language);
}
