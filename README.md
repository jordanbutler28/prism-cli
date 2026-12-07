# Prism CLI

A console driven design system management application. Designed for frontend engineers and UI designers to manage, audit and export design tokens and UI components.
Prism provides a centralised, relational terminal hub to maintain consistency between design primitives and code.

## Features (v3.0)

- **Design Tokens:** Add, list, update, delete, search by name or value, and filter by type (with ANSI colour previews for colour tokens).
- **UI Components:** Add, list, update, delete, search by name, and filter by category or state.
- **Token–Component Links:** Link and unlink tokens and components, list active associations, and automatically clean up links when a token or component is deleted.
- **Impact & Usage Reports:** Inspect token impact, component dependencies, token usage counts (including unused tokens), and design system overview metrics.
- **JSON Persistence & ID Recovery:** Save and load state across `tokens.json`, `components.json`, and `tokenComponents.json` (auto-loaded on startup and saved on exit), recovering `lastId` so new records continue with unique IDs.
- **Token-Only CSS Export:** Export stored design tokens into a `:root` CSS custom properties stylesheet (`.css`) with automatic name sanitisation (`--sanitised-name: value;`).

## Models

- **Token**: Represents a design token with `id`, `name`, `type` (`Type`), and `value`, overriding `toString()` to format `${type.display}` cleanly for display.
- **Component**: Represents a UI component with `id`, `name`, `category`, `state`, `minWidth`, and `minHeight`, using `.display` formatting in `toString()`.
- **TokenComponent**: Represents a link between a token ID and a component ID managed via `TokenComponentService`.

## Project Structure

```text
src/
├── main/kotlin/
│   ├── Main.kt                  # CLI menus, prompts, persistence & export orchestration
│   ├── model/                   # Token, Component, link, and enum domain models
│   ├── service/                 # TokenService, ComponentService, TokenComponentService
│   ├── persistence/             # Serializer, JSONSerializer, CSSTokenExporter
│   └── utils/                   # Input validation and formatting helpers
└── test/kotlin/                 # JUnit 5 unit tests (services, JSON persistence, CSS export)
```
## Sample Console Outputs

### Main Menu
```text
=== Prism CLI ===
1. Manage Tokens
2. Manage Components
3. Manage Token–Component Links
4. Usage & Impact Reports
5. Save Data
6. Load Data
7. Export Tokens to CSS
0. Exit
Choose an option: 1
```

### Token Menu
```text
--- Tokens ---
1. Add Token
2. List Tokens
3. Update Token
4. Delete Token
5. Search Tokens by (Name / Value)
6. Filter by Type
0. Back

Choose an option: 1

Token name: brand-primary
Token type: Colour
Token value: (ANSI colour preview) (#2563EB)
Token added with ID 1.

Choose an option: 2

#1
Name: brand-primary
Type: Colour
Value: #2563EB
```

### Component Menu
```text
 --- Components ---
            
1. Add Component
2. List Components
3. Update Component
4. Delete Component
5. Search Components (name)
6. Find Components by Category
7. Find Components by State
0. Back           
```

### Token Component Links Menu
```text
--- Token Component Links ---

1. Link Token to Component
2. Unlink Token from Component
3. List All Links
0. Back
Choose an option: 3
Component #1 (Primary Button) <-> Token #1 (Brand Primary)
Component #1 (Primary Button) <-> Token #2 (Body Font Size)
```

### Usage & Impact Reports
```text
--- Usage & Impact Reports ---

1. Token Impact Report
2. Component Dependency Report
3. Token Usage Summary & Unused Tokens
4. Design System Overview
0. Back

Choose an option: 1
Enter token ID: 1
=== Impact Report: Token #1 'Brand Primary' (Colour: #0057FF) ===
Affected components (2):
  - #1 Primary Button [Actions | Default]
  - #4 Top Nav Bar [Navigation | Default]

Choose an option: 2
Enter component ID: 1

=== Dependency Report: Component #1 'Primary Button' (Actions) ===
Linked tokens (2):
  - #1 Brand Primary [Colour] = #0057FF
  - #2 Body Font Size [Typography] = 16px

Choose an option: 3

=== Token Usage Summary ===
  - #1 Brand Primary (Colour: #0057FF): 2 component(s)
  - #2 Body Font Size (Typography: 16px): 1 component(s)
  - #3 Space Medium (Spacing: 16): 0 component(s) [UNUSED]
Choose an option: 4

=== Design System Overview ===

Total Tokens:              3
Total Components:          4
Total Active Links:        3
Unused Tokens:             1
Components Without Tokens: 2
Avg Tokens / Component:    0.75
```

## Previous Releases
### Release Overview (`v2.1`)

Improvements to Prism CLI with 24-Bit ANSI **Colour Swatches**: Renders background colour swatches with automatic terminal colour reset (`\u001B[0m`) for valid `#RGB` and `#RRGGBB` `Type.COLOUR` tokens across token listings, search results, type filters, and usage/impact reports, while falling back safely to plain text for invalid hex values or non-colour tokens.

Additionally enhanced Gradle capabilities and created GitHub Actions workflow.

### Release Overview (`v2.0`)

Expands Prism CLI with relational linking/unlinking, usage and impact analytics, search and filtering, and broader JUnit 5 test coverage:
- **Token–Component Associations:** Link and unlink tokens and components via `(componentId, tokenId)` flows, list active links, and cascade-clean associations on delete.
- **Usage & Impact Reports:** Inspect token impact across components, component token dependencies, token usage counts with `[UNUSED]` markers, and a design system overview.
- **Search & Filtering:** Case-insensitive search and attribute filtering across tokens (`searchTokens`, `getTokensByType`) and components (`searchComponentsByName`, `getComponentsByCategory`, `getComponentsByState`).
- **Expanded Test & Build Verification:** Expanded JUnit 5 test coverage for linking/unlinking edge cases, report query logic, and search/filter criteria alongside JUnit 5, JaCoCo, and Dokka tasks.

### Release Overview (`v1.0`)

This initial release delivers:
- Domain models and display-formatted enums for design tokens, UI components, and token–component associations.
- Input and enum validation utilities (`utils/`) for safe console interaction.
- In-memory CRUD and association services (`service/`) backed by JUnit 5 unit tests.
- Interactive console menus in `main.kt` for managing **Tokens** and **Components** with duplicate-name and ID existence checks.
- Gradle tasks for JUnit 5 testing, JaCoCo code coverage reporting, and Dokka API documentation.

## Author
Jordan Butler
