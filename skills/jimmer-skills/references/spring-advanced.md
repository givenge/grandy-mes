# Spring and Advanced Usage

## Contents

- Integrate Spring transactions
- Organize repositories and services
- Implement transient and calculated properties
- Use logical deletion, global filters, and multiple data sources
- Choose trigger and cache-consistency mechanisms
- Decide when to use client generation, GraphQL, or native SQL
- Audit an existing Jimmer project

## Integrate Spring Transactions

With `jimmer-spring-boot-starter`, inject `JSqlClient` or `KSqlClient` and use normal Spring transactions:

```java
@Transactional(rollbackFor = Exception.class)
public void saveAggregate(Input input) {
    // Jimmer and JdbcTemplate share this transaction when they use the same DataSource.
}
```

Without the starter, configure the Jimmer `ConnectionManager` with Spring's `DataSourceUtils`:

- Borrow with `DataSourceUtils.getConnection(dataSource)`.
- Release with `DataSourceUtils.releaseConnection(connection, dataSource)`.
- Do not use plain `dataSource.getConnection()` and `connection.close()` when participating in Spring transactions.

Jimmer's SQL client is stateless. Create one client per data source and avoid request-scoped wrappers.

The starter integrates connection management; it does not make an arbitrary service operation transactional. Put multi-step writes inside a Spring transaction, and account for proxy boundaries and rollback rules. A service self-call does not apply a new `@Transactional` interceptor.

## Handle Multiple Data Sources

Associate each client with the intended data source and transaction manager. An ordinary local transaction does not make writes to two independent data sources atomic.

Jimmer also documents `JimmerTransactionManager` plus `TransactionalSqlClients` for local transaction routing: the injected SQL-client proxy selects the client of the transaction manager chosen by `@Transactional("tm1")` or `@Transactional("tm2")`. That proxy requires an active AOP transaction managed by `JimmerTransactionManager`; it cannot select a data source outside such a transaction. Keep a working direct-client/qualifier setup rather than replacing it unnecessarily. Consult the installed starter API before copying factory names from the multi-data-source documentation.

## Organize Repository and Service Responsibilities

Either use direct `JSqlClient` calls in repositories/services or Jimmer's Spring Data-style repository support. Preserve the project's established style.

Keep responsibilities clear:

- Repository/data-access layer: type-safe query and mutation construction.
- Service layer: authorization, transaction boundary, business invariants, cross-aggregate coordination, and cache refresh.
- Controller layer: transport mapping and validation; avoid embedding SQL DSL.

For simple lookups, use generated repository methods or `findById`. For complex dynamic queries, implement explicit default methods or services with the DSL rather than forcing a long derived method name.

## Implement Transient Properties Without N+1

Define a transient property with a resolver:

```java
@Transient(UserMenuResolver.class)
List<Menu> menus();
```

Implement the resolver in batches:

```java
public class UserMenuResolver
        implements TransientResolver<Long, List<Long>> {

    @Override
    public Map<Long, List<Long>> resolve(Collection<Long> ids) {
        // Execute one set-based query for all ids and return a map.
    }
}
```

Return entries in the shape expected by the resolver contract. Deduplicate values when joins can multiply rows. Do not execute one query per ID.

For entity-valued transient properties, the resolver returns target IDs (or ID lists), not full entity objects; Jimmer fetches the target shape afterward. Resolve an association on the same connection/transaction when required by the resolver's contract. Use `getDefaultValue()` where supported to define the value for missing map entries, rather than assuming all absent values become empty lists.

Use calculated or view properties when the value can be expressed from mapped properties without arbitrary service logic. Choose transient resolvers when external or query-derived data is needed.

## Use Logical Deletion Carefully

Configure `@LogicalDeleted` on the deletion marker. Confirm whether queries and mutations automatically apply the logical-delete filter in the current client configuration.

For administration and restoration queries, derive a temporary client with `filters(cfg -> cfg.setBehavior(LogicalDeletedBehavior.IGNORED))` or `REVERSED` (deleted rows only). This configuration does not mutate the original client. Keep the override scoped to the authorized operation and verify the write's deletion mode separately.

Keep unique constraints compatible with logical deletion. A business key that should be reusable after deletion may require a composite unique key or database-specific design.

## Use Global Filters and Multi-Tenancy

Use global filters for universal concerns such as tenant or visibility restrictions only when they truly apply to all relevant queries. Keep permission checks that vary by operation explicit in the service/query.

For update and delete operations, ensure the authorization scope is part of the mutation predicate where possible; a prior read alone can introduce a time-of-check/time-of-use gap.

Global query filters are not a universal write-authorization mechanism. Check Save Commands, direct updates, deletes, and raw JDBC separately, including the ownership of association IDs. Set tenant fields from trusted context; an existence check cannot establish that a target belongs to the current tenant.

Filters can make reference targets invisible. Do not mark a foreign-key reference non-null merely because the physical column is non-null if a target filter can remove it. Only use `AssociationIntegrityAssuranceFilter` when its guarantee actually holds. If a filter varies by tenant/user and caching is enabled, use the corresponding `CacheableFilter`/multi-view-cache contract rather than sharing an unqualified association cache across users.

