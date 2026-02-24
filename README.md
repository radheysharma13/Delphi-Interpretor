# Delphi Interpreter

A Delphi interpreter implementation using ANTLR4 and Java. Delphi is an object-oriented extension of Pascal that adds support for classes, inheritance, interfaces, and other OOP paradigms. This project extends a Pascal grammar to support Delphi's key features.

## Implemented Features

### Core Requirements
- ✅ **Classes and Objects** - Define and instantiate classes with fields and methods
- ✅ **Constructors** - Initialize objects with `constructor Create(...)`
- ✅ **Destructors** - Cleanup with `destructor Destroy` (automatic at program end or explicit calls)
- ✅ **Encapsulation** - Public and private visibility modifiers enforced at runtime
- ✅ **Input/Output** - `read`, `readln`, `write`, `writeln` for console I/O with integers and strings

### Bonus Features (20%)
- ✅ **Inheritance** - Classes can extend parent classes with `class(ParentClass)` and inherit fields/methods
- ✅ **Interfaces** - Interface type declarations supported (parsing only)

## Project Structure

```
delphi-interpreter/
├── pom.xml                                 # Maven configuration
├── README.md                               # This file
├── src/
│   ├── main/
│   │   ├── antlr4/
│   │   │   └── pascal.g4                   # Extended Pascal/Delphi grammar
│   │   └── java/
│   │       ├── Main.java                   # Entry point
│   │       └── DelphiInterpreter.java      # AST interpreter
│   └── test/
│       ├── test1.pas                       # Basic class and constructor
│       ├── test2.pas                       # Console I/O
│       ├── test3.pas                       # read vs readln difference
│       ├── test4.pas                       # Class methods and fields
│       ├── test5.pas                       # Composed objects
│       ├── test6.pas                       # Destructors
│       ├── test7.pas                       # Encapsulation (public/private)
│       ├── test8.pas                       # Type checking
│       ├── test9.pas                       # Inheritance
│       └── test10.pas                      # Interfaces
└── target/                                 # Generated sources and compiled classes
```

## Prerequisites

- Java 11 or higher
- Maven 3.6 or higher

## Building with Maven

### 1. Generate Parser and Compile

```bash
mvn clean compile
```

This command will:
- Generate the lexer and parser from `src/main/antlr4/pascal.g4` using ANTLR4
- Compile all Java sources including the generated parser classes
- Place compiled classes in `target/classes/`

### 2. Package as Executable JAR (optional)

```bash
mvn clean package
```

This creates an executable JAR file: `target/delphi-interpreter.jar`

## Running the Interpreter

### Option 1: Using Maven (recommended)

```bash
mvn compile exec:java -Dexec.args="src/test/test1.pas"
```

### Option 2: Using the JAR directly (after packaging)

```bash
java -jar target/delphi-interpreter.jar src/test/test1.pas
```

### Option 3: Using Java classpath directly

```bash
java -cp target/classes Main src/test/test1.pas
```

**Note:** The interpreter only accepts `.pas` files. Attempting to run a file with a different extension will result in an error:

```bash
java -jar target/delphi-interpreter.jar src/test/test1.txt
# Error: File must have .pas extension. Got: src/test/test1.txt
```

## Test Cases

Each test file demonstrates different features:

```bash
# Test 1: Basic class and constructor
mvn exec:java -Dexec.args="src/test/test1.pas"

# Test 2: Console I/O
mvn exec:java -Dexec.args="src/test/test2.pas"

# Test 3: read vs readln difference
mvn exec:java -Dexec.args="src/test/test3.pas"

# Test 4: Class methods and fields
mvn exec:java -Dexec.args="src/test/test4.pas"

# Test 5: Composed objects
mvn exec:java -Dexec.args="src/test/test5.pas"

# Test 6: Destructors
mvn exec:java -Dexec.args="src/test/test6.pas"

# Test 7: Encapsulation (public/private)
mvn exec:java -Dexec.args="src/test/test7.pas"

# Test 8: Type checking
mvn exec:java -Dexec.args="src/test/test8.pas"

# Test 9: Inheritance
mvn exec:java -Dexec.args="src/test/test9.pas"

# Test 10: Interfaces
mvn exec:java -Dexec.args="src/test/test10.pas"
```

