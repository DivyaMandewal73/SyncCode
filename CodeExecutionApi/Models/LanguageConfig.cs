namespace CodeExecutionApi.Models;

/// <summary>
/// C# equivalent of model/LanguageConfig.java. Immutable value describing
/// how to compile/run one supported language inside a Docker container.
/// </summary>
public class LanguageConfig
{
    public string Image { get; }
    public string FileName { get; }
    public string CompileCommand { get; }
    public string RunCommand { get; }

    public LanguageConfig(string image, string fileName, string compileCommand, string runCommand)
    {
        Image = image;
        FileName = fileName;
        CompileCommand = compileCommand;
        RunCommand = runCommand;
    }
}
