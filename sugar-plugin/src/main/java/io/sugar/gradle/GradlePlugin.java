package io.sugar.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.compile.JavaCompile;
import org.jetbrains.annotations.NotNull;

public class GradlePlugin implements Plugin<Project> {

    @Override
    public void apply(@NotNull Project project) {
        project.getPlugins().withId("java", p -> {
            project.getTasks().withType(JavaCompile.class).configureEach(task -> {
                // The name must match SugarPlugin.getName() exactly ("SugarPlugin")
                task.getOptions().getCompilerArgs().add("-Xplugin:SugarPlugin");

                // task.getClasspath().plus() returns a new collection, so we must set it back.
                // Using project.files(project.project(":sugar-plugin")) is lazy and handles task dependencies.
                task.setClasspath(task.getClasspath().plus(project.files(project.project(":sugar-plugin"))));
            });
        });
    }
}
