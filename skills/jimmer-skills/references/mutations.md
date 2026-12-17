# Mutations

## Contents

- Choose statement or graph mutation APIs
- Perform partial updates and deletes
- Construct immutable entities
- Use Save Commands and Input DTOs
- Select root and association save modes
- Handle dissociation, interceptors, locking, and failures

## Choose the Mutation Style

Use an update/delete statement for:

- Set-based changes.
- Status flags and counters.
- Partial incremental submissions.
- Changes that do not require loading or comparing an aggregate graph.

A focused Save Command also supports partial object updates: load only the ID/key and editable properties. Prefer the statement API when the change needs arithmetic, a set-based predicate, or authorization enforced directly in SQL. Draft interceptors belong to Save Commands; a direct update statement does not run them, so set required audit fields explicitly there.

Use a Save Command for:

- Full form submissions.
- Aggregate roots with nested associations.
- Inserts or updates chosen by ID or business key.
- Input DTOs representing the desired final graph state.

Do not force every mutation through Save Command. Do not reconstruct a complete graph for a local update.

## Perform Partial Updates

```java
MessageTable table = MessageTable.$;

int affected = sqlClient
        .createUpdate(table)
        .set(table.read(), true)
        .where(table.id().eq(messageId))
        .where(table.receiver().id().eq(currentUserId))
        .execute();
```

Include owner, tenant, logical-delete, or permission predicates in the mutation itself whenever possible. Do not assume query filters secure every write API. A zero affected-row count alone does not distinguish absence from lack of permission; use the endpoint's intended error policy.

Update joins are dialect-dependent. MySQL and PostgreSQL support different join/assignment rules; use an `exists` predicate or ID-based update when the configured dialect cannot express the requested join. Do not copy a multi-table MySQL update into another dialect.

## Delete Data

```java
sqlClient.deleteById(Book.class, id);
sqlClient.deleteByIds(Book.class, ids);
```

Delete Commands delete by ID(s) and handle mapped associations. `DeleteMode.AUTO` uses logical deletion for entities with `@LogicalDeleted`, otherwise physical deletion. `LOGICAL` requires a logical-delete mapping; `PHYSICAL` explicitly removes rows.

Use a delete statement for predicate-based deletion. A delete with joins can execute a SELECT for matching IDs followed by Delete Commands; it is not necessarily one SQL statement. Before deleting, review:

- `@OnDissociate` behavior.
- Foreign-key restrictions.
- Join-table cleanup.
- Logical-deletion configuration.
- Whether targets are shared by other aggregate roots.

Handle `SaveException.CannotDissociateTarget` as a domain conflict when deletion is legitimately blocked; do not hide it as an unknown server error.

For child-table dissociation, configure `@OnDissociate` on the child's foreign-key reference, such as `Book.store`, even when the operation starts from `BookStore.books`. Relevant actions are `CHECK` (reject dissociation), `SET_NULL` (requires a nullable foreign key), and `DELETE` (delete child objects). `NONE` delegates to configured checking behavior; `LAX` leaves the action to database constraints/cascades or permits dangling fake foreign keys. Command-level `setDissociateAction` overrides the annotation. Database cascades are not automatically observed by transaction triggers.

## Construct Immutable Values

Java:

```java
Book book = Immutables.createBook(draft -> {
    draft.setId(id);
    draft.setPrice(price);
});
```

Kotlin:

```kotlin
val book = Book {
    id = bookId
    price = newPrice
}
```

Only loaded properties participate in saving. An omitted property is ignored; an explicitly loaded `null` property clears the column or association according to mapping rules.

## Prefer Input DTOs at Boundaries

Define an Input DTO for request data and save it directly when the generated DTO supports the required graph:

```java
SimpleSaveResult<Book> result = sqlClient
        .saveCommand(input)
        .execute();
```

Use Input DTO validation and authorization before saving. Do not accept unrestricted entity graphs from clients because loaded-property and association-replacement semantics can expose more mutation power than the endpoint intends.

Choose the DTO null-handling mode before converting request data to entities. Java/Kotlin DTO nullability alone does not preserve an omitted property. Read [dto-language.md](dto-language.md) for fixed/static/dynamic/fuzzy inputs and generated presence tracking.

## Select the Root Save Mode

Root modes include:

- `UPSERT`: default; insert when absent, update when present.
- `INSERT_ONLY`: always insert; fail on conflicts.
- `INSERT_IF_ABSENT`: insert or ignore an existing row.
- `UPDATE_ONLY`: update by supplied ID or complete key; do not insert. Check the result when the endpoint requires the row to exist.
- `NON_IDEMPOTENT_UPSERT`: UPSERT when ID/key is supplied; otherwise unconditionally insert. Avoid it when repeated requests must remain idempotent.

`UPSERT`, `UPDATE_ONLY`, and `INSERT_IF_ABSENT` need a usable ID or a complete key. An object with neither is a wild object; use `INSERT_ONLY` for a deliberate new insert rather than weakening every save. Root `SaveMode` does not set the mode of nested objects.

Configure explicitly when endpoint semantics are strict:

```java
sqlClient
        .saveCommand(entity)
        .setMode(SaveMode.INSERT_ONLY)
        .execute();
```

If ID is absent, Jimmer can identify existing rows using `@Key`. Back the key with a database unique constraint. Where supported by the installed version, `@KeyUniqueConstraint` declares the constraint to Jimmer; it does not create it. Set MySQL's `noMoreUniqueConstraints = true` only when that assertion matches the real schema.

Inspect `QueryReason` when UPSERT executes an unexpected `SELECT`. Examples include missing unique-constraint metadata, nullable-key uniqueness semantics, non-transferable child ownership, interceptors, and transaction triggers. Jimmer prefers native database UPSERT when possible; a graph save still needs a transaction and is not one atomic SQL statement.

