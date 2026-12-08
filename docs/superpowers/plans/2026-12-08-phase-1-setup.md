# Fase 1: Project Setup, Design Tokens & OOP Foundation Plan

**Goal:** Membangun fondasi proyek Maven Java 21 + JavaFX 21 (`pom.xml`, `App.java`, `theme.css`, `welcome.fxml`, aset `logo.png`, seluruh `enums` dan `model` OOP, serta unit test awal) yang dapat dikompilasi dan dijalankan.

**Tech Stack:** Java 21 LTS · JavaFX 21 (`controls`, `fxml`, `web`) · Maven 3.9.9 · Gson · JUnit 5

---

### Task 1: Project Config, `.gitignore`, `.env.example`, & `pom.xml`
- Create `.gitignore`, `.env.example`, `pom.xml` (Java 21, JavaFX 21.0.5, Gson 2.11.0, JUnit 5.10.3, `javafx-maven-plugin` 0.0.8).
- Copy `Logo.png` to `src/main/resources/images/logo.png`.

### Task 2: `AppConfig`, Enums, & OOP Domain Models
- Create `AppConfig.java` (window dimensions `1280x800`, min `1024x720`, color palette constants, default Jakarta Pusat coordinates).
- Create 6 enums: `UserRole`, `AccessibilityPreference`, `AssistanceStatus`, `PublicationStatus`, `AvailabilityStatus`, `ReportStatus`.
- Create 8 models: `User`, `FacilityCategory`, `Facility`, `AccessibilityFeature`, `FacilityAccessibility`, `PresencePoint`, `Report`, `ReportStatusHistory`.

### Task 3: `theme.css`, `welcome.fxml`, `WelcomeController.java`, & `App.java`
- Create `src/main/resources/css/theme.css` with strict 4-color palette (`#00105B`, `#6061B6`, `#C9B5E0`, `#FCF9EC`), semantic badges, button hover/pressed/focus states.
- Create `src/main/resources/fxml/welcome.fxml` & `WelcomeController.java` + `App.java`.

### Task 4: Unit Tests, Build & Launch Verification, & Code Review
- Write `src/test/java/com/aksessetara/ModelAndEnumTest.java`.
- Run `mvn clean test` and verify `App` compilation + launch.
- Execute mandatory **Alibaba Open Code Review** and **Anti-Slop** audit.
