# grandy-mes - LLM Development Guide

Welcome to the `grandy-mes` project. This guide is designed for LLM agents to understand the project's technical architecture, coding standards, and the mandatory development workflow for new features.

## 1. Project Architecture

The project is a Spring Boot 4 multi-module application using **Jimmer ORM** (a revolutionary ORM for Java).

### Module Structure
- `grandy-mes`: Root project managing dependencies via `pom.xml`.
- `grandy-framework`: Core framework module containing shared configurations, utilities, and common dependencies (Jimmer, Sa-Token, Redis, etc.).
- `grandy-web`: Primary business module.
    - `src/main/java/com/grandy/web/domain`: Jimmer Entity interfaces (using `@Entity`).
    - `src/main/java/com/grandy/web/service`: Business logic interfaces and implementations.
    - `src/main/java/com/grandy/web/controller`: RESTful API endpoints.
    - `src/main/dto`: Jimmer DTO definition files (`.dto`).
- `grandy-generator`: A dedicated tool for generating Jimmer-based code from MySQL tables.

### Tech Stack
- **Runtime**: Java 25+, Spring Boot 4.0.0+
- **Database**: MySQL 8.0+
- **ORM**: **Jimmer** (Interface-defined entities, strongly typed SQL DSL).
- **Security**: **Sa-Token** for authentication and authorization.
- **Communication**: MQTT (v5) for IoT device interaction.
- **Utilities**: Hutool, FastJSON2, EasyExcel.

---

## 2. Standard Development Workflow (CRITICAL)

When implementing new CRUD features or entities, you **MUST** follow this three-step pipeline:

### Step 1: Database Schema Design
Design the MySQL table in the `grandy-mes` database. 
- Ensure proper use of `snake_case` for column names.
- Include comments for tables and columns.
- Standard columns like `id` (Primary Key), `sn` (for devices), etc.
- **Note**: `create_by`, `create_time`, `update_by`, `update_time`, and `remark` are "Super Columns" handled by the base entity pattern.

### Step 2: Code Generation
Use the `grandy-generator` to create the boilerplate code.

1.  Open `grandy-generator/src/main/java/com/grandy/framework/generator/Generator.java`.
2.  Modify the `tableName` variable at the beginning of the `main` method (around line 25) to your target table name.
3.  Ensure `tablePrefix` is set correctly (usually `tb_`).
4.  Run the `main` method of `Generator.java`.
5.  **Output**: The generator will create or skip (if exists):
    - `Domain` interface in `grandy-web/.../domain/`
    - `Service` class in `grandy-web/.../service/`
    - `Controller` class in `grandy-web/.../controller/`
    - `.dto` file in `grandy-web/src/main/dto/`

### Step 3: Business Implementation
Refine the generated code:
- **Jimmer Entities**: Modify the generated interface in the `domain` package if relations (`@ManyToOne`, `@OneToMany`) need manually defined complex logic.
- **DTOs**: Update the `.dto` file to include or exclude specific fields for input/output.
- **Logic**: Implement specific business rules in the `Service` layer.

---

## 3. Coding Conventions

### Jimmer Entities
Entities are **interfaces**, not classes. 
```java
@Entity
@Table(name = "tb_example")
public interface Example extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id();
    
    @Key
    String code();
}
```

### Response Format
All APIs in the controller should return a consistent result object (likely `Result` or similar, check `grandy-framework` for the specific common result wrapper).

### Naming
- **Tables**: `tb_business_name`
- **Java Classes**: `BusinessName`, `BusinessNameService`, `BusinessNameController`
- **Packages**: `com.grandy.web.[domain|service|controller]`

---

## 4. Tips for LLM Agents

1.  **Always Check `Generator.java`**: Before writing a Service from scratch, check if you should generate it first.
2.  **Jimmer DSL**: Use Jimmer's `sqlClient` for complex queries. Familiarize yourself with how Jimmer handles `Fetcher` for loading associations.
3.  **No XML**: The project avoids MyBatis XML; use Jimmer's type-safe DSL for everything.