## Distinguish References from Nested Writes

- ID-only target: only establish/change the relationship; do not insert/update the referenced target. `@IdView` fields and DTO `id(...)` projections are convenient ways to construct these references.
- Key-only target: a nested write by default. Use property-specific `setKeyOnlyAsReference` when the key should identify an existing target without saving it.
- Target with additional loaded fields: a long association; recursively save that target using the configured association mode.

Adding a display field to an ID-only target changes it into a nested write. Keep selectable shared objects represented as IDs unless the endpoint intentionally owns their editable fields. Real foreign keys protect existence; fake foreign keys require configured ID-only target checking or an equivalent validation. Neither existence checking nor a foreign key proves tenant ownership or permission.

## Select the Association Save Mode

Association modes include:

- `APPEND`: unconditionally insert nested target objects; add relationships without removing omitted ones.
- `APPEND_IF_ABSENT`: insert missing nested targets/links; do not update existing target data or remove omitted relationships.
- `UPDATE`: update existing nested targets rather than inserting them.
- `MERGE`: insert or update nested targets; retain existing relationships omitted from the input.
- `REPLACE`: MERGE plus dissociation of omitted targets on post associations (inverse foreign-key and join-table associations).
- `VIOLENTLY_REPLACE`: clear old post associations/affected child data, then insert anew; accepts targets without ID/key but can cause deep deletion and trigger storms.

These target-save rules concern long associations. ID-only references do not cause target inserts merely because `APPEND` is selected. A foreign-key reference is a pre association (save target before root); inverse foreign-key and join-table associations are post associations. Replacement dissociation concerns post associations, not deleting referenced parents.

For `save`, `saveEntities`, and `saveInputs`, the documented default associated mode is `REPLACE`; insert shortcuts use `APPEND`. Confirm the exact convenience method in the installed version. A loaded empty collection under `REPLACE` removes all relationships; an unloaded collection is ignored.

Prefer property-specific configuration:

```java
sqlClient
        .saveCommand(book)
        .setAssociatedMode(
                BookProps.AUTHORS,
                AssociatedSaveMode.MERGE
        )
        .execute();
```

Use `setAssociatedModeAll` only when every loaded association intentionally shares the same semantics. Avoid `VIOLENTLY_REPLACE` for large or deeply shared graphs; it can be slow and can delete more data than intended.

For `BookStore.books`, Jimmer supplies each child's inverse `Book.store` automatically. Child transfer between different parents is conservatively rejected by default. Enable property-specific `TargetTransferMode.ALLOWED` only when reassignment is a permitted business operation; do not enable it globally just to eliminate a preliminary query. Bidirectional associations can be saved from either side in Jimmer; JPA's owning-side-only write rule does not apply.

## Distinguish Full and Incremental Submission

For full submission:

- Accept an Input DTO representing the complete editable aggregate.
- Use Save Command.
- Choose `REPLACE` only for associations the form fully owns.
- Validate that omitted versus empty collections are represented correctly.

For incremental submission:

- Use update statements, association commands, or focused save operations.
- Use `MERGE` or `APPEND` when submitted associations are partial.
- Do not submit an incomplete list under replacement semantics.

## Use Draft Interceptors for Audit Fields

```java
public class BaseEntityDraftInterceptor
        implements DraftInterceptor<BaseEntity, BaseEntityDraft> {

    @Override
    public void beforeSave(BaseEntityDraft draft, BaseEntity original) {
        if (!ImmutableObjects.isLoaded(draft, BaseEntityProps.UPDATE_TIME)) {
            draft.setUpdateTime(LocalDateTime.now());
        }
    }
}
```

Use `ImmutableObjects.isLoaded` to fill missing fields without replacing explicitly supplied values. Fields controlled by the server, such as tenant or audit principal, must instead be excluded from client-editable DTOs or assigned from trusted context.

With the documented `DraftInterceptor` API, `original == null` indicates insertion. For updates, `original` normally contains ID/key properties; declare `dependencies()` before reading other old fields. Do not change IDs or keys in `beforeSave`. If input normalization must change keys before identity resolution, check whether the installed version supports `DraftPreProcessor` and use its version-specific contract. Register handlers as Spring beans with the starter or explicitly with the client builder otherwise.

Do not assume a web login context exists in jobs, tests, migrations, or message consumers. Resolve audit principals defensively.

## Apply Transactions and Locking

Use a transaction when a business operation contains multiple reads or writes, cache refreshes, or dependent aggregate mutations.

Use optimistic locking for normal concurrent edits where conflicts should be detected. Use pessimistic locking only when the business invariant requires serialized access and the lock scope is controlled.

Do not replace a database constraint with application-only prechecks. Translate duplicate-key and Jimmer save exceptions into domain-level errors without exposing raw SQL details.

## Verify Mutations

Check:

- Generated SQL matches insert-only, update-only, or upsert intent.
- The affected-row count matches expectations.
- Auto-generated IDs are returned from the modified entity.
- No omitted property is accidentally loaded as `null` by request mapping.
- Association replacement removes only intended links or targets.
- MySQL batching and UPSERT behavior matches the configured driver and Jimmer version.
- Failure rolls back every related write.

## Official References

- [Save usage and partial objects](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/usage)
- [Root save modes](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/save-mode)
- [Association classification](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/association/classification)
- [Association save modes](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/association/associated-save-mode)
- [Child ownership and transfer](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/association/owner)
- [Dissociation](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/association/dissociation)
- [Update statements](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/update-statement)
- [Delete statements](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/delete-statement) and [Delete Commands](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/delete-command)
- [Draft interceptors](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/draft-interceptor)
- [Constraint error investigation](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/investigation)
