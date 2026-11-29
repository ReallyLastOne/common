# DTOs

- A DTO is a record by default:
  ```java
  public record VersionDto(String module, String version) {}
  ```
- Use a Lombok `@Getter @Builder @NoArgsConstructor @AllArgsConstructor` class instead of a record specifically when the DTO needs to mirror an entity's own builder construction and round-trip through Jackson the same way that entity would — this module's outbox/inbox event DTO is built straight from its `EventMessage` entity's own builder-constructed fields for exactly this reason. Don't reach for this shape for an ordinary read/write DTO; default to a record.
- Validation annotations (`@NotNull`, `@NotBlank`, ...) and the `XCreateDto`/`XUpdateDto`/`XReadDto` split described in `../auth/agents/dtos.md` apply here the same way, the moment a feature in this module adds a `@RequestBody`-bound DTO.
