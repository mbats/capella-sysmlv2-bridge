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

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.obeonetwork.capella.sysmlv2.transformer.diagnostic.DiagnosticsCollector;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.polarsys.capella.common.data.activity.ActivityPackage;
import org.polarsys.capella.common.data.modellingcore.ModellingcorePackage;
import org.polarsys.capella.core.data.capellacommon.AbstractCapabilityPkg;
import org.polarsys.capella.core.data.capellacommon.TransfoLink;
import org.polarsys.capella.core.data.capellacore.CapellacorePackage;
import org.polarsys.capella.core.data.capellacore.Namespace;
import org.polarsys.capella.core.data.cs.Component;
import org.polarsys.capella.core.data.cs.InterfacePkg;
import org.polarsys.capella.core.data.fa.ComponentPort;
import org.polarsys.capella.core.data.fa.FaPackage;
import org.polarsys.capella.core.data.information.DataPkg;
import org.polarsys.capella.core.data.information.InformationPackage;

/**
 * Reports what the model loses because it is not translated, by decision. No mapper handles these elements and attributes.
 */
public final class NotTranslated {

    /** Attributes that the user interface of Capella neither shows nor creates. */
    private static final List<EStructuralFeature> RESIDUAL_ATTRIBUTES = List.of(
            ModellingcorePackage.Literals.MODEL_ELEMENT__OWNED_MIGRATED_ELEMENTS,
            ModellingcorePackage.Literals.ABSTRACT_RELATIONSHIP__REALIZED_FLOW,
            CapellacorePackage.Literals.NAMESPACE__NAMING_RULES,
            CapellacorePackage.Literals.NAMED_RELATIONSHIP__NAMING_RULES,
            ActivityPackage.Literals.OBJECT_FLOW__IS_MULTICAST,
            ActivityPackage.Literals.OBJECT_FLOW__IS_MULTIRECEIVE,
            ActivityPackage.Literals.ACTIVITY_EDGE__KIND_OF_RATE,
            ActivityPackage.Literals.ACTIVITY_EDGE__RATE,
            ActivityPackage.Literals.ACTIVITY_EDGE__PROBABILITY,
            ActivityPackage.Literals.ACTIVITY_EDGE__WEIGHT,
            ActivityPackage.Literals.ACTIVITY_EDGE__INTERRUPTS,
            FaPackage.Literals.FUNCTIONAL_EXCHANGE__EXCHANGE_SPECIFICATIONS,
            InformationPackage.Literals.EXCHANGE_ITEM__OWNED_EXCHANGE_ITEM_INSTANCES,
            InformationPackage.Literals.PORT__OWNED_PROTOCOLS);

    private NotTranslated() {
        // utility class
    }

    /**
     * Reports the losses of a model.
     *
     * @param sources
     *            all the elements of the Capella model
     * @param diagnostics
     *            diagnostics of the transformation
     */
    public static void report(Collection<? extends EObject> sources, DiagnosticsCollector diagnostics) {
        sources.forEach(source -> {
            reportComponentPackage(source, diagnostics);
            reportTransitionTraces(source, diagnostics);
            reportResidualAttributes(source, diagnostics);
        });
    }

    /** The mappers of the content create it in the packages of the perspective, wherever it is in Capella. */
    @Rule("MIG-71")
    private static void reportComponentPackage(EObject source, DiagnosticsCollector diagnostics) {
        var isContentMoved = source instanceof InterfacePkg || source instanceof DataPkg || source instanceof AbstractCapabilityPkg;
        if (isContentMoved && source.eContainer() instanceof Component component && !source.eContents().isEmpty()) {
            diagnostics.addWarning(source, "Package owned by a component: it is not written. Its content belongs to the perspective, and is no longer restricted to '"
                    + component.getName() + "'");
        }
    }

    /** One entry for each element that contains traces: a component also contains the ones of its states, for example. */
    @Rule("MIG-73")
    private static void reportTransitionTraces(EObject source, DiagnosticsCollector diagnostics) {
        if (source instanceof Namespace namespace) {
            var traces = namespace.getOwnedTraces().stream()
                    .filter(TransfoLink.class::isInstance)
                    .map(trace -> describe((TransfoLink) trace))
                    .toList();
            if (!traces.isEmpty()) {
                diagnostics.addInfo(source, "Transition traces in " + EObjectUtils.describe(source) + ", out of scope: they are not written: "
                        + String.join("; ", traces));
            }
        }
    }

    private static String describe(TransfoLink trace) {
        var ends = describe(trace.getSourceElement()) + " -> " + describe(trace.getTargetElement());
        var values = trace.getKeyValuePairs().stream()
                .map(pair -> pair.getKey() + " = " + pair.getValue())
                .collect(Collectors.joining(", "));
        return values.isEmpty() ? ends : ends + " [" + values + "]";
    }

    private static String describe(EObject element) {
        return element == null ? "unknown" : EObjectUtils.describe(element);
    }

    @Rule("MIG-80")
    private static void reportResidualAttributes(EObject source, DiagnosticsCollector diagnostics) {
        var attributes = RESIDUAL_ATTRIBUTES.stream()
                .filter(attribute -> isSet(source, attribute))
                .map(EStructuralFeature::getName)
                .collect(Collectors.toList());
        if (source instanceof ComponentPort && isSet(source, CapellacorePackage.Literals.FEATURE__IS_ABSTRACT)) {
            attributes.add(CapellacorePackage.Literals.FEATURE__IS_ABSTRACT.getName());
        }
        if (!attributes.isEmpty()) {
            diagnostics.addWarning(source, "Attributes that Capella does not show, which are not written: " + String.join(", ", attributes));
        }
    }

    private static boolean isSet(EObject source, EStructuralFeature attribute) {
        return attribute.getEContainingClass().isSuperTypeOf(source.eClass()) && source.eIsSet(attribute);
    }
}
