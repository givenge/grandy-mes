# DTO Language and Input Semantics

## Contents

- Place and compile `.dto` sources
- Choose view, input, or specification
- Map fields and associations
- Preserve omitted versus null input
- Verify conversion and endpoint behavior

## Place and Compile DTO Sources

Put `.dto` files under `src/main/dto`, not resources. Without `export`, the path and filename match the entity's fully qualified name. With `export`, the filename and subdirectory are free and the target entity is explicit:

```text
export com.example.domain.Book
    -> package com.example.domain.dto
```

The default output package is the entity package plus `.dto`. The DTO module may differ from the entity module if it can access the entity, but it still needs APT/KSP. A Java module without entity declarations needs a class annotated with `@org.babyfish.jimmer.sql.EnableDtoGeneration`. See [setup-modeling.md](setup-modeling.md) for processor setup and DTO-only incremental rebuilds.

## Choose the DTO Kind

| Declaration | Purpose | Generated capability |
| --- | --- | --- |
| `BookView { ... }` | Static query output | `View<Book>`, entity conversion, matching Fetcher |
| `input BookInput { ... }` | Restricted graph-save input | `Input<Book>`, `toEntity()` |
| `specification BookSpecification { ... }` | Structured query criteria | Java/Kotlin Specification predicate generation; not an entity conversion |

Output DTOs are optional: use them for a stable contract or useful reshaping, rather than creating a static type for every Fetcher shape. An entity passed to a generated DTO constructor must have the fields required by that DTO loaded; query the DTO's shape directly when possible.

Assuming the example `Book` has an auto-generated ID, non-null `name`/`price`, a nullable `store`, and an `authors` collection:

```text
export com.example.domain.Book
    -> package com.example.domain.dto

BookView {
    id
    name
    price
    store {
        id
        name
    }
}

dynamic input UpdateBookInput {
    id!
    name?
    price?
    id(store)
}

specification BookSpecification {
    like/i(name)
    ge(price) as minPrice
    le(price) as maxPrice
    flat(store) {
        like/i(name) as storeName
    }
}
```

`id!` requires the generated nullable input ID to be non-null. For this example, omitted `name`/`price` leave their non-null entity properties unloaded; omitted `storeId` leaves `store` unloaded, and an explicit `storeId: null` clears the association. Actual save modes and write authorization remain service responsibilities; see [mutations.md](mutations.md).

## Map Only the Intended Fields

- `#allScalars` includes inherited scalar properties; `#allScalars(this)` restricts it to the current entity. `-property` excludes a DTO property, and `as` renames it. Explicitly list fields for inputs when inherited audit, tenant, or privilege fields must not be writable.
- `id(store)` maps a reference to `storeId`. `id(authors) as authorIds` maps a collection to its IDs. Neither requires `@IdView` on the entity. They create ID-only references when converted to entities; they do not validate access to the targets.
- Nested associations describe a fixed nested DTO shape and can cascade target writes for inputs. Use association IDs when the endpoint only changes links.
- `flat(store) { name as storeName }` flattens a reference association. View/input `flat` cannot flatten a collection; specification `flat` supports collections and generates existence predicates. Flattening nullable references can obscure whether the reference is absent or its fields are null; keep nesting when that distinction matters.
- Recursive output associations can use `childNodes*`; control depth/loading via the supported DTO/Fetcher configuration for the installed version. Do not construct circular object graphs.
- Inputs can map savable scalars, associations, and ID views; transient, formula, and remote association properties are not ordinary writable input fields.
- Specification properties are nullable criteria by default. Do not add `?` to them. Use QBE functions such as `like/i`, `ge`, `le`, `associatedIdIn`, and `null` according to the documented types and alias rules. An ignored null criterion differs from a predicate for SQL `IS NULL`.
- For input `name?` where the entity's `name` is non-null, a null DTO value leaves the entity property unloaded; it cannot write SQL `NULL`. Making a DTO field nullable and choosing the null handling of an already nullable entity field are different decisions.

Generated DTO annotations can carry validation constraints, but still apply the application's normal validation and authorization at the request boundary. Do not use `unsafe input` merely to silence nullability errors: it can make entity-to-DTO conversion fail for valid nullable entity data.

Newer documentation also describes DTO composition, fragments, multi-target files, and source bundles. Consult that chapter and the installed processor before adopting those features; use ordinary nested DTOs for a simple request.

## Preserve Omitted Versus Null Input

For a nullable input property mapping a nullable entity property, select a modifier according to the endpoint contract:

| Modifier | JSON property omitted | JSON explicitly `null` | JSON non-null |
| --- | --- | --- | --- |
| `fixed` | Deserialization rejects missing property | Load entity property as null | Load submitted value |
| `static` | Load entity property as null | Load entity property as null | Load submitted value |
| `dynamic` | Leave entity property unloaded | Load entity property as null | Load submitted value |
| `fuzzy` | Leave entity property unloaded | Leave entity property unloaded | Load submitted value |

`static` is the final default, not patch semantics. The configuration precedence is property modifier, input type modifier, processor option `jimmer.dto.defaultNullableInputModifier`, then `static`. Inspect the existing compiler configuration before assuming the final default applies.

Use `fixed` when every nullable field must be explicitly submitted, `dynamic` when omission means unchanged and null means clear, or `fuzzy` when null should also mean unchanged. `fuzzy` cannot clear a nullable column. Apply a modifier to a field (`dynamic id(store)`) or a type (`dynamic input UpdateBookInput`), with property modifiers overriding the type.

For HTTP JSON, `fixed` and `dynamic` rely on Jackson's generated deserialization support to track presence; use the normal Jackson `@RequestBody` path. Query/form binding or replacing Jackson with another serializer does not automatically retain those guarantees. Programmatic DTO construction must use the generated presence API when needed; inspect the actual generated class rather than guessing setter/loaded-flag names.

An association collection is normally non-null. An explicitly submitted empty collection under `REPLACE` removes existing links or dissociates children; this is separate from nullable-field handling. Check how the generated DTO represents a missing list before using it for partial submissions.

## Verify Conversion and Endpoint Behavior

For an input-contract change, cover omitted, explicit null, non-null, and empty-list cases that the endpoint accepts. Check `input.toEntity()` with `ImmutableObjects.isLoaded` as well as resulting database side effects. Verify required IDs, server-controlled fields, target authorization, association mode, and rollback on failure. Test actual Jackson binding when behavior depends on presence tracking.

For output DTOs, query the generated shape rather than converting an arbitrary partial entity. For Specifications, test inactive criteria and reference/collection filters with pagination; keep mandatory tenant/permission predicates outside client-controlled criteria.

## Official Sources

- [DTO language](https://babyfish-ct.github.io/jimmer-doc/docs/object/view/dto-language)
- [Input DTO usage](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/input-dto/dto-lang)
- [Nullable input modifiers](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/save-command/input-dto/null-handling)
- [Super QBE and Specifications](https://babyfish-ct.github.io/jimmer-doc/docs/query/super_qbe)
- [Querying DTO shapes](https://babyfish-ct.github.io/jimmer-doc/docs/query/object-fetcher/dto)
- [DTO composition](https://babyfish-ct.github.io/jimmer-doc/docs/object/view/composition)
