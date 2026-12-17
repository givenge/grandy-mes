# Querying

## Contents

- Query lifecycle and single-row results
- Dynamic predicates, joins, and collection existence
- Fetcher shapes, batching, and recursion
- Output DTOs and Specifications
- Sorting, pagination, aggregates, and streaming
- SQL diagnostics and official references

Examples assume the corresponding `Book`, `BookStore`, and generated types exist; adapt names to the project's model and installed APIs.

## Use the SQL Client and Query Lifecycle

Inject `JSqlClient` in Java or `KSqlClient` in Kotlin. The client is a shared, stateless entry point for one data source; mutable query builders are local to an operation.

Java:

```java
BookTable table = BookTable.$;

List<Book> books = sqlClient
        .createQuery(table)
        .whereIf(name != null && !name.isEmpty(), table.name().eq(name))
        .whereIf(minPrice != null, () -> table.price().ge(minPrice))
        .whereIf(maxPrice != null, () -> table.price().le(maxPrice))
        .orderBy(table.name(), table.edition().desc(), table.id())
        .select(table)
        .execute();
```

Kotlin:

```kotlin
val books = sqlClient
    .createQuery(Book::class) {
        name?.takeIf { it.isNotEmpty() }?.let {
            where(table.name eq it)
        }
        minPrice?.let { where(table.price ge it) }
        maxPrice?.let { where(table.price le it) }
        orderBy(table.name, table.edition.desc(), table.id)
        select(table)
    }
    .execute()
```

Before `select`, operations such as `where`, `orderBy`, and `groupBy` mutate the builder. After `select`, operations such as `limit`, `distinct`, and `forUpdate` return a new query: retain the returned value or continue the chain. Building a query does not execute SQL.

Choose the terminal operation by cardinality:

- `execute()`: list of results.
- `fetchOne()`: exactly one row; zero or multiple rows fail.
- `fetchOneOrNull()`: zero or one row; multiple rows fail.
- `fetchOptional()`: Java `Optional` equivalent when available.

`select(table)` requests the default entity shape, including scalar fields; it does not recursively load associations. Use a Fetcher or DTO to narrow the result or load a graph.

## Build Dynamic Predicates

Use the project's supported conditional helpers (`eqIf`, `ilikeIf`, `betweenIf`, etc.) or `whereIf`. Kotlin's lambda DSL can use ordinary `if` and nullable `let` blocks.

Java evaluates ordinary method arguments even when `whereIf`'s condition is false. Delay unsafe expression construction with its supplier overload, as in `whereIf(minPrice != null, () -> table.price().ge(minPrice))`. `eq(null)` becomes `isNull()` and `ne(null)` becomes `isNotNull()`; passing null to most other comparisons is invalid. Choose explicitly between “ignore this filter” and “search for SQL NULL”.

Use `Predicate.and` and `Predicate.or` for grouped conditions. Verify conditional helper semantics for empty strings and empty collections before relying on them for a public search contract.

## Traverse Associations Without Multiplying Root Rows

Reference traversal expresses a join for filtering or sorting:

```java
.whereIf(storeName != null && !storeName.isEmpty(),
        () -> table.store().name().ilike(storeName))
```

Jimmer removes unused dynamic joins and merges compatible joins. Choose an explicit inner or outer join when the distinction affects missing associated objects; a nullable association alone does not specify every query's desired join semantics.

Root `Table` exposes reference joins. `TableEx` additionally exposes collection joins, which can multiply root rows and corrupt pagination or counts. Subqueries and mutation statements can use `TableEx`; a root query can explicitly opt in through `asTableEx()`, making the caller responsible for the resulting row semantics. Do not use collection joins plus JVM deduplication as a pagination fix.

For “books having at least one matching author”, use the generated collection predicate, which creates a correlated `EXISTS` subquery:

```java
.whereIf(authorName != null && !authorName.isEmpty(),
        () -> table.authors(author -> Predicate.or(
                author.firstName().ilike(authorName),
                author.lastName().ilike(authorName)
        )))
```

