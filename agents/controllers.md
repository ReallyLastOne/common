# Controllers

- `@RestController`, `@RequiredArgsConstructor`, `@RequestMapping` built from `common.utils.Constants.API_PREFIX` (`"/api"`) — every endpoint in this module is rooted there.
- One field per bean the controller needs (a service, `BuildProperties`, ...), injected through the constructor Lombok generates via `@RequiredArgsConstructor`.
- Every endpoint has `@Operation(summary = "...")` and a `@Tag(name = "...")` on the class.
- An endpoint open to any caller is `@PermitAll`; one that needs authorization gets `@PreAuthorize(...)` directly on the controller method.
- Persistence and domain rules always live in the service, never in the controller. How much the controller method itself does depends on the endpoint: a method with nothing to decide is a one-line delegation (`VersionController.getVersion()`), but a controller method is free to resolve a path variable, pick which service method to call, or assemble the response, when the endpoint's shape actually calls for it.
- Request bodies: `@RequestBody @Valid XDto`. Path variables: `@PathVariable Long id` (or `String id` for UUID-as-string entities). Validation failures and thrown exceptions are already handled by `GlobalControllerAdvice` — a controller method doesn't need its own try/catch.

## Reference

```java
@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "Version")
public class VersionController {

    private final BuildProperties buildProperties;

    @Operation(summary = "Get the module name and API version")
    @PermitAll
    @GetMapping(API_PREFIX + "/${app.module}/version")
    public VersionDto getVersion() {
        return new VersionDto(buildProperties.getName(), buildProperties.getVersion());
    }
}
```

See `tests.md` for how to verify a controller added here — through a plain unit test of whatever it calls, since this module has no `@SpringBootApplication` class to anchor a web-slice test against.
