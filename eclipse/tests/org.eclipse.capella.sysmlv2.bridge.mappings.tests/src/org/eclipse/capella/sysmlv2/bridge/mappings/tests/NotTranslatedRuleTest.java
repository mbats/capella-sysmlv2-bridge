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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.capella.sysmlv2.bridge.application.transformation.ModelTransformationUtils;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.diagnostic.DiagnosticSeverity;
import org.obeonetwork.capella.sysmlv2.transformer.diagnostic.TransformationDiagnostic;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.common.data.modellingcore.RateKind;
import org.polarsys.capella.core.data.capellacommon.CapellacommonFactory;
import org.polarsys.capella.core.data.capellacommon.TransfoLink;
import org.polarsys.capella.core.data.capellacore.CapellacoreFactory;
import org.polarsys.capella.core.data.cs.CsFactory;
import org.polarsys.capella.core.data.cs.Interface;
import org.polarsys.capella.core.data.cs.InterfacePkg;
import org.polarsys.capella.core.data.fa.ComponentPort;
import org.polarsys.capella.core.data.fa.FaFactory;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.information.DataPkg;
import org.polarsys.capella.core.data.information.ExchangeItem;
import org.polarsys.capella.core.data.information.InformationFactory;
import org.polarsys.capella.core.data.la.CapabilityRealization;
import org.polarsys.capella.core.data.la.CapabilityRealizationPkg;
import org.polarsys.capella.core.data.la.LaFactory;
import org.polarsys.capella.core.data.la.LogicalArchitecture;
import org.polarsys.capella.core.data.la.LogicalComponent;

/**
 * Checks the rules on what is not translated, but reported.
 */
class NotTranslatedRuleTest {

    private static final LogicalComponent SYSTEM = component("Logical System");
    private static final LogicalComponent SENSOR = component("Sensor");
    private static final LogicalComponent CONTROLLER = component("Controller");

    private static final InterfacePkg INTERFACES = CsFactory.eINSTANCE.createInterfacePkg();
    private static final InterfacePkg EMPTY_INTERFACES = CsFactory.eINSTANCE.createInterfacePkg();
    private static final InterfacePkg PERSPECTIVE_INTERFACES = CsFactory.eINSTANCE.createInterfacePkg();
    private static final DataPkg DATA = InformationFactory.eINSTANCE.createDataPkg();
    private static final CapabilityRealizationPkg CAPABILITIES = LaFactory.eINSTANCE.createCapabilityRealizationPkg();

    private static final Interface INTERFACE = CsFactory.eINSTANCE.createInterface();
    private static final ExchangeItem ITEM = InformationFactory.eINSTANCE.createExchangeItem();
    private static final ExchangeItem DATA_ITEM = InformationFactory.eINSTANCE.createExchangeItem();
    private static final ExchangeItem PERSPECTIVE_ITEM = InformationFactory.eINSTANCE.createExchangeItem();
    private static final CapabilityRealization CAPABILITY = LaFactory.eINSTANCE.createCapabilityRealization();

    private static final ComponentPort PORT = FaFactory.eINSTANCE.createComponentPort("CP 1");
    private static final ComponentPort DEFAULT_PORT = FaFactory.eINSTANCE.createComponentPort("CP 2");
    private static final FunctionalExchange EXCHANGE = FaFactory.eINSTANCE.createFunctionalExchange();

    private static TransformationResult result;

    @BeforeAll
    static void transform() {
        var architecture = logicalArchitecture();
        CapellaTestFixtures.withEditingDomain(architecture, () -> result = ModelTransformationUtils.transform(architecture, "Model").result());
    }

    @Test
    @Rule("MIG-71")
    void theContentOfThePackagesOfAComponentMovesToThePerspective() {
        assertEquals("Interfaces", ownerName(ITEM));
        assertEquals("Interfaces", ownerName(DATA_ITEM));
        assertEquals("Capabilities", ownerName(CAPABILITY));
        KnownGap.of("MIG-71", () -> assertTrue(result.traceability().lookupTarget(INTERFACE).isPresent()));
    }

    @Test
    @Rule("MIG-71")
    void theLostVisibilityIsReported() {
        for (var moved : List.of(INTERFACES, DATA, CAPABILITIES)) {
            var diagnostic = diagnostic(moved);
            assertEquals(DiagnosticSeverity.WARNING, diagnostic.severity());
            assertTrue(diagnostic.message().endsWith("no longer restricted to 'Sensor'"), diagnostic.message());
        }
        assertEquals(List.of(), diagnostics(EMPTY_INTERFACES));
        assertEquals(List.of(), diagnostics(PERSPECTIVE_INTERFACES));
    }

