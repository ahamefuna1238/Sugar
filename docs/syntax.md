## Single-Quote String Literals

Sugar introduces a convenient quoting mechanism inside interpolation expressions: **single-quoted strings**.

Java normally requires double quotes for string literals. However, because Sugar expressions are embedded inside Java string literals, using double quotes can become cumbersome due to escaping.

Sugar solves this by allowing single quotes (`'...'`) inside interpolation expressions. During compile-time transformation, Sugar converts these literals into standard Java double-quoted string literals before the compiler processes the generated expression.

### Basic Usage

Instead of escaping double quotes inside an interpolation expression:

```java
String role = "Role: ${user.profile.get(\"role\")}";
```

You can write:

```java
String role = "Role: ${user.profile.get('role')}";
```

Sugar transforms the expression into its Java equivalent:

```java
String role = "Role: " + user.profile.get("role");
```

### String Concatenation

Single-quoted strings can participate in ordinary Java expressions, including concatenation and arithmetic.

```java
String result = "${ 'Value: ' + (1 + 1) + ' completed' }";
```

Conceptually, the generated Java expression is:

```java
String result = "" + ("Value: " + (1 + 1) + " completed");
```

### Escaping Single Quotes

Single quotes inside a Sugar string literal can be escaped using a backslash.

```java
String message = "${ 'It\\'s cool' }";
```

Result:

```text
It's cool
```

### Mixing Quotes

Single-quoted strings can also contain double-quoted text.

```java
String result = "${ 'She said \"Hello\"' }";
```

Result:

```text
She said "Hello"
```

### Important: This Is Not Java Character Syntax

Within Sugar interpolation expressions, single quotes are reserved for Sugar string literals.

For example:

```java
${ 'a' }
```

represents a string, not a Java `char`.

When a character value is needed, declare it separately and interpolate the variable:

```java
char separator = '-';
String result = "Separator: $separator";
```

### Compile-Time Transformation

This feature is implemented as part of Sugar's compile-time expression processing.

Single-quoted string literals are normalized into Java-compatible double-quoted string literals before the generated expression proceeds through the remaining compiler phases.

There is no runtime quote conversion, reflection, or string-template processing.

**The goal:** Keep embedded Java expressions readable without forcing developers to escape double quotes everywhere.