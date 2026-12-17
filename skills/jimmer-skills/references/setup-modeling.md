# Setup and Modeling

## Contents

- Select Java or Kotlin
- Configure dependencies and code generation
- Configure Spring Boot
- Define entities and associations
- Model nullability, keys, and ID views
- Create and copy immutable objects
- Understand generated types
- Diagnose generation failures

## Select the Language and Build

Use Java with APT or Kotlin with KSP. Jimmer exposes different Java and Kotlin APIs, so preserve the project's language-specific style.

For new Kotlin projects, use Gradle. Do not choose Maven KSP unless the project already owns and validates that setup.

Select the runtime artifact deliberately; all have group `org.babyfish.jimmer`:

| Usage | Runtime artifact | Generator |
| --- | --- | --- |
| Spring Boot, Java or Kotlin | `jimmer-spring-boot-starter` | `jimmer-apt` or `jimmer-ksp` |
| Standalone Java ORM | `jimmer-sql` | `jimmer-apt` |
| Standalone Kotlin ORM | `jimmer-sql-kotlin` | `jimmer-ksp` |
| Immutable objects without ORM | `jimmer-core` | Language-appropriate generator |

Keep runtime and generator versions aligned. A separate model module can use `jimmer-core` plus `jimmer-sql` as Maven `provided`/Gradle `compileOnly` (Kotlin: `jimmer-sql-kotlin`), with the application supplying the runtime. Generated ORM types need the SQL dependency even though handwritten entity annotations are in core.

Configure generators in modules defining entities, `.dto` files, or client-generation endpoints. For a Java DTO-only module without local entity declarations, annotate a class with `@EnableDtoGeneration`; depending on an entity module alone does not trigger DTO generation.

## Configure Java and Maven

Add the Spring Boot starter when Spring is used:

```xml
<dependency>
    <groupId>org.babyfish.jimmer</groupId>
    <artifactId>jimmer-spring-boot-starter</artifactId>
    <version>${jimmer.version}</version>
</dependency>
```

Configure APT in the entity module:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>org.babyfish.jimmer</groupId>
                <artifactId>jimmer-apt</artifactId>
                <version>${jimmer.version}</version>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

If Lombok or another annotation processor is present, keep every required processor in `annotationProcessorPaths`; Maven does not merge omitted processors automatically.

## Configure Java and Gradle

```groovy
dependencies {
    implementation "org.babyfish.jimmer:jimmer-spring-boot-starter:$jimmerVersion"
    annotationProcessor "org.babyfish.jimmer:jimmer-apt:$jimmerVersion"
}
```

## Configure Kotlin and KSP

```kotlin
plugins {
    id("com.google.devtools.ksp")
}

dependencies {
    implementation("org.babyfish.jimmer:jimmer-spring-boot-starter:$jimmerVersion")
    ksp("org.babyfish.jimmer:jimmer-ksp:$jimmerVersion")
}
```

Configure Kotlin mode:

```yaml
jimmer:
  language: kotlin
```

Ensure the IDE recognizes the KSP-generated source directory if the project setup does not add it automatically.

For Kotlin/JVM with KSP2, make `.dto` files task inputs so DTO-only edits, additions, and deletions regenerate code:

```kotlin
import com.google.devtools.ksp.gradle.KspAATask
import org.gradle.api.tasks.PathSensitivity

tasks.withType<KspAATask>().configureEach {
    val dtoDirectory = if (name == "kspKotlin") "src/main/dto" else "src/test/dto"
    inputs.files(fileTree(dtoDirectory) { include("**/*.dto") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
```

Use a KSP version compatible with the project's Kotlin version. For custom `jimmer.dto.dirs`/`jimmer.dto.testDirs`, register those actual directories. This example targets the documented Kotlin/JVM KSP2 tasks; adapt other task layouts rather than assuming their names. Run the Gradle build after DTO changes; these inputs do not affect a separate IDE compiler. Older build setups may need their existing DTO plugin or a clean rebuild.

## Configure Spring Boot

Use the appropriate dialect:

```yaml
jimmer:
  dialect: org.babyfish.jimmer.sql.dialect.MySqlDialect
  show-sql: true
  pretty-sql: true
  database-validation-mode: ERROR
```

Adjust the dialect for PostgreSQL, H2, Oracle, SQL Server, or another supported database. Prefer strict database validation in development and CI; adjust production SQL logging according to operational requirements.

The starter creates `JSqlClient` for Java or `KSqlClient` for Kotlin and integrates it with Spring connection and transaction management.

## Define Immutable Entities