Jimmer supplies the parent/child correlation. Multiple implicit predicates for the same association within the same `and`, `or`, or `not` group can merge into one subquery. Do not assume two `authors(...)` calls express two independently matching authors; use explicit subqueries when separate existence conditions are required, and inspect the SQL.

Filtering an association and fetching it are separate operations: a root predicate does not automatically restrict the collection returned by a Fetcher. Configure the Fetcher's association filter when the result should include only matching children.

## Control Entity Shape with Fetchers

```java
List<Book> books = sqlClient
        .createQuery(table)
        .select(table.fetch(
                BookFetcher.$
                        .name()
                        .edition()
                        .price()
                        .store(BookStoreFetcher.$.name())
        ))
        .execute();
```

The identifier is included automatically. Use `allScalarFields()` only when all scalar fields are actually needed; it does not mean all associations. Fetcher association loading normally batches across root objects, so several SQL statements can be expected without being N+1. Large batches may be split according to `default-batch-size` and `default-list-batch-size` or field-specific configuration.

Fetcher field configuration can control association filtering, sorting, batch size, and supported fetching strategy. Forcing a join is not a general optimization: inspect the resulting SQL and database plan first.

Association-level `limit(limit, offset)` is a special case: the documented implementation requires `batch(1)` and introduces N+1 queries. Do not add per-parent pagination casually to a list endpoint or claim every Fetcher configuration is free of N+1.

Do not access an unloaded field expecting a lazy proxy. Request the required shape before access.

## Fetch Trees Deliberately

For a self-reference, use the generated recursive Fetcher operation rather than making one query per node. For a model whose collection is `childNodes`:

```java
TreeNodeFetcher.$
        .name()
        .recursiveChildNodes(config -> config.depth(2))
```

Generated recursive names follow the actual association. Unlimited recursion, a depth bound, or a node-specific recursion predicate are available in the documented DSL; choose the smallest shape the use case needs. Fetching typically proceeds in batches by level, so query count can depend on depth and batch size.

When recursion stops at a configured bound, the deeper association is unloaded, not an empty collection. Preserve this distinction when serializing or converting to a tree UI. Do not equate a recursive Fetcher with a database recursive CTE; use only the SQL features supported by the installed version.

## Use Output DTOs and Specifications

For stable API contracts, generate an Output DTO and query it directly:

```java
List<BookView> books = sqlClient
        .createQuery(table)
        .select(table.fetch(BookView.class))
        .execute();

BookView book = sqlClient.findById(BookView.class, id);
```

Use a generated Specification for reusable structured criteria while keeping service-side authorization explicit:

```java
List<BookView> books = sqlClient
        .createQuery(table)
        .where(specification)
        .where(table.store().id().eq(authorizedStoreId))
        .select(table.fetch(BookView.class))
        .execute();
```

Read [dto-language.md](dto-language.md) for DTO definitions, flattening, Specification predicates, and Input DTO semantics. DTO projections are compiled into Fetchers; avoid loading a complete entity graph and then discarding most fields in a mapper.

## Sort and Paginate

Use generated expressions for fixed ordering. `Order.makeOrders(table, sort)` parses dynamic sort codes, including paths through reference associations. Whitelist permitted properties and directions before accepting client codes; reject malformed or disallowed codes instead of passing raw strings to native SQL. Reference-path sorting can introduce joins.

Add a stable tie-breaker such as the primary key for pagination. Verify database support before using `nullsFirst()` or `nullsLast()`; the documented alternative is a case expression where native NULL ordering is unsupported.

```java
Page<Book> page = sqlClient
        .createQuery(table)
        .orderBy(table.name(), table.edition().desc(), table.id())
        .select(table.fetch(BookFetcher.$.name().edition()))
        .fetchPage(pageIndex, pageSize);
```

