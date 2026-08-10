namespace CodeExecutionApi.Utilities;

/// <summary>
/// C# equivalent of util/FileUtil.java. Static helpers for creating a per-request
/// scratch directory, writing the source/input files into it, and cleaning it up.
/// </summary>
public static class FileUtil
{
    /// <summary>
    /// Creates a unique temporary working directory, e.g. temp/9d7d7a7b-7e8f-4d4d/,
    /// relative to the process's current working directory — same layout as the Java
    /// service (Paths.get("temp")).
    /// </summary>
    public static string CreateTempDirectory(string tempRootName = "temp")
    {
        var tempRoot = Path.Combine(Directory.GetCurrentDirectory(), tempRootName);
        Directory.CreateDirectory(tempRoot); // no-op if it already exists, same as Java's Files.exists check

        var workingDir = Path.Combine(tempRoot, Guid.NewGuid().ToString());
        Directory.CreateDirectory(workingDir);

        return workingDir;
    }

    /// <summary>Saves the submitted source code under the language's expected file name.</summary>
    public static async Task SaveSourceFileAsync(string folder, string fileName, string code, CancellationToken cancellationToken)
    {
        await File.WriteAllTextAsync(Path.Combine(folder, fileName), code, cancellationToken);
    }

    /// <summary>Saves stdin into input.txt (empty file when stdin is null, matching Java).</summary>
    public static async Task SaveInputFileAsync(string workingDir, string? stdin, CancellationToken cancellationToken)
    {
        stdin ??= string.Empty;
        await File.WriteAllTextAsync(Path.Combine(workingDir, "input.txt"), stdin, cancellationToken);
    }

    /// <summary>
    /// Deletes the working directory recursively. Java walked the tree and deleted
    /// depth-first manually; .NET's Directory.Delete(path, recursive: true) does the
    /// same thing natively, so we use that directly instead of reimplementing the walk.
    /// Mirrors the Java version's "ignore delete failures" behavior (best-effort cleanup).
    /// </summary>
    public static void DeleteDirectory(string directory)
    {
        try
        {
            if (Directory.Exists(directory))
            {
                Directory.Delete(directory, recursive: true);
            }
        }
        catch (IOException)
        {
            // best-effort cleanup, same as Java's e.printStackTrace()-and-continue behavior
        }
        catch (UnauthorizedAccessException)
        {
        }
    }
}