Use an interface rather than a mutable class:

```java
@Entity
@Table(name = "book")
public interface Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String name();

    @Key
    int edition();

    BigDecimal price();

    @Nullable
    @ManyToOne
    BookStore store();
}
```

Apply these annotations deliberately:

- `@Entity`: persistent entity.
- `@MappedSuperclass`: inherited persistent properties.
- `@Table` and `@Column`: override naming conventions.
- `@Id` and `@GeneratedValue`: primary key mapping.
- `@Key`: business identity for saves when ID is absent.
- `@Nullable`: database and model nullability.
- `@Default`: default value for an unloaded scalar on insert; it does not overwrite loaded values or apply to updates.
- `@LogicalDeleted`: logical deletion marker.
- `@EnumItem`: map enum constants to database values.

Do not change a generated numeric ID from `long` to `Long` merely to represent a new object. Jimmer's unloaded state already represents an unspecified ID.

Use `@MappedSuperclass` for shared mapped properties, and `@Embeddable` for value objects or composite IDs. These are distinct from polymorphic entity inheritance; check the installed version and dedicated documentation before using that feature. For a custom scalar conversion, use the project's `ScalarProvider`; do not replace a real entity association with an arbitrary scalar object.

## Declare Nullability Explicitly

- Kotlin uses `T`/`T?`.
- In Java, primitives are non-null; numeric/boolean/character wrapper types are nullable. Other reference types default to non-null unless marked `@Nullable`/`@Null`; prefer a processor-supported annotation such as `org.jetbrains.annotations.Nullable`.
- `@Id` must be non-null. To-many collections must be non-null and represent no results with an empty list.
- Reference associations must be nullable for fake foreign keys, join-table mappings, inverse one-to-one mappings, and remote associations. A target hidden by a global filter can also disappear; read the nullability documentation before assuming referential integrity still guarantees a result.
- Where query semantics require a nullable reference but writes must prohibit a null foreign key, use `@ManyToOne(inputNotNull = true)`/`@OneToOne(inputNotNull = true)` and match the database constraint.

An association's read nullability and whether the database column accepts null are therefore not always the same question.

## Model Business Keys and Constraints

Multiple `@Key` properties form a composite business identity; column-based to-one associations can participate. For the example above, enforce `UNIQUE(name, edition)` in the database. In versions supporting key groups, `@Key(group = "...")` represents separate natural-key constraints; do not merge unrelated unique keys into one identity.

`@Key` does not create database constraints. When using `@KeyUniqueConstraint`, verify the claimed constraint and its options against actual DDL; the annotation informs save optimization and does not make an absent constraint exist. Nullable keys require special care: ordinary unique indexes often allow multiple nulls. Confirm the database's null equality and logical-delete behavior before claiming concurrency-safe key upserts; options such as `isNullNotDistinct` are promises about database schema, not ORM-only fixes.

## Model Associations

```java
@ManyToOne
@JoinColumn(name = "store_id")
BookStore store();

@OneToMany(mappedBy = "store")
List<Book> books();

@ManyToMany
@JoinTable(
    name = "book_author_mapping",
    joinColumnName = "book_id",
    inverseJoinColumnName = "author_id"
)
List<Author> authors();

@ManyToMany(mappedBy = "authors")
List<Book> books();
```

Determine the owning side from the foreign key or join table. Use `mappedBy` on the inverse side.

`@OneToMany` must mirror a `@ManyToOne` using `mappedBy`; unidirectional one-to-many is unsupported. Do not combine `mappedBy` with `@JoinColumn`/`@JoinTable`. Owning and inverse describe database mapping; Jimmer can persist association changes from either side, unlike the usual JPA owning-side restriction.

Use a join entity with two to-one associations when a many-to-many mapping has business columns such as quantity or assigned time; a plain `@ManyToMany` join table represents links only. Self-reference trees use a nullable parent and inverse non-null children; request a finite traversal shape rather than constructing a circular object graph.

`ForeignKeyType.AUTO` follows the configured default and dialect, not a discovery of every physical constraint. Match `REAL`/`FAKE` and `jimmer.is-foreign-key-enabled-by-default` to actual DDL. Fake foreign keys require nullable reference results and deliberate target validation during saves.

Configure dissociation behavior explicitly when needed:

```java
@OnDissociate(DissociateAction.SET_NULL)
```

Review database foreign keys together with Jimmer's dissociation rules. Do not assume deletion or graph replacement can safely detach every target.

