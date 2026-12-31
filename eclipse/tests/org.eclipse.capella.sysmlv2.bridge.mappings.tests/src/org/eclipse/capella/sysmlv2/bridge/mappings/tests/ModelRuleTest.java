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
package org.eclipse.capella.sysmlv2.bridge.mappings.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.eclipse.capella.sysmlv2.bridge.application.transformation.ModelTransformationUtils;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.syson.sysml.NamespaceImport;
import org.eclipse.syson.sysml.OccurrenceDefinition;
import org.junit.jupiter.api.Test;
import org.polarsys.capella.core.data.la.LaFactory;

/**
 * Checks the rules that apply to the model itself.
 */
class ModelRuleTest {

    @Test
    @Rule("MIG-3")
    void theModelHasTheNameOfTheProjectAndNoShortNameNorVersion() {
        var root = transform(null);

        assertEquals("My Project", root.getDeclaredName());
        assertNull(root.getDeclaredShortName());
        assertEquals(List.of(), root.getDocumentation());
    }

    @Test
    @Rule("MIG-3")
    void theModelHasTheRequestedShortName() {
        assertEquals("MP", transform("MP").getDeclaredShortName());
    }

    @Test
    @Rule("MIG-28")
    void theModelImportsTheStandardLibraries() {
        var imports = transform(null).getOwnedRelationship().stream()
                .filter(NamespaceImport.class::isInstance)
                .map(relationship -> ((NamespaceImport) relationship).getImportedNamespace().getDeclaredName())
                .toList();

        assertEquals(List.of("Arcadia", "ModelingMetadata", "ScalarValues", "ISQ", "SI", "MeasurementReferences", "Quantities"), imports);
    }

    private static OccurrenceDefinition transform(String shortName) {
        return ModelTransformationUtils.transform(LaFactory.eINSTANCE.createLogicalArchitecture(), "My Project", shortName, false)
                .targetModel().getDefaultStructure().root();
    }
}
