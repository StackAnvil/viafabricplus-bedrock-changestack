/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import net.raphimc.viabedrock.api.util.MoLangEngine;
import net.raphimc.viabedrock.api.util.MoLangMath;
import net.raphimc.viabedrock.api.util.MoLangParser;

import net.raphimc.viabedrock.api.model.MolangVariables;
import org.redlance.mocha.runtime.MolangInterpreter;
import org.redlance.mocha.parser.ast.AccessExpression;
import org.redlance.mocha.parser.ast.ArrayAccessExpression;
import org.redlance.mocha.parser.ast.BinaryExpression;
import org.redlance.mocha.parser.ast.CallExpression;
import org.redlance.mocha.parser.ast.FloatExpression;
import org.redlance.mocha.parser.ast.ExecutionScopeExpression;
import org.redlance.mocha.parser.ast.Expression;
import org.redlance.mocha.parser.ast.IdentifierExpression;
import org.redlance.mocha.parser.ast.StringExpression;
import org.redlance.mocha.parser.ast.StatementExpression;
import org.redlance.mocha.parser.ast.TernaryConditionalExpression;
import org.redlance.mocha.parser.ast.UnaryExpression;
import org.redlance.mocha.runtime.value.Function;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.NumberValue;
import org.redlance.mocha.runtime.value.ObjectProperty;
import org.redlance.mocha.runtime.value.ObjectValue;
import org.redlance.mocha.runtime.value.Value;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** Actor-local variables and frame queries for parsed Molang expressions. */
final class BedrockMolang {
    /** The context entry attachables set while an owner draws them. */
    private static final String OWNING_ENTITY = "owning_entity";
    /** The holder's variables, which owner variable reads use in place of the attachable's own. */
    static final String OWNING_ENTITY_VARIABLES = "owning_entity_variables";
    private final MolangInterpreter<?> engine = MolangInterpreter.standard();
    private Map<String, ?> queries = Map.of();
    private final BedrockMolangVariables variables = new BedrockMolangVariables();
    private float time, elapsed, delta;
    private MoLangEngine.Evaluation evaluation;
    private Set<String> missingQueries = new java.util.HashSet<>();

    BedrockMolang() {
        this.engine
                .scope()
                .set(
                        "math",
                        MoLangMath.extend((ObjectValue) this.engine.scope().get("math")));
        final ObjectValue query =
                name ->
                        ObjectProperty.property(
                                (Function<Object>)
                                        (_, arguments) -> {
                                            final List<Object> values = new ArrayList<>();
                                            for (int index = 0;
                                                    index < arguments.length();
                                                    index++) {
                                                final Value value = arguments.next().eval();
                                                values.add(
                                                        value != null && value.isString()
                                                                ? value.getAsString()
                                                                : value == null
                                                                        ? 0D
                                                                        : value.getAsNumber());
                                            }
                                            final Object supplied = this.queries.get(name);
                                            if (supplied == null && !Set.of("anim_time", "life_time", "delta_time", "spellcolor").contains(name))
                                                this.missingQueries.add(name);
                                            if (supplied
                                                    instanceof BedrockActorAnimation.Query function)
                                                return Value.of(
                                                        function.evaluate(List.copyOf(values)));
                                            return Value.of(
                                                    switch (name) {
                                                        case "anim_time" -> this.time;
                                                        case "life_time" ->
                                                                supplied == null
                                                                        ? this.elapsed
                                                                        : supplied;
                                                        case "delta_time" -> this.delta;
                                                        case "spellcolor" -> supplied == null ? BedrockMolangColor.ZERO : supplied;
                                                        default -> supplied == null ? 0F : supplied;
                                                    });
                                        },
                                true);
        this.engine.scope().set("query", query);
        this.engine.scope().set("q", query);
        this.engine.scope().set("variable", this.variables);
        this.engine.scope().set("v", this.variables);

    }

    boolean hasCompleteQueries() { return this.missingQueries.isEmpty(); }

    /** The queries this frame read without a supplied value, sorted for diagnostics. */
    java.util.List<String> missingQueries() { return this.missingQueries.stream().sorted().toList(); }

    /** A detached copy of this runtime's variables for scripts that read them as their owner's. */
    Value variablesSnapshot() {
        final BedrockMolangVariables snapshot = new BedrockMolangVariables();
        snapshot.setAllFrom(this.variables);
        return snapshot;
    }

    BedrockMolang copy() {
        final BedrockMolang copy = new BedrockMolang();
        copy.variables.setAllFrom(this.variables);
        copy.queries = Map.copyOf(this.queries);
        copy.missingQueries = this.missingQueries;
        copy.time = this.time;
        copy.elapsed = this.elapsed;
        copy.delta = this.delta;
        return copy;
    }

    void queries(
            final Map<String, ?> queries,
            final float time,
            final float elapsed,
            final float delta) {
        this.queries = queries;
        this.time = time;
        this.elapsed = elapsed;
        this.delta = delta;
    }

