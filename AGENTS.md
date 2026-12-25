# Buildose Android - Agent Instructions

## Project Overview
Android app (Kotlin, Jetpack Compose) for a construction materials marketplace. Features GraphQL (Apollo Kotlin), Navigation 3, DataStore, Coil, OkHttp, and security (EncryptedSharedPreferences, Biometric, Credential Manager).

Backend is a Rails 8.1 API (`~/code/buildose`) — GraphQL endpoint at `/graphql`, OAuth 2.1/OIDC provider at `/oauth`, MCP server at `/mcp`.

## Key Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest

# Run lint
./gradlew lint

# Clean build
./gradlew clean
```

## Architecture
- **Single module**: `:app` only
- **Package**: `com.buildose.android`
- **Min SDK**: 24, **Target/Compile SDK**: 37 (Android 15)
- **Language**: Kotlin 2.0.21, Java 17
- **AGP**: 9.1.0, **Compose Compiler**: 2.0.21
- **Dependencies**: Version catalog at `gradle/libs.versions.toml`

## Navigation
- **Navigation 3** (`androidx.navigation3`) with type-safe `NavKey` serialization
- Entry point: `MainNavigation()` → `MainScreen`
- Keys defined in `NavigationKeys.kt` (`@Serializable data object Main : NavKey`)

## GraphQL / Apollo
- Schema: `app/src/main/graphql/schema/buildose.graphqls` (comprehensive: Projects, RFQs, Quotes, Orders, Products, Brands, Dealers, etc.)
- Apollo Kotlin 4.x with runtime, adapters, HTTP cache
- Run `./gradlew generateApolloSources` after schema changes
- **Backend schema source of truth**: Rails `app/graphql/types/*.rb` + `buildose_schema.rb`. Keep Android schema in sync manually.

## Backend API (Rails 8.1 at `~/code/buildose`)

### Domain Model
| Entity | Role | Key Relations |
|--------|------|---------------|
| **User** | Central account; roles derived from profiles (builder/client/dealer/brand) | `builder_profile`, `client_profile`, `dealer_members`, `brand_members` |
| **Project** | Core container — specification + RFQs + orders + fulfillment | `organization`, `project_members` (admin/client/consultant), `project_skus`, `rfqs`, `orders`, `project_spaces` |
| **Brand** | Manufacturer; catalog only, sells via dealers | `products`, `collections`, `dealer_brands` (→ dealers), `featured_brand_subscription` |
| **Dealer** | Retailer; quotes on RFQs, fulfills orders | `dealer_brands` (→ brands), `service_areas` (pincode coverage), `order_fulfillments`, `quote_requests` |
| **Product / ProductSku** | Catalog items with variants, specs, pricing | `brand`, `categories`, `product_skus` (price, unit, swatch), `variants`, `specs` |
| **RFQ / QuoteRequest / QuoteResponse** | Quotation workflow per project | `project` → `rfq_lines` → `quote_requests` (per dealer) → `quote_response` (line items) |
| **Award** | Winning quote per RFQ | `rfq`, `awarded_to` (dealer), `award_lines` |
| **Order / OrderItem / OrderFulfillment** | Purchase + delivery tracking | `project`, `rfq`/`award` (optional), `order_items`, `order_fulfillments` (per dealer) |
| **Category** | Hierarchical product taxonomy | `parent`, `child_categories`, `products` |

### Domain Constraints
- **No MOQ or Inventory Management**: Buildose does **not** manage inventory, track SKU stock quantities, or enforce Minimum Order Quantities (MOQ). Inventory, stock availability, and order minimums are **delegated entirely to dealers** and handled through the RFQ / dealer quotation workflow. Do not add MOQ fields, stock counts, or warehouse inventory UI to models, GraphQL queries, or product/BOQ screens.

### GraphQL API (mounted at `/graphql`)
**Queries**: `me`, `projects`, `project`, `project_skus`, `rfqs`, `rfq`, `quote_requests`, `quote_responses`, `award`, `orders`, `order`, `products`, `product`, `categories`, `category`, `brands`, `brand`, `dealers`, `dealer`

**Mutations**: `add_project_sku`, `update_project_sku`, `remove_project_sku`, `create_rfq`, `create_order`, `approve_order`, `reject_order`, `cancel_order`

**Auth**: Bearer token via Doorkeeper OAuth 2.1 (Authorization Code + PKCE). Scopes: `catalog:read` (default), `projects:read/write`, `rfqs:read/write`, `products:read/write`, `orders:read`, `dealers:read/write`, `wishlists:read/write`, `openid`, `profile`.

### OAuth 2.1 / OIDC
- Provider: Doorkeeper (`config/initializers/doorkeeper.rb`)
- Grants: `authorization_code` only, mandatory PKCE, rotating refresh tokens
- Token TTL: access 2h, auth code 10min
- Endpoints: `/oauth/authorize`, `/oauth/token`, `/oauth/revoke`, `/oauth/introspect`, `/.well-known/openid-configuration`

### MCP Server
- Public readonly catalog at `/mcp` (Streamable HTTP, stateless)
- Tools expose product/brand/dealer search via GraphQL

### Key Integrations
- **Payments**: Razorpay (simulated; no keys in dev)
- **Email**: AWS SES v2 (`aws-actionmailer-ses`)
- **Storage**: AWS S3 (`aws-sdk-s3`) + Active Storage
- **Background jobs**: Sidekiq 8 + Redis
- **Search**: `pg_textsearch` (BM25) on brands, dealers, products
- **Admin**: Avo 4.2
- **Observability**: OpenTelemetry (OTLP) + Sentry

## Testing
- **Unit**: `app/src/test/` — JUnit 4 + kotlinx-coroutines-test + `runTest`
- **Instrumented**: `app/src/androidTest/` — Compose UI test rules (`createAndroidComposeRule`)
- Fake repositories in tests implement `DataRepository` interface

## Security & Storage
- **DataStore Preferences** for tokens (encrypted via `androidx.security:security-crypto`)
- **Biometric** auth (`androidx.biometric:biometric`)
- **Credential Manager** (`androidx.credentials:credentials`) for passkeys/credentials

## UI / Compose
- Material 3 (`androidx.compose.material3`) + Material 3 Expressive
- Edge-to-edge enabled in `MainActivity` (`enableEdgeToEdge()`)
- Theme: `BuildoseTheme` in `ui/theme/`
- Icons: Material Icons Extended + Core

## Common Tasks
| Task | Action |
|------|--------|
| Add dependency | Edit `gradle/libs.versions.toml`, use `alias(libs.…)` in `app/build.gradle.kts` |
| Add GraphQL type | Edit `buildose.graphqls`, run `./gradlew generateApolloSources` |
| Add nav destination | Add `@Serializable data object NewKey : NavKey` in `NavigationKeys.kt`, add `entry<NewKey> { … }` in `Navigation.kt` |
| Run single test | `./gradlew testDebugUnitTest --tests "com.buildose.android.ui.main.MainScreenViewModelTest.uiState_initiallyLoading"` |

## Gotchas
- **Configuration cache enabled** (`org.gradle.configuration-cache=true` in `gradle.properties`) — avoid `project.afterEvaluate` or mutating config at execution time
- **Non-transitive R classes** (`android.nonTransitiveRClass=true`) — reference resources via `com.buildose.android.R`
- **Kotlin serialization** plugin required for Navigation 3 keys
- Apollo generated code goes to `build/generated/apollo/` — don't commit
- **Schema sync**: Android `buildose.graphqls` must match Rails `app/graphql/types/*.rb`. Check both when adding types.