`fetchPage(pageIndex, pageSize)` uses a zero-based page index and automatically produces a count query. Adapt a one-based HTTP API once at its boundary. Validate nonnegative indexes and a positive, bounded page size there. Jimmer's `Page` differs from Spring Data's `Page`; use the project's existing conversion or page factory where needed.

When the installed API exposes `fetchSlice(limit, offset)`, use it for a page of rows with first/last-slice information when a total is unnecessary. Its `offset` is a row offset, not a page index. It fetches up to `limit + 1` rows to detect a following slice and does not run a count query. `limit(limit, offset)` returns only the requested rows and no page metadata.

Automatic paging/count optimizations are not a reason to ignore joins, distinct selections, or grouped reports. Inspect the count SQL and confirm that the query counts the intended roots; do not assume every grouped projection can use the ordinary `fetchPage` count path.

## Select Scalars, Tuples, Aggregates, or Streams

Select expressions or tuples when the result is a report rather than an entity. Aggregate in SQL using `groupBy`/`having` and aggregate expressions instead of loading objects for JVM aggregation.

For database-specific expressions, use the native-expression DSL with placeholders such as `%e` for DSL expressions and `%v` for bound values. Keep the SQL template trusted; bind values and never concatenate request input. Use `JdbcTemplate` for a complete native report when it fits the existing project and shares the intended transaction.

For large sequential exports, inspect the installed cursor APIs (`forEach` or `stream`). Close a JDBC-backed stream with Java try-with-resources or Kotlin `use`. The documented `stream` implementation rejects Fetchers requiring secondary association queries; do not promise arbitrary graph streaming. Driver fetch-size behavior and transaction lifetime also affect whether rows are actually streamed.

## Diagnose Query Problems

Inspect SQL before adding joins or caches. Check for calls inside loops, non-batched transient resolvers, excessive graph depth, association-level pagination, and overly small batches. A batched graph query can legitimately issue multiple statements; compare query growth with root count and depth.

For unexpected joins, trace the active predicate, selection, ordering, and Fetcher strategy. For missing joins, check whether an optional predicate was inactive. For incorrect collection filtering or root counts, inspect implicit-subquery merging and any `asTableEx()` usage.

## Official References

- [Query lifecycle and streaming](https://babyfish-ct.github.io/jimmer-doc/docs/query/usage)
- [Dynamic filtering and Java argument evaluation](https://babyfish-ct.github.io/jimmer-doc/docs/query/dynamic-where)
- [Table/TableEx and pagination safety](https://babyfish-ct.github.io/jimmer-doc/docs/query/dynamic-join/table-ex)
- [Implicit subqueries and merging](https://babyfish-ct.github.io/jimmer-doc/docs/query/implicit-subquery)
- [Fetcher basics](https://babyfish-ct.github.io/jimmer-doc/docs/query/object-fetcher/usage), [associations](https://babyfish-ct.github.io/jimmer-doc/docs/query/object-fetcher/association), and [recursion](https://babyfish-ct.github.io/jimmer-doc/docs/query/object-fetcher/recursive)
- [Querying DTOs](https://babyfish-ct.github.io/jimmer-doc/docs/query/object-fetcher/dto)
- [Dynamic ordering](https://babyfish-ct.github.io/jimmer-doc/docs/query/dynamic-order)
- [Paging usage](https://babyfish-ct.github.io/jimmer-doc/docs/query/paging/usage)
- [Native SQL expressions](https://babyfish-ct.github.io/jimmer-doc/docs/query/native-sql)
- [`fetchSlice` contract](https://github.com/babyfish-ct/jimmer/blob/main/project/jimmer-sql/src/main/java/org/babyfish/jimmer/sql/ast/query/ConfigurableRootQuery.java) and [implementation](https://github.com/babyfish-ct/jimmer/blob/main/project/jimmer-sql/src/main/java/org/babyfish/jimmer/sql/ast/impl/query/ConfigurableRootQueryImpl.java)

Documentation and main-branch source were checked on 2026-11-12. Compile against the project's pinned version before copying version-sensitive APIs.
