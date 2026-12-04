UI test for the Student Budget app (Flow.java)

It opens the real app, fills the Expenses form like a user would, and prints PASS/FAIL for:
insufficient funds, bad amount, add, edit, delete, undo. It also saves screenshots of each screen
into a "shots" folder inside your temp directory (the path is printed when it starts).

Setup: download the JavaFX 21 SDK (gluonhq.com/products/javafx) and unzip it.
Build the app first:  mvn clean compile

Run from the project folder (macOS/Linux; on Windows use ; instead of : and \ paths):

  javac --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls,javafx.swing -cp target/classes -d ui-test/out ui-test/Flow.java
  java  --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls,javafx.swing -cp target/classes:ui-test/out Flow

Note: it reads the demo data from Main.loadDemoData, so keep that method.


# UI Testing – Flow.java

This folder contains the JavaFX UI testing program (`Flow.java`) for the Student Budget and Expense Planner.

The test opens the actual application and simulates user actions on the Expenses screen.

## Tests performed

- Insufficient funds validation
- Invalid amount validation
- Adding an expense
- Editing an expense
- Deleting an expense
- Undoing a deletion
- Dashboard, Budget and Summary screen navigation

The test prints PASS/FAIL results in the terminal and captures screenshots of the application screens in a temporary `shots` folder.

## Requirements

- Java JDK 21
- JavaFX 21 SDK
- Maven

Build the main application first:

```bash
mvn clean compile
```

## Running the UI test

From the project root, compile and run `Flow.java` using the JavaFX SDK:

```bash
javac --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls,javafx.swing -cp target/classes -d ui-test/out ui-test/Flow.java
```

```bash
java --module-path /path/to/javafx-sdk-21/lib --add-modules javafx.controls,javafx.swing -cp target/classes:ui-test/out Flow
```

Replace `/path/to/javafx-sdk-21/lib` with the actual location of your JavaFX SDK `lib` folder.

**Note:** The test uses the demo data loader in `Main.java`. Keep the `loadDemoData()` method available.
