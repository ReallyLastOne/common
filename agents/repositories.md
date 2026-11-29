# Repositories

- Every repository is a Spring Data JPA interface. Persistence access goes through a derived method or `@Query`.
- `common` owns the two generic base interfaces consuming modules extend for soft-delete/existence behaviour:
  - `DeletableRepository<T, ID>` (`@NoRepositoryBean`, extends `JpaRepository<T, ID>`): `findByIdNotDeleted`, `findAllByIdNotDeleted`, `existsByIdNotDeleted`, `countByIdNotDeleted`, `countByIds`, `countByIdsNotDeleted`. Extend this for any entity or view carrying a `deleted` column.
  - `AuditableRepository<T extends AuditableEntity, ID>` (extends `DeletableRepository`): adds the mutating `markAsDeleted`, `restore`, `markAllAsDeleted`, `restoreAll`. Extend this for entities that extend `AuditableEntity`.
  Each method is implemented once with generic JPQL using `#{#entityName}`/`id(e)` SpEL, e.g.:
  ```java
  @Query("select e from #{#entityName} e where id(e) = :id and e.deleted = false")
  Optional<T> findByIdNotDeleted(ID id);
  ```
  so the same implementation applies to every entity that extends the interface.
- A read-only view queried directly extends whichever base fits its columns:
  - A `deleted` column present: `VUserRepository extends DeletableRepository<VUser, String>` (empty body — behaviour comes entirely from the base interface).
  - No `deleted` column: plain `JpaRepository<T, ID>` plus its own method, as in `VUserPermissionRepository extends JpaRepository<VUserPermission, String>`.
- Custom logic beyond a derived method name is a `@Query` using JPQL with `#{#entityName}`:
  ```java
  @Query("select distinct up.permission from #{#entityName} up where up.userId = :userId")
  List<String> findByUserId(@Param("userId") String userId);
  ```
- SQL with no JPQL equivalent is a `@Query(nativeQuery = true)`. `EventMessageRepository` has two, each covering exactly this case:
  ```java
  @Query(value = "SELECT * FROM event_messages WHERE incoming = false AND processed_at IS NULL ORDER BY event_message_id LIMIT :limit FOR UPDATE SKIP LOCKED",
          nativeQuery = true)
  List<EventMessage> lockPendingOutbox(@Param("limit") int limit);
  ```
  for row-locking via `FOR UPDATE SKIP LOCKED`, and an `INSERT ... ON CONFLICT (...) DO NOTHING` upsert for `insertInboxIfAbsent`.