Place `@OnDissociate` on the child foreign-key to-one property (for example `Book.store`), not the parent's inverse `BookStore.books`. `SET_NULL` requires a nullable foreign key; `DELETE` removes child rows. See [mutations.md](mutations.md) for command overrides and association replacement behavior.

## Use ID Views Only When the Entity Needs Them

```java
@Nullable
@ManyToOne
BookStore store();

@IdView
Long storeId();

@ManyToMany
List<Author> authors();

@IdView("authors")
List<Long> authorIds();
```

ID-view nullability must match the association; collection views need the association name explicitly. ID views hold no independent column or state: setting `storeId` sets an ID-only `store`, and setting `authorIds` sets ID-only `authors`.

Do not add `@IdView` merely to filter by a foreign key: the generated table DSL already supports associated IDs. DTOs should use `id(store)`/`id(authors) as authorIds` directly, independent of an entity ID view. An ID view exposes association IDs; it does not authorize linking those targets.

## Understand Unloaded Versus Null

Jimmer entities are dynamic immutable objects:

- Unloaded property: the caller did not provide or request it.
- Loaded non-null property: read or write that value.
- Loaded null property: explicitly represent or write SQL `NULL`.

This distinction drives partial querying and partial saving. Preserve it when mapping request objects, copying entities, or writing interceptors.

Reading an unloaded getter throws `UnloadedException`; it does not trigger a query. Check `ImmutableObjects.isLoaded(entity, BookProps.STORE)` when the shape is variable. Jackson omits unloaded properties when `ImmutableModule` is registered: the Spring Boot starter registers it for the default mapper; standalone or separately constructed mappers need registration.

## Create and Copy Immutable Objects

```java
Book changed = BookDraft.$.produce(original, draft -> {
    draft.setPrice(newPrice);
});
Book reference = ImmutableObjects.makeIdOnly(Book.class, bookId);
```

Kotlin uses generated functions such as `Book(original) { price = newPrice }`. Omit the base argument to create a new object. Drafts are mutable only inside their production scope; keep the resulting immutable object, and do not retain a draft as application state. Copying preserves loaded properties, so a query result copied for a save can include more editable fields and associations than intended. Build a focused input or unload intentionally excluded properties with `DraftObjects.unload` when necessary.

## Understand Generated Types

Compilation commonly generates:

- `BookTable`: type-safe SQL table DSL.
- `BookTableEx`: extended table DSL where explicit collection joins are needed.
- `BookFetcher`: entity result-shape DSL.
- `BookDraft`: mutable draft used to create immutable values.
- `BookProps`: property constants used by commands and configuration.
- `Immutables`: Java factory helpers.
- DTO classes from files under `src/main/dto`.

Use the generated names present in the project. Do not guess aliases such as `Tables.BOOK_TABLE` when the project uses `BookTable.$`, or vice versa.

## Diagnose Missing Generated Code

When generated symbols are missing:

1. Compile or rebuild the entity module.
2. Verify `jimmer-apt` or `jimmer-ksp` uses the same Jimmer version as runtime dependencies.
3. Verify the processor is configured in the module containing the entity interfaces.
4. Check that the IDE marks generated directories as generated source roots.
5. Rebuild after DTO-only changes that incremental compilation did not detect.
6. Inspect the first annotation-processor error; later missing-symbol errors are often secondary.
7. Never create substitute `Table`, `Fetcher`, `Draft`, or DTO classes manually.

## Official Sources

Consult the source appropriate to the installed version; documentation examples occasionally contain typographical mistakes, so compile important API choices locally.

- [Overview](https://babyfish-ct.github.io/jimmer-doc/docs/overview/introduction), [APT/KSP](https://babyfish-ct.github.io/jimmer-doc/docs/overview/apt-ksp), and [project dependencies](https://babyfish-ct.github.io/jimmer-doc/docs/quick-view/get-started/create-project).
- [Generated modules](https://babyfish-ct.github.io/jimmer-doc/docs/quick-view/get-started/generate-code), [basic mapping](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/base/basic), and [nullability](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/base/nullity).
- [Business keys](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/advanced/key), [real/fake foreign keys](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/base/foreignkey), and [one-to-many](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/base/association/one-to-many).
- [ID views](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/advanced/view/id-view), [dissociation](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/advanced/on-dissociate), and [embedded values](https://babyfish-ct.github.io/jimmer-doc/docs/mapping/advanced/embedded).
- [Drafts](https://babyfish-ct.github.io/jimmer-doc/docs/object/draft), [object utilities](https://babyfish-ct.github.io/jimmer-doc/docs/object/tool), and [Jackson integration](https://babyfish-ct.github.io/jimmer-doc/docs/object/jackson).
