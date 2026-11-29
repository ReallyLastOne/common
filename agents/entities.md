# JPA entities

- Extend `AuditableEntity` (`common.model.AuditableEntity`) for an owned, mutable entity to get `createdBy`/`createdAt`/`modifiedBy`/`modifiedAt`/`deleted`/`version` for free. `common` defines it; see `../auth/agents/entities.md` for how a consuming module extends it (e.g. `Role`).
- An entity whose lifecycle isn't create/soft-delete/audit (a timestamp-tracked outbox/inbox row, for instance) stands on its own instead, carrying whatever timestamp columns it actually needs, and adds `@Builder` when every instance is built in one shot through `.builder()...build()`:
  ```java
  @Entity
  @Table(name = "event_messages")
  @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
  public class EventMessage {
      @Id
      @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "event_message_id_seq")
      @SequenceGenerator(name = "event_message_id_seq", sequenceName = "event_message_id_seq", allocationSize = 1)
      @Column(name = "event_message_id", nullable = false, updatable = false)
      private Long eventMessageId;
      ...
  }
  ```
- A read-only cross-schema view is `@Entity @Immutable @Getter @Setter @Table(schema = ...)`, `@Id` on the view's own key column, flat scalar fields:
  ```java
  @Entity
  @Table(name = "V_USERS", schema = AUTH_SCHEMA)
  @Getter @Setter @Immutable
  public class VUser {
      @Id private String userId;
      private String username;
      private String email;
      private boolean deleted;
  }
  ```
- Implement `ViewEntity` (`common.model.ViewEntity`) on a view entity exactly when it's listed through `PageService` for RSQL-filtered, paginated results (see `auth`'s `VRoleList`). A view fetched by a single derived/JPQL method doesn't need it.
- Column annotations follow the same rules as `../auth/agents/entities.md`: `nullable = false` for `NOT NULL`, `length = N` for a bounded `VARCHAR(N)`, `insertable = false, updatable = false` for a column the database populates on its own, `@Enumerated(EnumType.STRING)` plus a sized `length` for an enum column, `@JdbcTypeCode(SqlTypes.JSON)` with a `Map<String, Object>` field for a JSON column.