    void queries(final Map<String, ?> queries) { this.queries = queries; }

    /** Starts an independent query context without discarding pre-effect variables. */
    void resetQueries(final Map<String, ?> queries) {
        this.resetQueries(queries, 0, 0, 0);
    }

    /** A new actor frame owns its admission errors while retaining animation variables and clocks. */
    void resetQueries(final Map<String, ?> queries, final float time, final float elapsed, final float delta) {
        this.queries(queries, time, elapsed, delta);
        this.missingQueries = new java.util.HashSet<>();
    }

    void addQueries(final Map<String, ?> queries) {
        final Map<String, Object> merged = new HashMap<>(this.queries);
        merged.putAll(queries);
        this.queries = Map.copyOf(merged);
    }

    /** Advances particle clocks while retaining the captured actor query bindings. */
    void clock(final float time, final float elapsed, final float delta) {
        this.time = time;
        this.elapsed = elapsed;
        this.delta = delta;
    }

    void variables(final Map<String, Float> values) {
        values.forEach((name, value) -> this.variables.setPath(name, NumberValue.of(value)));
    }

    void variables(final MolangVariables values) {
        this.variables.apply(values);
    }

    void variable(final String name, final float value) {
        this.variables.set(name, NumberValue.of(value));
    }

    void binding(final String name, final Map<String, ?> values) {
        final MutableObjectBinding binding = new MutableObjectBinding();
        values.forEach((key, value) -> binding.set(key.toLowerCase(java.util.Locale.ROOT), Value.of(value)));
        this.engine.scope().set(name, binding);
    }

    void context(final Map<String, ?> values) {
        if (values.containsKey(OWNING_ENTITY) && !values.containsKey(OWNING_ENTITY_VARIABLES)) {
            // Parent setup runs in the holder's own runtime, so its owner variables are this runtime's variables.
            final Map<String, Object> owned = new HashMap<>(values);
            owned.put(OWNING_ENTITY_VARIABLES, this.variables);
            this.binding("context", owned);
        } else {
            this.binding("context", values);
        }
        this.engine.scope().set("c", this.engine.scope().get("context"));
    }

    <T> T evaluateGroup(final Supplier<T> expressions) {
        if (this.evaluation != null) return expressions.get();
        this.evaluation = MoLangEngine.createEvaluation(this.engine.scope());
        try {
            return expressions.get();
        } finally {
            this.evaluation = null;
        }
    }

    Value value(final Program program) {
        return program.expressions() == null
                ? NumberValue.of(program.constant())
                : this.evaluation == null ? MoLangEngine.eval(this.engine.scope(), program.expressions())
                : this.evaluation.eval(program.expressions());
    }

    Map<String, Value> saveVariables(final Set<String> names) {
        final Map<String, Value> saved = new HashMap<>();
        for (final String name : names) {
            final ObjectProperty property = this.variables.getProperty(name);
            saved.put(name, property == null ? null : property.value());
        }
        return saved;
    }

    void restoreVariables(final Map<String, Value> saved) {
        saved.forEach(this.variables::set);
    }

    float evaluate(final Program program, final float current) {
        if (program == null) return current;
        if (program.expressions() == null) return program.constant();
        this.engine.scope().set("this", NumberValue.of(current));
        final float value = (this.evaluation == null
                ? MoLangEngine.eval(this.engine.scope(), program.expressions())
                : this.evaluation.eval(program.expressions(), current)).getAsNumber();
        // Native Molang converts bad arithmetic results to zero.
        return Float.isFinite(value) ? value : 0;
    }

    record Program(float constant, List<Expression> expressions) {
        static Program parse(final JsonElement json, final float fallback) throws IOException {
            return parse(json, fallback, 4096, 512);
        }

        static Program script(final JsonElement json) throws IOException {
            if (json == null || !json.isJsonArray()) return parse(json, 0);
            if (json.getAsJsonArray().size() > 256)
                throw new IOException("Too many actor animation scripts");
            final StringBuilder combined = new StringBuilder();
            for (final JsonElement line : json.getAsJsonArray()) {
                if (!line.isJsonPrimitive()
                        || !line.getAsJsonPrimitive().isString()
                        || combined.length() + line.getAsString().length() > 16384)
                    throw new IOException("Invalid actor animation script");
                combined.append(line.getAsString());
            }
            return parse(new com.google.gson.JsonPrimitive(combined.toString()), 0, 16384, 2048);
        }

        static Program script(final List<String> lines) throws IOException {
            final JsonArray json = new JsonArray();
            lines.forEach(json::add);
            return script(json);
        }

