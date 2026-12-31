# Astronity POS API

Spring Boot backend for Astronity POS, a point-of-sale system for restaurants and coffee shops. One API serves both business types; the difference comes from `stores.business_type` in the database.

## Tech stack

| | |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Web MVC, Data JPA, Security) |
| Database | MySQL, migrations with Flyway |
| API docs | springdoc-openapi (Swagger UI) |
| Build | Maven (wrapper included) |

## Prerequisitues

- JDK 21 or newer
- MySQL 8 running locally

You don't need Maven installed; use `./mvnw`.



## Getting started

> Step-by-step setup for MySQL, MinIO, sign-in and pos-web, with or without Docker: [LOCAL_SETUP.md](LOCAL_SETUP.md).

1. Create the database

   ```sql
   CREATE DATABASE pos
   CHARACTER SET utf8mb4
   COLLATE utf8mb4_unicode_ci;
   ```

2. Configure the database connection

   Set the connection in `src/main/resources/application.properties`:
   
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/pos
   spring.datasource.username=${DB_USER_NAME}
   spring.datasource.password=${DB_PASSWORD}
   spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
   
   spring.jpa.hibernate.ddl-auto=validate
   ```
   
   Using environment variables is recommended so database credentials are not committed to Git.
   
   Example:
   
   ```bash
   export DB_USER_NAME=root
   export DB_PASSWORD=your_password
   ```

3. Run Flyway migrations
   
   Migration files should be placed in:
   
   ```text
   src/main/resources/db/migration
   ```
   
   Example migration names:
   
   ```text
   V1__create_stores_table.sql
   V2__create_users_table.sql
   V3__create_products_table.sql
   ```
   
   Check migration status:
   
   ```bash
   flyway info \
     -url="jdbc:mysql://localhost:3306/pos" \
     -user="root" \
     -password="your_password" \
     -locations="filesystem:src/main/resources/db/migration"
   ```

   Validate migrations:
   
   ```bash
   flyway validate \
     -url="jdbc:mysql://localhost:3306/pos" \
     -user="root" \
     -password="your_password" \
     -locations="filesystem:src/main/resources/db/migration"
   ```
   
   Apply pending migrations:

   ```bash
   flyway migrate \
     -url="jdbc:mysql://localhost:3306/pos" \
     -user="root" \
     -password="your_password" \
     -locations="filesystem:src/main/resources/db/migration"
   ```

4. Run the application
   
   ```bash
   ./mvnw spring-boot:run
   ```
   
   The application runs at http://localhost:8080.
   
5. Open the API docs at http://localhost:8080/swagger-ui.html.

## Common commands

| Command | What it does |
|---|---|
| `./mvnw spring-boot:run` | Start the app |
| `./mvnw test` | Run the tests |
| `./mvnw clean package` | Build `target/pos-0.0.1-SNAPSHOT.jar` |
| `java -jar target/pos-0.0.1-SNAPSHOT.jar` | Run the built jar |

## Project structure

Code is grouped by feature, then by layer:

```
src/main/java/com/astronity/pos/
├── PosApplication.java
├── common/          ← config, exception handling, audit, number generators, constant
├── auth/            ← login, logout, refresh_tokens, JWT
├── user/            ← users, roles, permissions
├── store/           ← store settings, printers, payment methods
├── menu/            ← categories, products, modifiers
├── table/           ← dining tables, merge and transfer
├── order/           ← orders and order items
├── payment/         ← payments and receipts
├── kitchen/         ← stations and kitchen tickets
├── customer/        ← customers
├── inventory/       ← ingredients, recipes, stock movements
└── report/          ← dashboard and reports
```

Each feature has the same sub-packages:

```
order/
├── controller/
│   └── OrderController.java        ← REST endpoints: /api/orders
├── service/
│   ├── OrderService.java           ← interface: what orders can do
│   └── impl/
│       └── OrderServiceImpl.java   ← @Service: business rules (send to kitchen, pay, void)
├── repository/
│   └── OrderRepository.java        ← Spring Data JPA
├── entity/
│   ├── Order.java                  ← JPA entity → orders table
│   ├── OrderItem.java
│   └── OrderItemModifier.java
├── enums/
│   ├── OrderStatus.java            ← open | served | paid | completed | void
│   ├── OrderType.java              ← dine_in | takeaway | delivery
│   └── OrderItemStatus.java        ← pending | sent | void
├── dto/
│   ├── CreateOrderRequest.java
│   └── OrderResponse.java
├── exception/
│   ├── OrderNotFoundException.java ← extends NotFoundException → 404
│   └── OrderStateException.java    ← extends BusinessException → 409, e.g. voiding a paid order
└── mapper/
    └── OrderMapper.java            ← entity ↔ DTO (MapStruct)
            ← entity ↔ DTO
