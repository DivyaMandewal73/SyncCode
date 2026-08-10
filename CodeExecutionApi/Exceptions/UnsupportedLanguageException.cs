namespace CodeExecutionApi.Exceptions;

/// <summary>
/// Thrown by LanguageService.GetLanguage when the requested language is not configured.
/// Equivalent to the Java service throwing `new RuntimeException("Unsupported language")`.
/// Given a distinct type (rather than reusing raw Exception) purely so it's easy to catch
/// selectively later if you ever want to return a different status code for it — today it
/// is caught by the same generic catch block in ExecuteService, exactly like the Java code.
/// </summary>
public class UnsupportedLanguageException : Exception
{
    public UnsupportedLanguageException(string message) : base(message) { }
}