        private static Program parse(
                final JsonElement json,
                final float fallback,
                final int maxLength,
                final int maxNodes)
                throws IOException {
            if (json == null) return new Program(fallback, null);
            if (!json.isJsonPrimitive()) throw new IOException("Invalid animation expression");
            if (json.getAsJsonPrimitive().isNumber()) {
                final float value = json.getAsFloat();
                if (!Float.isFinite(value))
                    throw new IOException("Invalid animation value");
                return new Program(value, null);
            }
            if (!json.getAsJsonPrimitive().isString() || json.getAsString().length() > maxLength)
                throw new IOException("Invalid animation expression");
            try {
                final List<Expression> expressions =
                        MoLangParser.parse(json.getAsString());
                final Limits limits = new Limits(maxNodes);
                final List<Expression> bounded = new ArrayList<>();
                for (final Expression expression : expressions)
                    bounded.add(limits.normalize(expression, 0));
                return new Program(0, MoLangEngine.compile(bounded));
            } catch (RuntimeException e) {
                throw new IOException("Invalid Molang animation expression", e);
            }
        }

    }

    private static final class Limits {
        private int nodes;
        private final int maxNodes;

        private Limits(final int maxNodes) {
            this.maxNodes = maxNodes;
        }

        Expression normalize(final Expression expression, final int depth) throws IOException {
            if (++this.nodes > this.maxNodes || depth > 32)
                throw new IOException("The animation expression is too complex");
            return switch (expression) {
                case FloatExpression _,
                        StringExpression _,
                        StatementExpression _,
                        IdentifierExpression _ ->
                        expression;
                case AccessExpression value -> {
                    final AccessExpression access =
                            new AccessExpression(
                                    this.normalize(value.object(), depth + 1), value.property());
                    yield query(value) ? new CallExpression(access, List.of()) : access;
                }
                case ArrayAccessExpression value ->
                        new ArrayAccessExpression(
                                this.normalize(value.array(), depth + 1),
                                this.normalize(value.index(), depth + 1));
                case BinaryExpression value -> {
                    final Expression left = this.normalize(value.left(), depth + 1),
                            right = this.normalize(value.right(), depth + 1);
                    // Attachable frames already carry their owner's queries, so the owner's query is the frame's query.
                    // Without an owner the native arrow yields 0.
                    if (value.op() == BinaryExpression.Op.ARROW && owningEntity(value.left())) {
                        if (ownerQuery(value.right()))
                            yield new TernaryConditionalExpression(left, right, FloatExpression.ZERO);
                        final Expression variable = ownerVariable(right);
                        if (variable != null)
                            yield new TernaryConditionalExpression(left, variable, FloatExpression.ZERO);
                    }
                    yield new BinaryExpression(value.op(), left, right);
                }
                case UnaryExpression value ->
                        new UnaryExpression(
                                value.op(), this.normalize(value.expression(), depth + 1));
                case TernaryConditionalExpression value ->
                        new TernaryConditionalExpression(
                                this.normalize(value.condition(), depth + 1),
                                this.normalize(value.trueExpression(), depth + 1),
                                this.normalize(value.falseExpression(), depth + 1));
                case ExecutionScopeExpression value -> {
                    final List<Expression> body = new ArrayList<>();
                    for (final Expression child : value.expressions())
                        body.add(this.normalize(child, depth + 1));
                    yield new ExecutionScopeExpression(body);
                }
                case CallExpression value -> {
                    final List<Expression> arguments = new ArrayList<>();
                    for (final Expression argument : value.arguments())
                        arguments.add(this.normalize(argument, depth + 1));
                    final Expression function =
                            value.function() instanceof AccessExpression access && query(access)
                                    ? new AccessExpression(
                                            this.normalize(access.object(), depth + 1),
                                            access.property())
                                    : this.normalize(value.function(), depth + 1);
                    yield new CallExpression(function, arguments);
                }
                default -> throw new IOException("Unsupported Molang expression node");
            };
        }

        private static boolean owningEntity(final Expression expression) {
            return expression instanceof AccessExpression access
                    && access.property().equalsIgnoreCase(OWNING_ENTITY)
                    && access.object() instanceof IdentifierExpression object
                    && (object.name().equalsIgnoreCase("context") || object.name().equalsIgnoreCase("c"));
        }

        /** Moves a variable read such as v.name or v.group.name onto the holder's variables in the context. */
        private static Expression ownerVariable(final Expression expression) {
            if (!(expression instanceof AccessExpression access)) return null;
            if (access.object() instanceof IdentifierExpression root
                    && (root.name().equalsIgnoreCase("variable") || root.name().equalsIgnoreCase("v")))
                return new AccessExpression(new AccessExpression(new IdentifierExpression("context"), OWNING_ENTITY_VARIABLES),
                        access.property());
            final Expression object = ownerVariable(access.object());
            return object == null ? null : new AccessExpression(object, access.property());
        }

        private static boolean ownerQuery(final Expression expression) {
            final Expression target = expression instanceof CallExpression call ? call.function() : expression;
            return target instanceof AccessExpression access && query(access);
        }

        private static boolean query(final AccessExpression access) {
            return access.object() instanceof IdentifierExpression object
                    && (object.name().equalsIgnoreCase("query")
                            || object.name().equalsIgnoreCase("q"));
        }
    }
}
