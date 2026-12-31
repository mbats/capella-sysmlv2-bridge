/*******************************************************************************
 * Copyright (c) 2026 Obeo.
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package org.eclipse.capella.sysmlv2.bridge.product;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Transforms every real model of the repository with the packaged product, and checks its components.
 *
 * A model is a directory with an input. Each model needs a file in known-deviations, even when it has no known deviation.
 */
class ReferenceModelIT {

    private static final Path MODELS = Path.of(System.getProperty("bridge.corpus.directory")).resolveSibling("models");

    static List<String> models() throws IOException {
        try (var directories = Files.list(MODELS)) {
            return directories.filter(directory -> Files.isDirectory(directory.resolve("input"))).map(directory -> directory.getFileName().toString()).sorted().toList();
        }
    }

    @ParameterizedTest
    @MethodSource("models")
    void transformsTheModel(String name) throws Exception {
        var output = Path.of(System.getProperty("runtime.test.output")).toAbsolutePath().resolve(name);
        Files.createDirectories(output);

        var execution = ProductTestSupport.transform(MODELS.resolve(name + "/input/" + name + ".zip"), output);
        assertEquals(0, execution.exitCode(), execution.output());
        ReferenceModelComponents.check(extractedModel(output), ProductTestSupport.generatedModel(output),
                Path.of("src/test/resources/known-deviations", name + ".txt"));
    }

    /** The product extracts the archive in its output directory. */
    private static Path extractedModel(Path output) throws IOException {
        try (var files = Files.walk(output.resolve(".capella2sysmlv2/input"))) {
            var models = files.filter(path -> path.toString().endsWith(".capella")).toList();
            assertEquals(1, models.size(), "Capella models: " + models);
            return models.getFirst();
        }
    }
}
