# 🍬 Sugar: String Interpolation for Java, Finally

Java is powerful, but string building has stayed awkward for too long. Between `+` chains, `StringBuilder`, and the verbosity of `String.format()`, even simple messages can turn into noise. Meanwhile, languages like Kotlin, Python, and TypeScript have made interpolation feel natural for years.

**Sugar** brings that experience to Java.

It is a **`javac` compiler plugin** that adds string interpolation syntax at compile time and rewrites it into ordinary Java string concatenation before bytecode generation. That means you get readable source code without introducing a runtime template engine, reflection, or extra parsing overhead.

## Why Sugar?

Most interpolation tools in Java live at runtime. Sugar does not.

1. **Compile-time transformation**  
   The interpolation is resolved by the compiler, not by a library running in production.

2. **Standard Java bytecode**  
   The generated output is just normal Java string concatenation.

3. **Readable expressions**  
   If Java can express it, Sugar can usually place it inside a string.

## Feature Overview

Sugar supports everything from simple variable insertion to deeper expressions, method calls, and stream pipelines.

### 1. Simple Variable Injection

The fastest way to insert a value into a string is with `$name`.

```java
String user = "Numan";
String greeting = "Hello $user!";
```

Generated result:

```java
"Hello " + user + "!"
```

### 2. Braced Expressions

For anything more complex than a single identifier, use `${...}`.

```java
int x = 10, y = 20;
String result = "Sum: ${x + y}, Product: ${x * y}";
```

Result:

```java
"Sum: 30, Product: 200"
```

### 3. Object Access and Method Calls

Sugar can follow object members and method calls directly.

```java
String name = "User: $user.userName";
String id = "ID: $user.getUserId()";
String city = "Lives in: $user.profile.address.city";
```

### 4. Chaining and Transformation

You can chain methods exactly as you would in normal Java.

```java
String text = "  sugar plugin  ";
String result = "Result: ${text.trim().toUpperCase().replace(' ', '_')}";
```

Result:

```java
"Result: SUGAR_PLUGIN"
```

### 5. Functional Code Inside Strings

Streams, lambdas, collectors, and richer expressions work inside braces too.

```java
List<String> list = List.of("sugar", "plugin");
String result = "Items: ${list.stream()
    .map(String::toUpperCase)
    .collect(java.util.stream.Collectors.joining(\"-\"))}";
```

Result:

```java
"Items: SUGAR-PLUGIN"
```

### 6. Ternaries and Logic

You can place conditional logic directly in interpolation.

```java
String status = "Access: ${user.getUserId() > 0
        ? (user.userName.length() > 2 ? "VALID" : "SHORT")
        : "INVALID"}";

String math = "Sqrt: ${Math.sqrt(25)}";
```

### 7. Arrays and Maps

Sugar also supports array access and map lookups inside expressions.

```java
int[] arr = {10, 20, 30};
String val = "Value: ${arr[1] + arr[2]}";

java.util.Map<String, String> map = java.util.Map.of("key", "value");
String mapVal = "Map: ${map.get(\"key\")}";
```

### 8. Text Blocks

Sugar works naturally with Java text blocks too.

```java
String json = """
    {
        "user": "$user.userName",
        "score": ${score + 10},
        "status": "${active ? "ONLINE" : "OFFLINE"}"
    }
    """;
```

## Literal Escapes and Safety

Sugar includes a few escape rules so normal text stays predictable.

- `$$` becomes a literal `$`
- `$&` becomes a literal `&`

Examples:

```java
"Price: $$100"   // becomes "Price: $100"
"Ref: $&ID"      // becomes "Ref: &ID"
```

Sugar follows normal Java string behavior for `null`, so interpolating a `null` value produces `"null"`.

It also avoids touching patterns that are not valid interpolation expressions, so plain text like `$100` stays plain text.

## How It Works

Sugar is not a runtime library. It is a **`javac` plugin**.

When the compiler processes source code, Sugar scans string literals, detects interpolation segments, parses the embedded expressions, and rewrites the result into a standard Java AST equivalent to concatenation with `+`.

By the time compilation finishes, the source has already been lowered into ordinary Java string operations.

## Installation with Gradle

To use Sugar, configure your build so `javac` loads the plugin and can access the compiler internals it needs on JDK 17+.

```kotlin
tasks.withType<JavaCompile> {
    options.isFork = true
    options.compilerArgs.add("-Xplugin:SugarPlugin")

    val exports = listOf(
        "jdk.compiler/com.sun.tools.javac.api",
        "jdk.compiler/com.sun.tools.javac.parser",
        "jdk.compiler/com.sun.tools.javac.tree",
        "jdk.compiler/com.sun.tools.javac.util",
        "jdk.compiler/com.sun.tools.javac.code",
        "jdk.compiler/com.sun.tools.javac.processing"
    )

    options.forkOptions.jvmArgs = exports.flatMap {
        listOf("--add-exports", "$it=ALL-UNNAMED", "--add-opens", "$it=ALL-UNNAMED")
    }
}
```

## What Sugar Is For

Sugar is useful anywhere readability matters:

- logging
- UI messages
- data formatting
- report generation
- temporary debug strings
- text blocks with embedded values

If Java can compute it, Sugar can help you write it more cleanly.
Sugar brings interpolation to Java without adding a runtime dependency or changing how your app runs. It keeps the source expressive and the output simple.

Readable input. Normal Java output. That is the whole point.

---
