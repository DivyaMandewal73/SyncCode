using CodeExecutionApi.Services;
using CodeExecutionApi.Services.Interfaces;

var builder = WebApplication.CreateBuilder(args);

// ---------------------------------------------------------------------
// Kestrel port: mirrors Java's server.port=8085 from application.properties.
// Overridable without touching code via appsettings.json ("Kestrel:Endpoints:Http:Url"),
// the ASPNETCORE_URLS environment variable, or `dotnet run --urls=http://localhost:XXXX`.
// ---------------------------------------------------------------------
builder.WebHost.UseUrls(builder.Configuration["ASPNETCORE_URLS"] ?? "http://localhost:8085");

// ---------------------------------------------------------------------
// Controllers + JSON options.
// PropertyNamingPolicy = CamelCase matches Jackson's default serialization in the
// Java service (stdout, sourceCode, compileOutput, etc.), so the JSON on the wire
// is unchanged and the Spring Boot caller needs no DTO changes.
// ---------------------------------------------------------------------
builder.Services.AddControllers().AddJsonOptions(options =>
{
    options.JsonSerializerOptions.PropertyNamingPolicy = System.Text.Json.JsonNamingPolicy.CamelCase;
});

// ---------------------------------------------------------------------
// CORS: mirrors Java's @CrossOrigin(origins = "*") on ExecuteController.
// Kept identical to the Java behavior for parity. In this architecture the browser
// never calls this API directly (React -> Spring Boot -> this API), so this policy is
// not actually exercised in production traffic — see README "CORS" section for the
// recommendation to tighten or remove it once you confirm nothing calls this API
// directly from a browser.
// ---------------------------------------------------------------------
builder.Services.AddCors(options =>
{
    options.AddPolicy("AllowAll", policy =>
        policy.AllowAnyOrigin().AllowAnyMethod().AllowAnyHeader());
});

// ---------------------------------------------------------------------
// Dependency injection — one implementation per interface, constructor-injected,
// equivalent to Spring's @Service-annotated singletons wired via @Autowired.
// ---------------------------------------------------------------------
builder.Services.AddSingleton<ILanguageService, LanguageService>();
builder.Services.AddScoped<IDockerRunner, DockerRunner>();
builder.Services.AddScoped<IExecuteService, ExecuteService>();

// Swagger/OpenAPI — developer-testing convenience, not present in the Java project.
builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen();

var app = builder.Build();

if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

// ---------------------------------------------------------------------
// Global exception handler — a safety net, NOT the error-handling path for
// /api/execute business errors (those are all caught inside ExecuteService/
// DockerRunner and reported as 200 responses with an ExecutionStatus — see
// README "Error Taxonomy"). This only fires for something truly unexpected that
// escapes the controller entirely (e.g. a bug in framework/middleware code), and
// returns a consistent JSON error body instead of the default ASP.NET Core HTML
// error page, mirroring what a Spring Boot @ControllerAdvice fallback handler does.
// ---------------------------------------------------------------------
app.UseExceptionHandler(errorApp =>
{
    errorApp.Run(async context =>
    {
        var feature = context.Features.Get<Microsoft.AspNetCore.Diagnostics.IExceptionHandlerFeature>();
        var logger = context.RequestServices.GetRequiredService<ILogger<Program>>();
        logger.LogError(feature?.Error, "Unhandled exception");

        context.Response.StatusCode = StatusCodes.Status500InternalServerError;
        context.Response.ContentType = "application/json";
        await context.Response.WriteAsJsonAsync(new
        {
            status = "InternalError",
            message = "An unexpected server error occurred.",
        });
    });
});

app.UseCors("AllowAll");
app.MapControllers();

app.Run();
