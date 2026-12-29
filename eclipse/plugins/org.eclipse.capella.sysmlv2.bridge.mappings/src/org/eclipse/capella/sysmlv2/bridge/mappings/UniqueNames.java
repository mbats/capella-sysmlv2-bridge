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
package org.eclipse.capella.sysmlv2.bridge.mappings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.polarsys.capella.core.data.capellacore.NamedElement;
import org.polarsys.capella.core.data.cs.Component;
import org.polarsys.capella.core.data.fa.AbstractFunction;
import org.polarsys.capella.core.data.fa.FunctionPort;

/**
 * Computes the names of the elements whose Capella name is not unique, which SysML does not accept. The first element
 * keeps its name, the next ones are suffixed with " (2)", " (3)"... in the order of the model.
 */
public final class UniqueNames {

    private UniqueNames() {
        // utility class
    }

    /**
     * Returns the name of an element, made unique among its siblings when it is a function, a component or a function port.
     *
     * @param source
     *            Capella element
     * @return the name to write
     */
    @Rule("MIG-4")
    public static String of(NamedElement source) {
        var name = source.getName();
        if (name == null || name.isBlank() || source.eContainer() == null
                || !(source instanceof AbstractFunction || source instanceof Component || source instanceof FunctionPort)) {
            return name;
        }
        var siblings = source.eContainer().eContents().stream()
                // An input port and an output port with the same name are another rule (MIG-9).
                .filter(sibling -> sibling.eClass() == source.eClass())
                .map(NamedElement.class::cast)
                .toList();
        return of(siblings.stream().map(NamedElement::getName).toList()).get(siblings.indexOf(source));
    }

    /**
     * Makes the names of a list unique.
     *
     * @param names
     *            names, in the order of the model
     * @return the unique names, in the same order
     */
    public static List<String> of(List<String> names) {
        var taken = new HashSet<>(names);
        var kept = new HashSet<String>();
        var uniqueNames = new ArrayList<String>();
        for (var name : names) {
            var uniqueName = name;
            if (!kept.add(name) && name != null && !name.isBlank()) {
                for (int index = 2; !taken.add(uniqueName); index++) {
                    uniqueName = name + " (" + index + ")";
                }
            }
            uniqueNames.add(uniqueName);
        }
        return uniqueNames;
    }
}
