using CodeExecutionApi.Exceptions;
using CodeExecutionApi.Models;
using CodeExecutionApi.Services.Interfaces;

namespace CodeExecutionApi.Services;

/// <summary>
/// C# equivalent of service/LanguageService.java.
/// Holds the same hard-coded table of 7 supported languages with the exact same
/// Docker images, source file names, and compile/run commands as the Java version.
/// (Java's `executor.docker.image` property in application.properties was never
/// actually read by any class in the original project — LanguageService hard-codes
/// its own per-language image instead — so nothing is lost by not reading it here either.)
/// </summary>
public class LanguageService : ILanguageService
{
    private readonly Dictionary<string, LanguageConfig> _languages;

    public LanguageService()
    {
        _languages = new Dictionary<string, LanguageConfig>(StringComparer.OrdinalIgnoreCase)
        {
            ["java"] = new LanguageConfig(
                "eclipse-temurin:17",
                "Main.java",
                "javac Main.java",
                "java Main"),

            ["python"] = new LanguageConfig(
                "python:3.12",
                "main.py",
                "",
                "python main.py"),

            ["cpp"] = new LanguageConfig(
                "gcc:14",
                "main.cpp",
                "g++ main.cpp -o main",
                "./main"),

            ["c"] = new LanguageConfig(
                "gcc:14",
                "main.c",
                "gcc main.c -o main",
                "./main"),

            ["javascript"] = new LanguageConfig(
                "node:22",
                "main.js",
                "",
                "node main.js"),

            ["go"] = new LanguageConfig(
                "golang:1.23",
                "main.go",
                "",
                "go run main.go"),

            ["csharp"] = new LanguageConfig(
                "mcr.microsoft.com/dotnet/sdk:8.0",
                "Program.cs",
                "",
                "dotnet-script Program.cs"),
        };
    }

    public LanguageConfig GetLanguage(string language)
    {
        if (!_languages.TryGetValue(language, out var config))
        {
            // Matches Java: throw new RuntimeException("Unsupported language")
            throw new UnsupportedLanguageException("Unsupported language");
        }

        return config;
    }
}
