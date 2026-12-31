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
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the rules on the textual notation. The bridge has nothing to do for them: the textual export of SysON follows
 * them. The tag of a test is the number of its rule.
 */
class TextExportIT {

    @TempDir
    private Path directory;

    @Test
    @Tag("MIG-12")
    void typesNamedLikeANeighbourAreQualified() throws IOException {
        assertUnchanged("""
                package Model {
                	package Interfaces {
                		item def Video;
                	}
                	package Functions {
                		private import Interfaces::*;
                		part Source {
                			item Video : Interfaces::Video;
                			item 'FOP 2' : Interfaces::Video;
                		}
                		part Video {
                			item 'FIP 1' : Interfaces::Video;
                		}
                	}
                }
                """);
    }

    @Test
    @Tag("MIG-16")
    void reservedWordsAreQuoted() throws IOException {
        assertUnchanged(List.of("action", "end", "entry", "first", "frame", "item", "part", "snapshot", "start", "state").stream()
                .map(word -> "\tpart '" + word + "';\n")
                .collect(Collectors.joining("", "package Model {\n", "}\n")));
    }

    private void assertUnchanged(String text) throws IOException {
        var file = Files.writeString(this.directory.resolve("model.sysml"), text);
        assertEquals(text.strip(), SysmlModels.toText(SysmlModels.expected(file)).strip());
    }
}