## Mix Jimmer and JdbcTemplate

Use Jimmer DSL for ORM-aware queries and mutations. Use native expressions when only part of a query is database-specific.

Use `JdbcTemplate` for complete report-style native SQL when that is clearer than modeling the result as entities. With Spring integration, both can participate in the same transaction.

Do not invent a JPA-style `createNativeQuery` abstraction around Jimmer unless the project has a demonstrated reusable need.

Direct JDBC writes do not produce Jimmer transaction-trigger notifications. When caches or listeners depend on those notifications, feed changes through the configured CDC/binlog path or implement the project's explicit invalidation mechanism.

## Choose Trigger and Cache Consistency

| Trigger type | Notification timing | Observed writes | Operational requirement |
| --- | --- | --- | --- |
| `BINLOG_ONLY` (documented default) | After commit | Any writer represented in the database log | A working CDC/binlog pipeline must forward changes to Jimmer |
| `TRANSACTION_ONLY` | Before commit | The current application's Jimmer mutation APIs | Adds SQL to detect changes; listener failures can roll back the transaction |
| `BOTH` | Both paths | Each path's corresponding writes | Register callbacks deliberately; the same listener on both paths can run twice |

`getTriggers()`/`getTriggers(false)` selects binlog triggers when available; `getTriggers(true)` explicitly selects transaction triggers. Keep transaction callbacks short and use them for atomic in-transaction changes. External notifications and expensive work normally belong after commit. Selecting `BINLOG_ONLY` does not install a CDC consumer for the application.

Jimmer's cache invalidation is driven by `getTriggers(false)`. With binlog triggers, acknowledge/commit consumption only after successful processing so failures can be retried. With transaction-trigger cache consistency, the documented Spring mechanism records invalidations in `JIMMER_TRANS_CACHE_OPERATOR` in the business transaction, flushes after commit, and retries periodically. It requires a supported explicit database dialect, rather than `DefaultDialect`. Confirm the installed version's operator registration, scheduler, and database permissions before relying on that mechanism; it is not a reason to add caching to simple CRUD.

## Consider Optional Capabilities

Load the corresponding official documentation before implementing these version-sensitive features:

- Multi-level cache and automatic invalidation.
- Triggers or CDC integration.
- OpenAPI and TypeScript client generation.
- GraphQL integration.
- Remote associations and Spring Cloud.
- Native expressions, advanced SQL extensions, and inheritance/polymorphism as supported by the installed version.

Keep these out of a simple CRUD change unless they directly solve the requested problem.

## Audit an Existing Project

Inspect, in order:

1. Dependency and plugin versions in Maven/Gradle files.
2. APT/KSP configuration and generated-source locations.
3. `jimmer.*` application configuration and dialect.
4. Entity interfaces, owning/inverse associations, keys, logical deletion, and dissociation rules.
5. DTO source files and generated DTO packages.
6. Query style: direct client, repository abstraction, Fetcher use, Specifications, and pagination conventions.
7. Mutation style: update statements, Save Commands, root modes, association modes, and transactions.
8. Draft interceptors, transient resolvers, filters, cache configuration, and exception mapping.
9. Tests and SQL logs for representative reads and writes.

When local project conventions conflict with a documentation example, preserve the local API form if it is valid for the installed version. Jimmer's generated APIs and convenience methods evolve; compile against the installed version rather than copying a newer example blindly.

## Verify a Spring Change

Confirm:

- The SQL client is injected rather than rebuilt per request.
- The service method has the necessary transaction boundary.
- Jimmer and JdbcTemplate operations share the same data source and transaction manager.
- Exception handlers translate expected save/dissociation conflicts.
- Audit interceptors work without a web login context.
- Transient resolvers batch IDs.
- Logical-deletion and tenant filters are applied as intended.
- Multi-data-source work uses the intended transaction manager; independent local transactions are not mistaken for distributed atomicity.
- Trigger/CDC configuration covers every writer on which cache invalidation depends.
- Integration tests verify generated SQL side effects, not only returned objects.

## Official References

- [Spring transactions and JdbcTemplate](https://babyfish-ct.github.io/jimmer-doc/docs/spring/transaction)
- [Multiple data sources](https://babyfish-ct.github.io/jimmer-doc/docs/configuration/multi-datasources)
- [Transient properties](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/advanced/calculated/transient)
- [Custom global filters](https://babyfish-ct.github.io/jimmer-doc/docs/query/global-filter/user-filter)
- [Logical-delete filters](https://babyfish-ct.github.io/jimmer-doc/docs/query/global-filter/logical-deleted)
- [Triggers](https://babyfish-ct.github.io/jimmer-doc/docs/mutation/trigger)
- [Cache consistency](https://babyfish-ct.github.io/jimmer-doc/docs/cache/consistency)
- [Multi-view caches](https://babyfish-ct.github.io/jimmer-doc/docs/cache/multiview-cache/user-filter)
- [Official examples](https://github.com/babyfish-ct/jimmer-examples)