    @Test
    @Rule("MIG-73")
    void theTransitionTracesAreReportedOnceForEachElement() {
        var diagnostic = diagnostic(CONTROLLER);
        assertEquals(DiagnosticSeverity.INFO, diagnostic.severity());
        assertTrue(diagnostic.message().endsWith("they are not written: "
                + EObjectUtils.describe(CONTROLLER) + " -> " + EObjectUtils.describe(SENSOR) + " [rule = 1.2, date = today]; "
                + EObjectUtils.describe(DEFAULT_PORT) + " -> " + EObjectUtils.describe(SYSTEM)), diagnostic.message());
    }

    @Test
    @Rule("MIG-80")
    void theResidualAttributesAreReportedWhenTheyDoNotHaveTheirDefaultValue() {
        assertTrue(diagnostics(EXCHANGE).stream().anyMatch(diagnostic -> diagnostic.message().endsWith("which are not written: isMulticast, kindOfRate")));
        assertTrue(diagnostic(PORT).message().endsWith("which are not written: ownedProtocols, isAbstract"), diagnostic(PORT).message());
        assertEquals(List.of(), diagnostics(DEFAULT_PORT));
    }

    private static LogicalArchitecture logicalArchitecture() {
        var architecture = LaFactory.eINSTANCE.createLogicalArchitecture();
        var components = LaFactory.eINSTANCE.createLogicalComponentPkg();
        architecture.setOwnedLogicalComponentPkg(components);
        components.getOwnedLogicalComponents().add(SYSTEM);
        SYSTEM.getOwnedLogicalComponents().addAll(List.of(SENSOR, CONTROLLER));

        ITEM.setName("Measure");
        DATA_ITEM.setName("Status");
        PERSPECTIVE_ITEM.setName("Alarm");
        INTERFACE.setName("Reading");
        CAPABILITY.setName("Measure the speed");
        INTERFACES.getOwnedInterfaces().add(INTERFACE);
        INTERFACES.getOwnedExchangeItems().add(ITEM);
        DATA.getOwnedExchangeItems().add(DATA_ITEM);
        CAPABILITIES.getOwnedCapabilityRealizations().add(CAPABILITY);
        SENSOR.setOwnedInterfacePkg(INTERFACES);
        SENSOR.setOwnedDataPkg(DATA);
        SENSOR.setOwnedAbstractCapabilityPkg(CAPABILITIES);
        CONTROLLER.setOwnedInterfacePkg(EMPTY_INTERFACES);
        PERSPECTIVE_INTERFACES.getOwnedExchangeItems().add(PERSPECTIVE_ITEM);
        architecture.setOwnedInterfacePkg(PERSPECTIVE_INTERFACES);

        var trace = trace(CONTROLLER, SENSOR);
        for (var pair : List.of(List.of("rule", "1.2"), List.of("date", "today"))) {
            var value = CapellacoreFactory.eINSTANCE.createKeyValue();
            value.setKey(pair.getFirst());
            value.setValue(pair.getLast());
            trace.getKeyValuePairs().add(value);
        }
        // Capella also keeps in a component the traces of other elements.
        trace(CONTROLLER, SYSTEM).setSourceElement(DEFAULT_PORT);

        PORT.setIsAbstract(true);
        PORT.getOwnedProtocols().add(CapellacommonFactory.eINSTANCE.createStateMachine());
        SYSTEM.getOwnedFeatures().addAll(List.of(PORT, DEFAULT_PORT));

        EXCHANGE.setName("Speed");
        EXCHANGE.setIsMulticast(true);
        EXCHANGE.setKindOfRate(RateKind.CONTINUOUS);
        var functions = LaFactory.eINSTANCE.createLogicalFunctionPkg();
        architecture.setOwnedFunctionPkg(functions);
        var root = LaFactory.eINSTANCE.createLogicalFunction();
        root.setName("Root Logical Function");
        functions.getOwnedLogicalFunctions().add(root);
        root.getOwnedFunctionalExchanges().add(EXCHANGE);
        return architecture;
    }

    private static LogicalComponent component(String name) {
        var component = LaFactory.eINSTANCE.createLogicalComponent();
        component.setName(name);
        return component;
    }

    private static TransfoLink trace(LogicalComponent source, LogicalComponent target) {
        var trace = CapellacommonFactory.eINSTANCE.createTransfoLink();
        trace.setSourceElement(source);
        trace.setTargetElement(target);
        source.getOwnedTraces().add(trace);
        return trace;
    }

    private static String ownerName(EObject source) {
        return ((Element) result.traceability().lookupTarget(source).orElseThrow()).getOwner().getDeclaredName();
    }

    private static List<TransformationDiagnostic> diagnostics(EObject source) {
        return result.diagnostics().stream().filter(diagnostic -> diagnostic.source() == source).toList();
    }

    private static TransformationDiagnostic diagnostic(EObject source) {
        var diagnostics = diagnostics(source);
        assertEquals(1, diagnostics.size(), diagnostics.toString());
        return diagnostics.getFirst();
    }
}
