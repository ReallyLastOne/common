# Conventions

`common` provides fundamental functionality that is independent of any single feature module — security, persistence base types, paging, messaging, i18n, exception handling. It isn't a feature module itself: code here should stay generic and reusable, and the actual feature modules (`auth`, `stock-market`, ...) are the ones that depend on and build on top of it, not the other way around.

- `entities.md` — JPA entity shapes: the `AuditableEntity` superclass, outbox/inbox-style entities, read-only cross-schema view entities, the `ViewEntity` marker.
- `repositories.md` — the `DeletableRepository`/`AuditableRepository` base interfaces this module owns, plus derived/JPQL/native-query patterns.
- `services.md` — service/interface pairing, `MANDATORY`-propagation transactions, `@ConditionalOnProperty` opt-in features.
- `dtos.md` — the DTO shapes used in this module.
- `controllers.md` — the controller shape used in this module.
- `tests.md` — how to write and run tests for this module.
- `general.md` — comments, git staging.
