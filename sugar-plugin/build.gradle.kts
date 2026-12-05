
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.external.javadoc.StandardJavadocDocletOptions

plugins {
    id("java-gradle-plugin")
    id("com.gradle.plugin-publish") version "2.2.1"
}

group = "io.github.ahamefuna1238"
version = "0.1.0"


java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }

    withSourcesJar()
    withJavadocJar()
}

// Internal javac APIs required by Sugar.
val javacExports = listOf(
    "jdk.compiler/com.sun.tools.javac.api",
    "jdk.compiler/com.sun.tools.javac.parser",
    "jdk.compiler/com.sun.tools.javac.tree",
    "jdk.compiler/com.sun.tools.javac.util",
    "jdk.compiler/com.sun.tools.javac.code",
    "jdk.compiler/com.sun.tools.javac.processing"
)

// Configure Java compilation.
tasks.withType<JavaCompile>().configureEach {
    options.isFork = true


    options.compilerArgs.addAll(
        javacExports.flatMap {
            listOf(
                "--add-exports",
                "$it=ALL-UNNAMED"
            )
        }
    )

    options.forkOptions.jvmArgs = (
            options.forkOptions.jvmArgs.orEmpty() +
                    javacExports.flatMap {
                        listOf(
                            "--add-exports=$it=ALL-UNNAMED",
                            "--add-opens=$it=ALL-UNNAMED"
                        )
                    }
            )
}

// Configure Javadoc JVM exports.
// jFlags passes options directly to the JVM running Javadoc.
tasks.withType<Javadoc>().configureEach {
    val javadocOptions = options as StandardJavadocDocletOptions

    javadocOptions.addMultilineStringsOption("-add-exports").value =
        javacExports.map {
            "$it=ALL-UNNAMED"
        }
}


// Dependencies.
dependencies {
    compileOnly("org.jetbrains:annotations:24.1.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
}

// JUnit 5.
tasks.test {
    useJUnitPlatform()
}

// Gradle Plugin Portal configuration.
gradlePlugin {
    website.set("https://github.com/ahamefuna1238/Sugar")
    vcsUrl.set("https://github.com/ahamefuna1238/Sugar.git")

    plugins {
        create("sugarPlugin") {
            id = "io.github.ahamefuna1238.gradle"
            displayName = "Sugar: Compile-time String Interpolation"
            description = "A Gradle plugin that integrates Sugar's javac plugin " +
                    "and brings compile-time string interpolation to Java using " +
                    "\$variable and \${expression} syntax."

            tags.set(
                listOf(
                    "java",
                    "javac",
                    "compiler",
                    "string-interpolation",
                    "sugar",
                    "productivity"
                )
            )

            implementationClass = "io.sugar.gradle.GradlePlugin"
        }
    }
}

// Maven publication metadata.
// Plugin Publish and Java Gradle Plugin Development
// automatically configure the plugin and marker publications.
publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("Sugar Javac Plugin")
            description.set("Compile-time string interpolation for Java, implemented as a javac compiler plugin.")
            url.set("https://github.com/ahamefuna1238/Sugar")

            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    distribution.set("repo")
                }
            }

            developers {
                developer {
                    id.set("ahamefuna1238")
                    name.set("Onyia David")
                    email.set("ahamefuna123@gmail.com")
                }
            }

            scm {
                connection.set("scm:git:https://github.com/ahamefuna1238/Sugar.git")
                developerConnection.set("scm:git:https://github.com/ahamefuna1238/Sugar.git")
                url.set("https://github.com/ahamefuna1238/Sugar")
            }
        }
    }
}