## Example Program

```pascal
program Test;

type
  Person = class
  public
    age: integer;
    constructor Create(a: integer);
    procedure PrintAge;
  end;

constructor Person.Create(a: integer);
begin
  age := a;
end;

procedure Person.PrintAge;
begin
  writeln('Age: ', age);
end;

var p: Person;
begin
  p := Person.Create(25);
  p.PrintAge;
end.
```

## Language Features

### Class Definition
```pascal
type
  ClassName = class
  public
    publicField: integer;
  private
    privateField: string;
  end;
```

### Constructor and Destructor
```pascal
type
  MyClass = class
  public
    constructor Create(x: integer);
    destructor Destroy;
  end;

constructor MyClass.Create(x: integer);
begin
  { initialization code }
end;

destructor MyClass.Destroy;
begin
  { cleanup code - called automatically at program end }
end;
```

### Object Creation
```pascal
obj := MyClass.Create(args);
```

### Field Access and Method Calls
```pascal
obj.field := value;           { write field }
val := obj.field;             { read field }
obj.SomeMethod(args);         { call method }
result := obj.SomeFunction;   { call function }
```

### Inheritance
```pascal
type
  Parent = class
  public
    field: string;
    procedure DoSomething;
  end;

  Child = class(Parent)
  public
    anotherField: integer;
    procedure ChildMethod;
  end;
```

### Console I/O
```pascal
writeln('Hello');             { print with newline }
write('Hello');               { print without newline }
readln(variable);             { read line into variable }
read(variable);               { read value }
```

## Implementation Details

### Architecture
- **Main.java** - Entry point; reads `.pas` file and initiates parsing
- **DelphiInterpreter.java** - AST visitor that interprets the parse tree
  - Manages class definitions and inheritance hierarchy
  - Handles instance creation and method dispatch
  - Implements encapsulation with public/private visibility checks
  - Tracks allocated instances and invokes destructors automatically
- **pascal.g4** - Extended ANTLR4 grammar supporting Delphi OOP features

### Key Behaviors
- **Case-insensitive** - All identifiers and keywords are case-insensitive
- **Type Checking** - Strict type checking enforced: integer/real/string/boolean types validated on assignment and operations
- **Encapsulation** - Private fields throw runtime errors if accessed outside their declaring class
- **Inheritance** - Child classes inherit all parent fields and methods; can override methods
- **Constructors** - Always named `Create`; called during object instantiation
- **Destructors** - Always named `Destroy`; invoked automatically in reverse creation order at program end, or explicitly with `obj.Destroy()`
- **Built-in I/O** - `read` (token-based), `readln` (line-based), `write`, `writeln` handle integers and strings

## What Works

- ✅ Class definitions with public and private fields
- ✅ Constructors with parameter passing
- ✅ Destructors with automatic cleanup at program end
- ✅ Method definitions and calls
- ✅ Field access and assignment
- ✅ Encapsulation (visibility enforcement)
- ✅ Type checking (strict type validation on assignments and operations)
- ✅ Single inheritance with method/field resolution
- ✅ Interface type declarations
- ✅ Console input/output (integers and strings)
- ✅ Arithmetic and boolean operators
- ✅ Control flow (if/else, while, repeat, for)
- ✅ Nested object composition

## Limitations and Known Issues

- Arrays and records are parsed but not executed
- Pointers are parsed but not executed
- Interface implementation is not enforced
- No garbage collection beyond automatic destructor calls
- Limited type checking at runtime
- Multiple inheritance not supported

## Troubleshooting

### Compilation Issues
```bash
# Clean and rebuild
mvn clean compile
```

### Java Version
```bash
# Check Java version
java -version

# Should be Java 11 or higher
```

### Running Tests
```bash
# If build succeeds but execution fails, ensure the test file exists
ls -l src/test/test1.pas

# Try running with verbose Maven output
mvn -X exec:java -Dexec.args="src/test/test1.pas"
```
