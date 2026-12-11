# Apache Click (Modernized)

This repository is a modernized fork of the original **Apache Click** framework, transitioned from its legacy Apache Ant build system to a clean, multi-module **Apache Maven** project targeting **Java 17+** and **Jakarta EE 11**.

## ⚡ Why Apache Click Today?

Modern web development often forces a painful choice: assemble a heavy SPA toolchain (Node.js, npm, React/Vue, REST boilerplate) or wire up dozens of manual endpoints for basic server-rendered interactivity.

**Click gives you the productivity of Django + HTMX or Rails + Hotwire—in pure, type-safe Java.**

* **Zero Node.js or build steps:** Drop the JAR in, write Java `Page` and `Control` classes, and deploy.
* **Modern Java & Jakarta EE 11:** Runs on **Java 17+** and **Jakarta Servlet 6.1 (`jakarta.*`)**, with native `java.time` support and classpath resource loading ready for embedded containers (Jetty 12, Tomcat 11, Spring Boot).
* **Modern browser standards:** Legacy Prototype, Scriptaculous, and jQuery dependencies are gone—replaced with Vanilla ES6+ and semantic HTML5 controls (`Form.setNoLayout(true)`).
* **Stateful AJAX components out of the box:** Sorting, pagination, and rich column filters (`Column.setFilterField`) work seamlessly without hand-coding query-string plumbing.
* **First-class `htmx` synergy:** Optional `click-extras-htmx` module (`HtmxBehavior` + `HtmxUtils`) for declarative HTML-over-the-wire and Out-of-Band multi-region swaps.

---

### 🧩 Showcase 1: Built-in AJAX Column Filtering (`TableFilterPage`)

Get a paginated, sortable table with both free-text filters and an instant `Select` dropdown filter (`Column.setFilterField`)—with **zero custom JavaScript** and a **one-line HTML template**:

```java
@Component
public class TableFilterPage extends BorderPage {

    private final Form form = new Form("form");
    private final Table table = new Table("table");
    private final Select investmentsSelect = new Select();

    @Resource(name = "customerService")
    private CustomerService customerService;

    public TableFilterPage() {
        form.setNoLayout(true);

        table.setClass(Table.CLASS_ITS);
        table.setPageSize(10);
        table.setShowBanner(true);
        table.setSortable(true);

        table.addColumn(new Column("id"));

        // 1. Default text filter (submits via AJAX on Enter)
        Column nameCol = new Column("name");
        nameCol.setFilterBy("name");
        table.addColumn(nameCol);

        // 2. Custom Select filterField (submits via AJAX immediately on change)
        Column investmentsCol = new Column("investments");
        investmentsCol.setFilterField(investmentsSelect);
        table.addColumn(investmentsCol);

        table.setDataProvider(() -> {
            Map<String, String> filters = table.getFilters();
            String nameFilter = filters.getOrDefault("name", "").toLowerCase();
            String invFilter = filters.getOrDefault("investments", "");

            return customerService.getCustomers().stream()
                .filter(c -> nameFilter.isEmpty() || c.getName().toLowerCase().contains(nameFilter))
                .filter(c -> invFilter.isEmpty() || invFilter.equals(c.getInvestments()))
                .collect(Collectors.toList());
        });

        form.add(table);
        addControl(form);
    }

    @Override
    public void onInit() {
        super.onInit();
        investmentsSelect.add(new Option("", "All"));
        customerService.getInvestmentCategories()
            .forEach(cat -> investmentsSelect.add(new Option(cat)));
    }
}
```

**Template (`table-filter.htm`) — literally one tag:**
```html
$form
```

---

### 🔄 Showcase 2: Declarative `htmx` + Out-of-Band Multi-Swaps (`HtmxTasksPage`)

Using the optional **`click-extras-htmx`** module (`HtmxBehavior` + `HtmxUtils`), a single AJAX response updates multiple independent page regions simultaneously (`#task-list`, `#taskForm`, `#task-count`, `#flash-msg`) and triggers client-side events via `HX-Trigger`—with **zero custom JavaScript**:

```java
public class HtmxTasksPage extends BorderPage {

    private final Form taskForm = new Form("taskForm");
    private final TextField titleField = new TextField("title", "New Task", true);

    public HtmxTasksPage() {
        taskForm.setNoLayout(true); // Semantic <form> without legacy wrapper tables
        taskForm.add(titleField);
        taskForm.add(new Submit("add", "Add Task"));

        // Auto-imports htmx.min.js and wires hx-post, hx-vals, and AJAX headers
        taskForm.addBehavior(new HtmxBehavior("#task-list", "innerHTML") {
            @Override
            public ActionResult onAction(Control source) {
                taskForm.onProcess();
                List<String> tasks = getTasks();

                String oobToast = "";
                if (taskForm.isValid()) {
                    tasks.add(titleField.getValue().trim());
                    titleField.setValue("");
                    HtmxUtils.trigger(getContext(), "taskAdded");
                    oobToast = HtmxUtils.oobHtml("flash-msg", "<div class=\"infoMsg\">Task added!</div>");
                }

                // Re-renders the Form (cleared or with validation errors) + counter badge via OOB
                String oobForm = HtmxUtils.oobControl(taskForm);
                String oobBadge = HtmxUtils.oobHtml("task-count", String.valueOf(tasks.size()));

                return HtmxUtils.combine(renderTaskList(tasks), oobForm, oobBadge, oobToast);
            }
        });

        addControl(taskForm);
    }
}
```

