# Vendetta

**Vendetta** is a linear algebra calculator with a graphical interface, written in Java and JavaFX. You type commands such as `D = adj(A) * (1 / det(A)) * A`, fill in matrices and vectors in editable cards, press **Compile**, and Vendetta computes the results, shows the Gauss-Jordan row operations step by step, and draws 2D vectors as arrows on a Cartesian plane.

> **⚠ Do not delete `coconut.jpg`.** `src/main/resources/linear/vendetta/vendetta/coconut.jpg` is the project's emotional support coconut. If it is missing, `App.checkCoconut()` cannot find it and the program recurses until it dies with a `StackOverflowError`. Don't delete it, rename it, move it, or add it to `.gitignore`.

---

## Table of contents

1. [What it does](#what-it-does)  
2. [How to run it](#how-to-run-it)  
3. [Quick start](#quick-start)  
4. [Language quick reference](#language-quick-reference)  
5. [Project structure](#project-structure)  
6. [Teamwork summary](#teamwork-summary)  
7. [Documentation](#documentation)  
8. [Troubleshooting](#troubleshooting)  
9. [Known limitations](#known-limitations)

---

## What it does

- **Matrices and vectors as cards.** Declare a matrix or vector, type its values in the cells, and it appears in the *Matrices* or *Vectors* column. Computed results (`D = adj(A) * A`) get their own read-only card.  
- **Cells accept expressions**, not only numbers: `3`, `-1.5`, `sqrt(2)/2`, `pi/4`.  
- **Operations:** `+ - * / ^`, matrix product, dot product, matrix times vector, matrix powers, determinant, inverse, adjugate, transpose, row echelon form.  
- **Systems of equations:** `solveSystem(A, b)` (with the inverse) and `gaussJordan(A, b)`, which also shows **every row operation** and tells you whether there is no solution or infinitely many.  
- **Vector tools:** `dot`, `cross`, `project`, `length`, `direction`, `angleInBet`, and polar form (`polarize`, `polarV`).  
- **Cartesian plane.** Select the radio button of any 2D vector to draw it as a red arrow with its name. Several vectors can be plotted at the same time. The plane zooms out automatically when a vector does not fit.  
- **Friendly errors.** A wrong line turns red and the reason is shown in the Output. An error in one command never stops the others.  
- **Menu bar** (File, New, Operations, Help) with templates, function inserters, shortcuts and built-in help.  
- **Console version** for testing the math engine without the window.

---

## How to run it

Vendetta can be installed as a normal program that carries its own Java, so you don't need Java installed to use it. You can also run it from the source code.

### Windows: download the ready-made program

Every push to `master` builds `Vendetta.exe` automatically with GitHub Actions (`.github/workflows/windows.yml`).

1. Open the repository on GitHub and go to the **Actions** tab.  
2. Choose the **Windows build** workflow on the left and open the latest run with a green check mark.  
3. At the bottom of the run, under **Artifacts**, download **Vendetta-windows**. You must be signed in to GitHub to download it.  
4. Extract the zip, open the `Vendetta` folder and double-click **`Vendetta.exe`**.

Keep the whole `Vendetta` folder together, because `Vendetta.exe` needs the `app` and `runtime` folders next to it. You can create a shortcut to it on your desktop.

The program is not digitally signed, so Windows SmartScreen may show "Windows protected your PC". Click **More info → Run anyway**.

GitHub deletes Actions artifacts after 90 days. If the list is empty, someone with write access can build it again with **Run workflow** on the same page. When a version tag such as `v0.3.0` is pushed, the workflow also attaches `Vendetta-windows.zip` to the repository's **Releases**.

### Linux: build the program

Follow [**`LINUX_BUILD.md`](http://LINUX_BUILD.md)**. In short:

1. Install Eclipse Temurin 21 with SDKMAN. It must include the `jmods` folder, which most distribution JDKs do not have.  
2. `mvn clean javafx:jlink` builds `target/vendetta/`, which contains Vendetta and its own Java.  
3. `jpackage --type app-image ...` builds the program in `dist/Vendetta/`.  
4. Copy it to `~/Applications` and add the `vendetta.desktop` entry so Vendetta appears in the applications menu.

The guide also shows how to build a `.deb` or `.rpm` installer and how to solve common errors.

### From the source code (any system)

Requirements: **JDK 21** and **Maven**. JavaFX 21.0.5 and JUnit 5 are downloaded by Maven.

```sh
git clone https://github.com/SirButter12/vendetta.git
cd vendetta
mvn clean javafx:run
```

You can also open the project in NetBeans and press **Run Project**, or run `App` from any IDE. `mvn test` runs the automated tests.

### Console version

Run `App` with the program argument `--console`, or run `ConsoleApp` directly from your IDE. On Linux, the installed program also opens it with `~/Applications/Vendetta/bin/Vendetta --console`.

```
v: help       list every command
v: memory     show every stored variable
v: clear      delete every variable (pi and e stay)
v: exit
```

Commands can also be passed as program arguments; each one is run and printed.

---

## Quick start

1. In the **Input** area (bottom right) type a command and press **Enter**.  
2. Press **Compile** (`Ctrl+Enter`) to run everything.  
3. Read the results in **Output** (bottom left). New matrices and vectors appear in their columns.  
4. Press **Clear** (`Ctrl+L`) to start over.

### Example

| \# | Input line | What happens |
| :---- | :---- | :---- |
| 1 | `A = Matrix(2, 2)` | An editable 2×2 card appears. Type `1 2 / 3 4` in its cells |
| 2 | `B = Vector(2)` | An editable vector card appears. Type `1` and `1` |
| 3 | `C = Vector(2)` | Another one. Type `2` and `-1` |
| 4 | `D = adj(A) * (1 / det(A)) * A` | After Compile, card `D` (the 2×2 identity) appears in Matrices |
| 5 | `S = gaussJordan(A, B)` | After Compile, Output shows the row operations and `[x; y] = [-1; 1]`, and card `S` appears in Vectors |

Then select the radio buttons of `C` and `S` to see their arrows on the plane.

### Using the menus

| Menu | What it does |
| :---- | :---- |
| **File** | *Compile* (`Ctrl+Enter`), *Clear all* (`Ctrl+L`), *Exit* |
| **New** | Types a template in the Input line: `Matrix(2, 2)`, `Vector(2)`, `Vector(3)`, or a matrix/vector with values. The name is the first free letter (A, B, C...) |
| **Operations** | Inserts operators and functions at the cursor: \`det( |
| **Help** | Getting started, variables, operators, functions, plotting, fixing errors |

---

## Language quick reference

Everything is **case-sensitive**.

| Syntax | Meaning |
| :---- | :---- |
| `3`, `2.5`, `1e3` | Numbers (`.5` is not valid: write `0.5`) |
| `pi`, `e` | Constants |
| `[1, 2, 3]` | Vector |
| `[[1, 2], [3, 4]]` | Matrix (each inner list is a row) |
| `A = Matrix(2, 2)` / `v = Vector(3)` | Declares a matrix / vector whose values you type by hand |
| `x = expression` | Saves the result in a variable |
| `A + B`, `A - B`, `2 * A`, `A / 2` | Arithmetic |
| `M * N`, `M * v`, `u * v` | Matrix product, matrix × vector, dot product |
| `x ^ y`, `M ^ k` | Powers (`k` whole; negative uses the inverse) |

&nbsp;

| Group | Functions |
| :---- | :---- |
| Matrix | `det`, `inv`, `adj`, `trans`, `triangulize` |
| Systems | `solveSystem(M, v)`, `gaussJordan(M, v)` |
| Vector | `dot`, `cross`, `project`, `length`, `direction`, `angleInBet` |
| Polar | `polarize(v)`, `polarV(r, angle1, ...)` |
| Numbers | `sin cos tan sec csc cot`, `arcsin arccos arctan arcsec arccsc arccot`, `sqrt`, `ln`, `log10`, `log(x, b)`, `mod(a, b)` (angles in radians) |

Function names are lowercase, except `solveSystem`, `gaussJordan`, `angleInBet`, `polarize` and `polarV`. `Matrix` and `Vector` are capitalized.

---

## Project structure

```
vendetta/
├── pom.xml
├── README.md
├── API.md                      API reference (for programmers)
├── INTERFACE.md                GUI behavior and the FXML ↔ controller contract
├── LINUX_BUILD.md              How to build Vendetta as a Linux program
├── daRules.txt                 Team rules
├── vendetta.ico, vendetta.png  Program icons (Windows, Linux)
├── .github/workflows/
│   └── windows.yml             Builds Vendetta.exe on every push to master
├── src/test/java/...           JUnit 5 tests for the model and the controllers
└── src/main/
    ├── java/linear/vendetta/vendetta/
    │   ├── App.java                    JavaFX entry point (+ the coconut check)
    │   ├── ConsoleApp.java             Text interface to test the engine
    │   ├── module-info.java
    │   ├── controllers/                Controllers of the window
    │   │   ├── PrimaryController.java      Connects the FXML; runs Compile, Clear and the menus
    │   │   ├── InputController.java        Input lines and matrix / vector cards
    │   │   ├── OutputController.java       Output blocks
    │   │   └── GraphController.java        Cartesian plane
    │   └── model/                      The "brain" (no JavaFX in here)
    │       ├── Helpers.java            Argument checks, number formatting, row-operation text
    │       ├── dsl/                    Command language
    │       │   ├── Interpreter.java        Entry point and memory
    │       │   ├── Tokenizer.java, Token.java
    │       │   ├── Parser.java, Node.java
    │       │   ├── Evaluator.java
    │       │   ├── CompiledResult.java, CommandException.java
    │       │   └── evaluators/             Arithmetic, Matrix, Vector and Math functions
    │       └── linear_algebra/         Math objects
    │           ├── Vector.java, Matrix.java
    │           ├── SystemMatrix.java       Solves Ax = b
    │           ├── SolutionVector.java     A Vector plus the steps that produced it
    │           ├── PolarForm.java, TransformableVector.java
    │           └── Operable, ElementalOperations, MultipleOrNoSolutionException
    └── resources/linear/vendetta/vendetta/
        ├── coconut.jpg                 DO NOT DELETE
        └── view/
            ├── primary.fxml            Layout of the window
            └── vendetta.css            Look of the window
```

### How the pieces talk

The project follows model-view-controller:

```
primary.fxml + vendetta.css  (view)  ──fx:id / onAction──▶  controllers  ──▶  Interpreter  (model)
        what you see                       what happens                     what is computed
```

`PrimaryController` receives the events from the FXML and hands the work to `InputController`, `OutputController` and `GraphController`.

A command goes through three stages inside the model: **Tokenizer** (text → tokens) → **Parser** (tokens → tree) → **Evaluator** (tree → `Double`, `Vector`, `Matrix`, `SolutionVector` or `PolarForm`).

- The model never imports JavaFX, so it can be tested from `ConsoleApp` alone.  
- The controller only talks to the model through `Interpreter`, `CompiledResult` and the value classes.  
- The FXML and the controller agree on a fixed list of `fx:id`s, `onAction` methods and CSS class names (see section 11 of `INTERFACE.md`).

More detail: `API.md` (the engine) and `INTERFACE.md` (the window).

---

## Teamwork summary

| Member | Role | Contribution |
| :---- | :---- | :---- |
| **Ian Obed Coranguez Esquivel** | Model (math engine and command language) | Wrote the command interpreter (`model/dsl`) and the linear algebra classes, including the Gauss-Jordan solver and the console version. Wrote `API.md` and `INTERFACE.md`, the tests, and the Windows and Linux builds. Co-authored `Matrix` |
| **Matthew Lincz** | Controller | Wrote the controller: Enter / Compile / Clear logic, the matrix and vector cards, reading and validating cell values, Output display and error handling. Split the controller into `InputController`, `OutputController` and `GraphController`, and added the zoom-out of the Cartesian plane. Co-authored `Matrix` |
| **Adrian Eduardo Guzman Loya** | View (FXML / Scene Builder) | Built `primary.fxml` and `vendetta.css` (layout, theme, card styling, error highlighting). Added the menu bar and its actions, including the Help menu. Implemented the drawing of the Cartesian plane and the display of the `gaussJordan` steps. Co-authored `Matrix` |

### How we worked together

Each member owned one layer of the model-view-controller structure, so we could work in parallel without overwriting each other's files: **Ian the model, Matthews the controllers, Adrian the view**. Decisions that affected more than one layer were discussed as a team. Two documents kept the pieces compatible:

- `API.md`: what the engine offers and which exceptions it throws.  
- `INTERFACE.md` section 11: the exact `fx:id`s, `onAction` methods and CSS classes shared by the controllers and the FXML.

Once both halves of the interface existed, finishing it (the plane, the menus and the steps) needed changes on both sides, so in December Adrian also worked in the controller code.

Team rules (`daRules.txt`), the important ones:

1. Pull before working, every time.  
2. Never work on a file you are not assigned to, unless really necessary. If you do, tell the owner.  
3. Commit small, push often. Never leave work unpushed overnight.  
4. Merge conflict? Stop and talk to the team.  
5. Never `git push --force`.  
6. Before committing, check what you are committing: no `target/` or `.idea/`.

Tasks were organized on our [Trello board](https://trello.com/b/kpe1Mblt/vendetta).

---

## Documentation

In the repository:

- `API.md`: the engine and the command language, for programmers.  
- `INTERFACE.md`: how the window behaves and the FXML ↔ controller contract.  
- `LINUX_BUILD.md`: building and installing Vendetta on Linux.

The full project documentation (PDF) is in `docs/`:

1. **User's Guide**: what the project does, how to run it, step-by-step use, troubleshooting and screenshots.  
2. **Design Overview**: class diagram and a description of every class.  
3. **Challenges, Solutions and Lessons Learned**.

---

## Troubleshooting

| Problem | Cause and fix |
| :---- | :---- |
| The program dies at startup with a `StackOverflowError` | `coconut.jpg` is missing from `src/main/resources/linear/vendetta/vendetta/`. Restore it |
| The window does not open and the log mentions an `onAction` or `fx:id` | The FXML and the controller names do not match. Compare with section 11 of `INTERFACE.md` |
| `Vector is ambiguous` when compiling | A file has `import java.util.*`. Import `List`, `Map`, `ArrayList`... one by one |
| My Input line turns red | Read the message in Output. Common causes: `matrix(2, 2)` instead of `Matrix(2, 2)`, `Det(A)` instead of `det(A)`, `.5` instead of `0.5`, `2x` instead of `2 * x`, a variable that was never created |
| A cell turns red and Compile stops | The cell is not a valid number. Use a number or an expression such as `sqrt(2)/2` |
| The arrow of a vector did not move | Arrows update when you press **Compile**, not while you type in a cell |
| A vector has no radio button | Only **2D** vectors can be plotted |
| `solveSystem` says "singular" | `A` has no inverse. Use `gaussJordan` to find out whether there is no solution or infinitely many |
| Text looks wrong or black in the Input | An old rule in `vendetta.css` is overriding the new ones. Use the current `vendetta.css` and keep `.field-error` at the end |

---

## Known limitations

- `solveSystem` shows only the result; the row operations are shown by `gaussJordan`.  
- Only 2D vectors can be plotted.  
- Memory is global: two windows (or two tests) share the same variables.  
- Matrix inversion uses the adjugate, which is fine for the small matrices of this project but slow for large ones.  
- `1e3`\-style notation is accepted, but `.5` and `5.` are not.