```

## Permissions

Every controller method has a `@PreAuthorize` rule. Roles are held per store, so check the store that owns the data:

| The request has | Rule |
|---|---|
| the store | `@PreAuthorize("@permissions.has(#storeId, 'reports')")` |
| only a record's id | `@PreAuthorize("@permissions.hasFor('order', #id, 'void')")` |
| data any staff member of the store needs | `@permissions.memberOf(#storeId)` or `@permissions.memberFor('product', #id)` |
| several conditions | `@permissions.all(rule, rule)` (not `and` / `or`) |

The rules are in `common/security/Permissions`, plus `StaffAccess` and `OrderAccess` for staff accounts and discounts.
Don't use `hasRole` or `hasAuthority`: they ignore the store. A refusal is `403 MISSING_PERMISSION`.

A new endpoint also needs a row in `EndpointPermissionTest`, which fails until it has one.

## Tests

Tests use the same feature folders as the main code, with one flat folder per feature:

```
src/test/java/com/astronity/pos/
├── ArchitectureTest.java           ← checks the package rules (ArchUnit)
├── support/                        ← test data and helpers shared by all features
├── auth/
├── order/
├── payment/
└── …                               ← one folder per feature
```

TDD: write a failing test, make it pass, then tidy up. Tests follow the main folder structure: a test sits in the same package as the class it tests. Example, order/:

```
backend/src/test/java/com/astronity/pos/
├── ArchitectureTest.java           ← ArchUnit: checks the cross-feature rule below
├── TestcontainersConfiguration.java ← starts the MySQL container for database tests
└── order/
    ├── controller/
    │   └── OrderControllerTest.java        ← @WebMvcTest, OrderService mocked
    ├── service/
    │   └── impl/
    │       ├── OrderServiceImplTest.java       ← JUnit + Mockito, no Spring
    │       ├── OrderCalculationTest.java       ← totals, tax, discounts
    │       ├── OrderValidationTest.java        ← invalid requests are rejected
    │       └── OrderStateTransitionTest.java   ← open → served → paid → completed, and void
    ├── fixture/
    │   └── OrderTestDataFactory.java       ← builds valid orders and requests for tests
    └── OrderIntegrationTest.java           ← full flow through HTTP and a real database

```
From the terminal:

| To run | Command |
|---|---|
| One fast test file | `./mvnw test -Dtest=OrderServiceImplTest` |
| One test method | `./mvnw test -Dtest=OrderServiceImplTest#voidOrder_rejectsPaidOrder` |
| One integration test file | `./mvnw verify -Dit.test=OrderIntegrationTest -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false` |
| All fast tests | `./mvnw test` |
| Everything, fast and slow | `./mvnw verify` |

`*Test` classes are fast and run on `mvn test`. `*IT` classes need the database (MySQL in Testcontainers) and run on `mvn verify`.

Write the service test first, then the code. A bug fix starts with a failing test that reproduces the bug.


## Conventions

- **Controllers never return entities**, only DTOs.
- **Business rules live in services.** Controllers and other features inject the service interface, never the `Impl`.
- **Features talk through services.** A feature never uses another feature's repository or entities directly.
- **Database changes go through Flyway**, as new files in `src/main/resources/db/migration/` (`V1__init.sql`, `V2__…`). Never edit an applied migration or change the database by hand.
- **Every migration also updates the ERD** in `pos-docs`.

## Documentation

The `pos-docs` repository has the design behind this API:

- `erd.md`: every table, column and relationship
- `flowcharts/`: business flows such as ordering, payment, split bill and stock
- `project-structure/`: how the backend and frontend are organised