**Template (`htmx-tasks.htm`):**
```html
<h3>Pending Tasks <span id="task-count">\$taskCount</span></h3>
<div id="flash-msg"></div>
$taskForm
<div id="task-list">$tasksHtml</div>
```

---

## 🚀 Evolution & Modernization
This fork represents a significant update to the project infrastructure and runtime:
* **Jakarta EE 11 Migration (`3.0.x`):** Migrated `javax.servlet.*` and `javax.annotation.*` to `jakarta.*` (`jakarta.servlet-api` 6.1.0), upgraded `commons-fileupload2-jakarta-servlet6`, Spring Framework 6.2, Hibernate 6.6, and Jetty 12 (`ee11`).
* **Java 17+ & `java.time` Support:** Updated source and target compatibility to JDK 17, modernized bytecode, and added native `LocalDate` / `LocalDateTime` support across `DateField` and property binding.
* **Zero Legacy JS Dependencies:** Removed Prototype, Scriptaculous, jQuery, and jQuery UI—rewriting controls in Vanilla ES6+ and HTML5.
* **Maven Migration:** Replaced the monolithic `build.xml` with a standard multi-module Maven Reactor build.
* **Unified Architecture:** Integrated the `mock` source and its corresponding tests directly into the `click` runtime module, eliminating circular dependencies.

## 📁 Project Structure
The project is organized into the following Maven modules:
* **`click`** (`click` directory): The core application framework runtime.
* **`click-extras`** (`extras` directory): The core lightweight controls extensions (free from heavy third-party dependencies).
* **`click-extras-cayenne`** (`extras-cayenne` directory): Apache Cayenne ORM integration layer.
* **`click-extras-hibernate`** (`extras-hibernate` directory): Hibernate ORM integration layer.
* **`click-extras-spring`** (`extras-spring` directory): Spring Framework integration layer.
* **`click-extras-htmx`** (`extras-htmx` directory): Optional first-class `htmx` integration (`HtmxBehavior`, `HtmxUtils`, and auto-deployed `htmx.min.js`).
* **`click-user-guide`** (`user-guide` directory): Framework documentation written in AsciiDoc.
* **`showcase/examples`** (`showcase` directory): The showcase web application demonstrating all components in action.

## 🛠️ Building the Project
Ensure you have **JDK 17** and **Maven 3.8+** installed.

```bash
# Build the entire project and install artifacts to your local .m2 repository
mvn clean install

# Run the Click Examples application
cd showcase/examples
mvn clean package jetty:run
```

## 🧪 Testing Strategy
In this modernized version, the Mock utilities and their tests are fully integrated into the `click` runtime module. You no longer need to build a separate test module.

### How to Run Tests
Maven automatically executes all unit tests (including the integrated Mock tests) during the standard build lifecycle:

```bash
# Run tests for the core module only
mvn test -pl click

# Run a specific Mock test
mvn test -Dtest=MockContainerTest -pl click
```

### Using Mock Utilities in External Projects
The Mock utilities (e.g., `MockContainer`, `MockRequest`) are packaged as a classifier. To use them in your own application's test suite:

```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click</artifactId>
    <version>${click.version}</version>
    <classifier>mock</classifier>
    <scope>test</scope>
</dependency>
```

## 📦 Adding Components to Your Project

Now that framework dependencies are decoupled (CLK-47), add only the modules you actually need to your application's `pom.xml`:

### Core Extensions
```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click-extras</artifactId>
    <version>${click.version}</version>
</dependency>
```

### Apache Cayenne Integration
```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click-extras-cayenne</artifactId>
    <version>${click.version}</version>
</dependency>
```

### Hibernate Integration
```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click-extras-hibernate</artifactId>
    <version>${click.version}</version>
</dependency>
```

### Spring Integration
```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click-extras-spring</artifactId>
    <version>${click.version}</version>
</dependency>
```

### htmx Integration
```xml
<dependency>
    <groupId>org.apache.click</groupId>
    <artifactId>click-extras-htmx</artifactId>
    <version>\${click.version}</version>
</dependency>
```

---

## 📖 Documentation

The user guide is generated automatically during the build process using Asciidoctor.
To generate the HTML and PDF documentation explicitly:

```bash
mvn generate-resources -pl user-guide
```

## 🏷️ Release Workflow (100% Local Deployment)
We use the `maven-release-plugin` configured with `<localCheckout>true</localCheckout>` to manage version transitions and tagging **locally before pushing to GitHub**.

### 1. Prepare the Release
This updates the `pom.xml` versions, runs validation checks, and creates the local Git tag:
```bash
mvn release:prepare -DallowTimestampedSnapshots=true
```
*Accept the default version suggestions (e.g., tag `click-2.9.0`, and next development `2.9.1-SNAPSHOT`).*

### 2. Perform the Release Build
This checks out the newly created tag internally and bundles all production artifacts into the central `target/checkout/` folder:
```bash
mvn release:perform -Darguments="-DskipTests=true"
```

### 3. Push to GitHub Fork
Once the local build succeeds, push the development cycle commits and the new release tag to GitHub. **The tag push will trigger the automated GitHub Actions release workflow.**
```bash
git push origin main
git push origin --tags
```

---

## 🔧 Troubleshooting & Resetting
If the release process fails halfway through or needs to be rolled back locally, run the following commands to return to a clean `SNAPSHOT` state:

```bash
# 1. Clean Maven release properties
mvn release:clean

# 2. Undo the 2 local version commits made by Maven
git reset --hard HEAD~2

# 3. Delete the local tag so it can be recreated from scratch
git tag -d click-2.7.0
```
