package io.sugar.compiler;

import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.Plugin;
import com.sun.source.util.TaskEvent;
import com.sun.source.util.TaskListener;
import com.sun.tools.javac.api.BasicJavacTask;
import com.sun.tools.javac.parser.Parser;
import com.sun.tools.javac.parser.ParserFactory;
import com.sun.tools.javac.tree.JCTree;
import com.sun.tools.javac.tree.JCTree.JCCompilationUnit;
import com.sun.tools.javac.tree.TreeMaker;
import com.sun.tools.javac.tree.TreeTranslator;
import com.sun.tools.javac.util.Context;
import com.sun.tools.javac.util.Log;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.tools.JavaFileObject;

/** Javac plugin for compile-time string interpolation. */
public class SugarPlugin implements Plugin {
    @Override
    public String getName() {
        return "SugarPlugin";
    }

    @Override
    public void init(JavacTask task, String... args) {
        BasicJavacTask basicTask = (BasicJavacTask) task;
        Context context = basicTask.getContext();
        TreeMaker maker = TreeMaker.instance(context);
        ParserFactory parserFactory = ParserFactory.instance(context);
        Log log = Log.instance(context);

        task.addTaskListener(new TaskListener() {
            @Override
            public void finished(TaskEvent event) {
                if (event.getKind() != TaskEvent.Kind.PARSE) return;

                JCCompilationUnit unit = (JCCompilationUnit) event.getCompilationUnit();
                JavaFileObject previousSource = log.useSource(unit.getSourceFile());
                try {
                    unit.accept(new TreeTranslator() {
                        private boolean inAnnotation;

                        @Override
                        public void visitAnnotation(JCTree.JCAnnotation tree) {
                            boolean previous = inAnnotation;
                            inAnnotation = true;
                            super.visitAnnotation(tree);
                            inAnnotation = previous;
                        }

                        @Override
                        public void visitLiteral(JCTree.JCLiteral tree) {
                            super.visitLiteral(tree);
                            if (inAnnotation || tree.getKind() != Tree.Kind.STRING_LITERAL) return;

                            String text = (String) tree.value;
                            if (text == null || !text.contains("$")) return;

                            maker.at(tree.pos);
                            JCTree.JCExpression expression = buildConcat(
                                    text, tree.pos + 1, maker, parserFactory, log);
                            if (expression != null) result = expression;
                        }
                    });
                } finally {
                    log.useSource(previousSource);
                }
            }
        });
    }

    private JCTree.@Nullable JCExpression buildConcat(
            @NotNull String text, int contentSourceStart, TreeMaker maker,
            ParserFactory parserFactory, Log log) {
        List<JCTree.JCExpression> expressions = new ArrayList<>();
        StringBuilder literal = new StringBuilder();
        int i = 0;
        boolean hasInterpolation = false;

        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '$' && i + 1 < text.length() && text.charAt(i + 1) == '$') {
                literal.append('$');
                hasInterpolation = true;
                i += 2;
                continue;
            }
            if (c == '$' && i + 1 < text.length() && text.charAt(i + 1) == '&') {
                literal.append('&');
                hasInterpolation = true;
                i += 2;
                continue;
            }

