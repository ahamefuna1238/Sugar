plugins {
    id("java-gradle-plugin")
    id("com.gradle.plugin-publish") version "2.2.1"
}

group = "io.sugar"
version = "0.1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
    withSourcesJar()
    withJavadocJar()
}

// Internal javac APIs required by the plugin
val javacExports = listOf(
    "jdk.compiler/com.sun.tools.javac.api",
    "jdk.compiler/com.sun.tools.javac.parser",
    "jdk.compiler/com.sun.tools.javac.tree",
    "jdk.compiler/com.sun.tools.javac.util",
    "jdk.compiler/com.sun.tools.javac.code",
    "jdk.compiler/com.sun.tools.javac.processing"
)

tasks.withType<JavaCompile>().configureEach {
    options.isFork = true
    options.compilerArgs.addAll(javacExports.flatMap { listOf("--add-exports", "$it=ALL-UNNAMED") })
    options.forkOptions.jvmArgs = javacExports.flatMap { 
        listOf("--add-exports", "$it=ALL-UNNAMED", "--add-opens", "$it=ALL-UNNAMED") 
    }
}

tasks.withType<Javadoc>().configureEach {
    val javadocOptions = options as StandardJavadocDocletOptions
    javacExports.forEach {
        javadocOptions.addStringOption("-add-exports", "$it=ALL-UNNAMED")
    }
}

dependencies {
    compileOnly("org.jetbrains:annotations:24.1.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
}

gradlePlugin {
    website.set("https://github.com/ahamefuna1238/Sugar")
    vcsUrl.set("https://github.com/ahamefuna1238/Sugar.git")
    plugins {
        create("sugarPlugin") {
            id = "io.sugar.gradle"
            displayName = "Sugar: Compile-time String Interpolation"
            description = "A javac plugin that brings Kotlin-style string interpolation to Java (\$variable and \${expression})."
            tags.set(listOf("java", "javac", "compiler", "string-interpolation", "sugar", "productivity"))
            implementationClass = "io.sugar.gradle.GradlePlugin"
        }
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            pom {
                name.set("Sugar Javac Plugin")
                description.set("Brings modern string interpolation to Java at compile-time.")
                url.set("https://github.com/ahamefuna1238/Sugar")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                developers {
                    developer {
                        email.set("ahamefuna123@gmail.com")
                        name.set("Onyia David")
                    }
                }
            }
        }
    }
}
