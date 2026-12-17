---
name: jimmer-skills
description: "Build, debug, or review Jimmer ORM data access in Java and Kotlin: APT/KSP, immutable entity mapping, Fetchers, DTO language and Specifications, SQL queries, graph saves, transactions, and cache consistency. Use for Jimmer API choices, generated-code failures, unloaded/null semantics, and association mutation behavior."
---

# Jimmer Development

Use Jimmer as an ORM for reading and writing immutable data structures whose shape is chosen per business operation. Entity definitions are shared; loaded fields and associations vary by operation. Generated Drafts construct new immutable values. Do not apply JPA assumptions such as lazy proxies, managed mutable entities, dirty checking, or fixed cascade rules.

## Follow This Workflow

1. Inspect the existing project before proposing code.
   - Identify Java or Kotlin, Maven or Gradle, Jimmer version, database dialect, Spring usage, and the module that declares entities.
   - Preserve the existing version and coding style unless an upgrade is explicitly requested.
   - Inspect generated `Table`, `TableEx`, `Fetcher`, `Draft`, `Props`, and DTO APIs before choosing convenience methods.
2. Confirm code generation.
   - Use APT for Java and KSP for Kotlin.
   - Configure the processor in modules declaring entities or DTO files; Java DTO-only modules may need `@EnableDtoGeneration`.
   - Compile before diagnosing missing generated symbols.
3. Model the database.
   - Define immutable entity interfaces and explicit associations.
   - Distinguish an unloaded property from a loaded property whose value is `null`.
   - Back every business `@Key` with a real database uniqueness constraint.
4. Choose the read shape.
   - Use Fetchers for dynamic internal entity shapes.
   - Use Output DTOs when a static API contract is useful; keep an established Fetcher/entity return style when it already serves the contract.
   - Use Specification DTOs or conditional predicates for dynamic filters.
5. Choose the write semantics.
   - Use update/delete statements for local or set-based changes.
   - Use Input DTOs and Save Commands for aggregate or graph writes.
   - Select root and association save modes deliberately, distinguish ID-only references from nested objects, and choose Input DTO null handling before saving.
6. Verify generated SQL and behavior.
   - For implementation changes, compile and run relevant checks; inspect SQL, transaction boundaries, authorization predicates, affected rows, and association changes.

## Apply These Core Rules

- In entity save inputs, unloaded properties are ignored and loaded `null` values explicitly clear nullable data. Static Input DTOs do not automatically preserve omission: their default nullable-input modifier is `static`. Choose `fixed`, `static`, `dynamic`, or `fuzzy` to match the endpoint.
- Query only the required shape. Do not fetch complete graphs by default.
- Do not rely on lazy proxies. Use a Fetcher or generated DTO to request associations.
- Prefer generated DSL over string SQL. Mix native expressions only for database-specific features the DSL cannot express directly.
- Prefer Input DTOs at HTTP boundaries with only editable fields. Do not expose unrestricted entity-graph saving directly to clients or rely on `#allScalars` to exclude server-controlled fields.
- Place Spring transactions at the service boundary for multi-step writes.
- Batch association and transient-property loading. Association-level pagination can require `batch(1)` and introduce N+1; verify the actual query plan instead of promising every Fetcher is N+1-free.
- Global query filters are not a complete write-authorization mechanism. Enforce tenant/owner scope and allowed association targets in the mutation path.
- Inspect Jimmer `QueryReason` when an unexpected preliminary query appears.
- Do not edit generated Jimmer sources.
- Treat documentation examples as version-sensitive. Do not introduce optional cache, client generation, GraphQL, or remote associations unless they solve the requested problem.

## Route to the Relevant Reference

- Read [setup-modeling.md](references/setup-modeling.md) for dependencies, APT/KSP, Spring configuration, entity mapping, associations, nullability, generated code, and initial troubleshooting.
- Read [querying.md](references/querying.md) for `JSqlClient`/`KSqlClient`, dynamic predicates and joins, Fetchers, DTOs, Specification, aggregation, sorting, and pagination.
- Read [dto-language.md](references/dto-language.md) when defining `.dto` files, choosing view/input/specification shapes, mapping association IDs, flattening, or implementing omitted-versus-null request behavior.
- Read [mutations.md](references/mutations.md) for updates, deletes, Save Commands, root and association save modes, graph saving, Input DTOs, interceptors, locking, and mutation pitfalls.
- Read [spring-advanced.md](references/spring-advanced.md) for Spring transactions, Repository styles, `TransientResolver`, logical deletion, caching/client features, existing-project conventions, and verification.

## Prefer the Official Source Hierarchy

Use sources in this order when behavior or APIs are version-sensitive:

1. Existing project build files and compiled/generated APIs; source from the matching release tag when needed.
2. [Official overview](https://babyfish-ct.github.io/jimmer-doc/docs/overview/introduction) and the topic links in the references. The [Chinese documentation](https://babyfish-ct.github.io/jimmer-doc/zh/docs/overview/introduction) is also available.
3. [Jimmer GitHub repository](https://github.com/babyfish-ct/jimmer), matching release notes, and [documentation source](https://github.com/babyfish-ct/jimmer-doc).
4. [Official examples](https://github.com/babyfish-ct/jimmer-examples).

The reference guidance was checked against official documentation on 2026-11-12. The live site and GitHub `main` evolve independently of a project's installed version and may differ from each other. If documentation, examples, and compiled APIs disagree, verify the installed API and explain the difference. Do not hard-code a claimed latest version or treat roadmap items as implemented features.

## Verify the Result

For code changes, run the project's relevant build and tests. For Maven multi-module projects, prefer a scoped build such as:

```bash
mvn -pl <application-module> -am compile
mvn -pl <application-module> -am test
```

Confirm all of the following:

- APT/KSP generated sources compile.
- Queries return only the intended fields and associations.
- Dynamic filters do not create unintended joins or subqueries.
- Pagination uses the project's expected zero-based or adapted index.
- `@Key` definitions match database unique constraints.
- Input DTO conversion preserves the intended distinction between omitted, `null`, non-null, and empty association lists.
- Save and associated-save modes match full-submit or incremental-submit semantics, including ID-only target validation and intended dissociation.
- Multi-step writes share one transaction.
- Update and delete predicates enforce tenant, owner, or authorization scope.
- SQL logs show no N+1 loop, accidental full-graph replacement, or unexpected deletion.