            if (c == '$' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if (Character.isDigit(next) || (!Character.isJavaIdentifierStart(next) && next != '{')) {
                    literal.append('$');
                    i++;
                    continue;
                }

                hasInterpolation = true;
                if (!literal.isEmpty()) {
                    expressions.add(maker.Literal(literal.toString()));
                    literal.setLength(0);
                }

                int dollarOffset = i;
                i++;
                String expressionText;
                int expressionOffset;
                boolean braced = false;
                if (text.charAt(i) == '{') {
                    braced = true;
                    int end = findMatchingBrace(text, i);
                    if (end == -1) {
                        log.rawError(contentSourceStart + dollarOffset,
                                "Unclosed Sugar interpolation; expected '}'");
                        literal.append(text.substring(dollarOffset));
                        break;
                    }
                    expressionText = text.substring(i + 1, end);
                    expressionOffset = i + 1;
                    i = end + 1;
                } else {
                    int start = i;
                    int parenDepth = 0;
                    int bracketDepth = 0;
                    boolean inString = false;
                    char quote = 0;
                    while (i < text.length()) {
                        char current = text.charAt(i);
                        if (inString) {
                            if (current == '\\') {
                                i++;
                                if (i < text.length()) i++;
                                continue;
                            }
                            if (current == quote) inString = false;
                            i++;
                            continue;
                        }
                        if (current == '"' || current == '\'') {
                            inString = true;
                            quote = current;
                            i++;
                            continue;
                        }
                        if (current == '(') { parenDepth++; i++; continue; }
                        if (current == ')') {
                            if (parenDepth == 0) break;
                            parenDepth--; i++; continue;
                        }
                        if (current == '[') { bracketDepth++; i++; continue; }
                        if (current == ']') {
                            if (bracketDepth == 0) break;
                            bracketDepth--; i++; continue;
                        }
                        if (parenDepth > 0 || bracketDepth > 0) { i++; continue; }
                        if (Character.isJavaIdentifierPart(current) || current == '.') { i++; continue; }
                        break;
                    }
                    expressionText = text.substring(start, i);
                    expressionOffset = start;
                }

                expressionText = convertSingleQuotes(expressionText);

                // Keep the established behavior: an empty ${} is literal text, not an error.
                if (expressionText.trim().isEmpty()) {
                    literal.append(braced ? "${}" : "$" );
                    continue;
                }

                // Padding makes javac parser diagnostics and expression-tree positions refer to
                // the original source file rather than to a temporary expression starting at 0.
                int sourcePosition = contentSourceStart + expressionOffset;
                String parserInput = " ".repeat(Math.max(0, sourcePosition)) + expressionText;
                Parser parser = parserFactory.newParser(parserInput, false, false, false);
                JCTree.JCExpression parsed = parser.parseExpression();
                if (parsed != null) expressions.add(parsed);
            } else {
                literal.append(c);
                i++;
            }
        }

        if (!hasInterpolation) return null;
        if (!literal.isEmpty()) expressions.add(maker.Literal(literal.toString()));
        if (expressions.isEmpty()) return null;

        maker.at(contentSourceStart);
        JCTree.JCExpression result = expressions.get(0);
        if (!(result instanceof JCTree.JCLiteral)) {
            result = maker.Binary(JCTree.Tag.PLUS, maker.Literal(""), result);
        }
        for (int index = 1; index < expressions.size(); index++) {
            result = maker.Binary(JCTree.Tag.PLUS, result, expressions.get(index));
        }
        return result;
    }

    private @NotNull String convertSingleQuotes(@NotNull String expression) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < expression.length()) {
            char c = expression.charAt(i);
            if (c == '"') {
                out.append(c);
                i++;
                while (i < expression.length()) {
                    char current = expression.charAt(i++);
                    out.append(current);
                    if (current == '\\' && i < expression.length()) out.append(expression.charAt(i++));
                    else if (current == '"') break;
                }
            } else if (c == '\'') {
                out.append('"');
                i++;
                while (i < expression.length()) {
                    char current = expression.charAt(i);
                    if (current == '\'') {
                        out.append('"');
                        i++;
                        break;
                    }
                    if (current == '\\') {
                        out.append(current);
                        i++;
                        if (i < expression.length()) out.append(expression.charAt(i++));
                    } else if (current == '"') {
                        out.append("\\\"");
                        i++;
                    } else {
                        out.append(current);
                        i++;
                    }
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private int findMatchingBrace(@NotNull String text, int openPosition) {
        int depth = 0;
        boolean inString = false;
        char quote = 0;
        for (int i = openPosition; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (c == '\\') { i++; continue; }
                if (c == quote) inString = false;
                continue;
            }
            if (c == '"' || c == '\'') {
                inString = true;
                quote = c;
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }
}