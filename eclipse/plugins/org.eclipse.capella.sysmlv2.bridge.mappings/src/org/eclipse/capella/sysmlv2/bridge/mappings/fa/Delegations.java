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
package org.eclipse.capella.sysmlv2.bridge.mappings.fa;

import java.util.ArrayList;

import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.syson.sysml.BindingConnectorAsUsage;
import org.eclipse.syson.sysml.Feature;
import org.eclipse.syson.sysml.metamodel.services.MetamodelMutationElementService;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.core.data.fa.ComponentExchange;
import org.polarsys.capella.core.data.fa.ComponentExchangeKind;

/**
 * Maps the delegations, which Capella saves as component exchanges, to a binding of their two ports.
 */
final class Delegations {

    private static final CommonQueryService QUERY_SERVICE = new CommonQueryService();

    private static final MetamodelMutationElementService MUTATION_SERVICE = new MetamodelMutationElementService();

    private Delegations() {
        // utility class
    }

    static boolean isDelegation(ComponentExchange source) {
        return source.getKind() == ComponentExchangeKind.DELEGATION;
    }

    /** Creates the binding in the closest component, or in the Structure package, that contains the two ports. */
    @Rule({ "CE-08", "MIG-11" })
    static BindingConnectorAsUsage create(ComponentExchange source, Feature from, Feature to, TransformationContext context) {
        var owner = QUERY_SERVICE.findClosestCommonAncestor(from, to,
                element -> QUERY_SERVICE.isComponent(element) || QUERY_SERVICE.isStructurePackage(element))
                .orElseThrow(() -> new IllegalStateException("No component contains the two ports of the delegation"));
        var target = MUTATION_SERVICE.createBindingConnectorAsUsage(from, to, from.getOwner(), to.getOwner(), owner);
        reportLosses(source, context);
        return target;
    }

    /** A binding only links the two ports. */
    @Rule({ "MIG-14", "MIG-76" })
    private static void reportLosses(ComponentExchange source, TransformationContext context) {
        var losses = new ArrayList<String>();
        if (source.getDescription() != null && !source.getDescription().isBlank()) {
            losses.add("description");
        }
        if (source.getStatus() != null) {
            losses.add("status");
        }
        if (!source.getAppliedPropertyValues().isEmpty() || !source.getOwnedPropertyValues().isEmpty()) {
            losses.add("property values");
        }
        if (!source.getConvoyedInformations().isEmpty()) {
            losses.add("exchange items");
        }
        if (!losses.isEmpty()) {
            context.diagnostics().addWarning(source, "Delegation migrated to a binding, without its " + String.join(", ", losses));
        }
    }
}
