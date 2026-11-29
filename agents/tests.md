# Tests

`src/test` is currently empty. `common` uses one test tier: plain unit tests.

## Unit tests — suffix `Test`, package mirrors `main`

- Plain JUnit 5 + Mockito via `@ExtendWith(MockitoExtension.class)`.
- One `@Mock` field per constructor dependency. Construct the class under test with `new XServiceImpl(dep1, dep2, ...)`, arguments in the exact order of the impl's constructor fields.
- Test method name: `methodName_expectedBehavior_condition()`, e.g. `recordOutbox_setsOccurredAtToNow_whenOccurredAtIsNull`, `publishPending_skipsRelay_whenNotLeader`.
- Assert both the returned value/thrown exception and any side-effecting call via `verify(...)`.
- A static-utility call is mocked with `Mockito.mockStatic(...)`, opened in `@BeforeEach` and closed in `@AfterEach`. In this module that covers `Utils.ensureUserAccess`/`Utils.withUserIdSpecification`, which call `UserUtils.getCurrentUserId()`:
  ```java
  private MockedStatic<UserUtils> userUtils;

  @BeforeEach
  void setUp() {
      userUtils = Mockito.mockStatic(UserUtils.class);
  }

  @AfterEach
  void tearDown() {
      userUtils.close();
  }
  ```
- `UserUtils` itself is exercised through the real `SecurityContextHolder`, setting and clearing the context per test:
  ```java
  @AfterEach
  void tearDown() {
      SecurityContextHolder.clearContext();
  }

  @Test
  void getCurrentUserId_returnsName_whenAuthenticated() {
      var token = new TestingAuthenticationToken("user-1", null);
      token.setAuthenticated(true);
      SecurityContextHolder.getContext().setAuthentication(token);

      assertThat(UserUtils.getCurrentUserId()).isEqualTo("user-1");
  }
  ```
- `JacksonUtils` is tested with a real `tools.jackson.databind.ObjectMapper` (e.g. `JsonMapper.builder().build()`) for serialization round-trips, and with a `@Mock ObjectMapper` for the exception-wrapping branches (`readValue`/`writeValueAsString` throwing `JacksonException`, rethrown as `IllegalArgumentException`).
- A method with branching or logic gets its own test; a pure one-line delegation, like `PageServiceImpl.getPage(String rsql, Pageable, executor)` forwarding into the private helper, is covered through the delegate's own tests.
- A test mocking an interface Mockito's default mock maker can't instrument (e.g. `javax.sql.DataSource`) adds `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` containing `mock-maker-subclass`.

## Gradle notes

Test dependencies already in `build.gradle` cover this tier: `junit-jupiter`, `mockito-junit-jupiter`, plus Lombok's test annotation processor. `junit-platform-launcher` is declared as `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'` with no version, letting Spring's BOM pick a version that matches the `junit-jupiter` version the same BOM already bumps `common` to — the catalog's own `libs.junit.platform.launcher` alias carries a stale explicit `version.ref` (1.11.4) that predates Spring Boot 4.1.1's move to JUnit 6, and pairing it with the BOM-bumped `junit-jupiter` (6.0.3) makes `./gradlew test` fail at the "TestEngine with ID 'junit-jupiter' failed to discover tests" step. Keep the bare coordinate here rather than switching back to `libs.junit.platform.launcher` unless the catalog's pin is updated to track Spring Boot's JUnit line.
