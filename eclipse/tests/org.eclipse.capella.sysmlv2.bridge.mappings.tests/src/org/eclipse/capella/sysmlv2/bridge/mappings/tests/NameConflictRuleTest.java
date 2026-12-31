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
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.capella.sysmlv2.bridge.application.CapellaForSysonResourceSet;
import org.eclipse.capella.sysmlv2.bridge.mappings.CapellaMapperCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.PerformActionUsage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.TransformationEngine;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.MapperRegistry;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.core.data.fa.ComponentExchange;
import org.polarsys.capella.core.data.fa.ComponentExchangeKind;
import org.polarsys.capella.core.data.fa.ComponentPort;
import org.polarsys.capella.core.data.fa.FaFactory;
import org.polarsys.capella.core.data.fa.FunctionInputPort;
import org.polarsys.capella.core.data.fa.FunctionOutputPort;
import org.polarsys.capella.core.data.fa.FunctionalChain;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.fa.OrientationPortKind;
import org.polarsys.capella.core.data.la.LaFactory;
import org.polarsys.capella.core.data.la.LogicalComponent;
import org.polarsys.capella.core.data.la.LogicalFunction;
import org.polarsys.capella.core.data.la.LogicalFunctionPkg;

/**
 * Checks the rules on the elements with the same name. All the variants are in one source model, transformed once in
 * each naming mode.
 */
class NameConflictRuleTest {

    private static final LogicalFunction ROOT = function("Root");
    private static final LogicalFunction DISPLAY = function("Display");
    private static final LogicalFunction LOG = function("Log");
    private static final LogicalFunction ALARM = function("Alarm");
    private static final LogicalFunctionPkg GROUP = LaFactory.eINSTANCE.createLogicalFunctionPkg();
    private static final LogicalFunction GROUP_HOMONYM = function("Group");
    private static final FunctionOutputPort SHOWN = FaFactory.eINSTANCE.createFunctionOutputPort("FOP 1");
    private static final FunctionInputPort LOGGED = FaFactory.eINSTANCE.createFunctionInputPort("FIP 1");
    private static final FunctionInputPort ALARM_INPUT = FaFactory.eINSTANCE.createFunctionInputPort("Alarm");
    private static final FunctionInputPort SAME_INPUT = FaFactory.eINSTANCE.createFunctionInputPort("Same");
    private static final FunctionOutputPort SAME_OUTPUT = FaFactory.eINSTANCE.createFunctionOutputPort("Same");
    private static final FunctionalExchange FIRST_EXCHANGE = exchange("Shown");
    private static final FunctionalExchange SECOND_EXCHANGE = exchange("Shown");
    private static final FunctionalExchange EXCHANGE_OF_ANOTHER_OWNER = exchange("Shown");
    private static final FunctionalExchange EXCHANGE_NAMED_LIKE_A_FUNCTION = exchange("Display");
    private static final FunctionalChain CHAIN = FaFactory.eINSTANCE.createFunctionalChain("Log");

    private static final LogicalComponent SYSTEM = LaFactory.eINSTANCE.createLogicalComponent("System");
    private static final LogicalComponent CORE = LaFactory.eINSTANCE.createLogicalComponent("Core");
    private static final LogicalComponent SCREEN = LaFactory.eINSTANCE.createLogicalComponent("Screen");
    private static final ComponentPort CORE_PORT = port("Core", OrientationPortKind.INOUT);
    private static final ComponentPort SYSTEM_PORT = port("Video", OrientationPortKind.IN);
    private static final ComponentPort SOURCE = port("CP 1", OrientationPortKind.INOUT);
    private static final ComponentPort TARGET = port("CP 1", OrientationPortKind.INOUT);
    private static final ComponentExchange DELEGATION = componentExchange("Core", ComponentExchangeKind.DELEGATION, SYSTEM_PORT, SOURCE);
    private static final ComponentExchange FIRST_VIDEO = componentExchange("Video", ComponentExchangeKind.ASSEMBLY, SOURCE, TARGET);
    private static final ComponentExchange SECOND_VIDEO = componentExchange("Video", ComponentExchangeKind.ASSEMBLY, SOURCE, TARGET);

    private static TransformationResult renamed;

    private static TransformationResult kept;

    @BeforeAll
    static void transformAllVariants() {
        var architecture = LaFactory.eINSTANCE.createLogicalArchitecture();
        var functions = LaFactory.eINSTANCE.createLogicalFunctionPkg();
        architecture.setOwnedFunctionPkg(functions);
        functions.getOwnedLogicalFunctions().add(ROOT);
        ROOT.getOwnedFunctions().addAll(List.of(LOG, DISPLAY, GROUP_HOMONYM));
        GROUP.setName("Group");
        ROOT.getOwnedLogicalFunctionPkgs().add(GROUP);
        DISPLAY.getOwnedFunctions().add(ALARM);
        DISPLAY.getOutputs().addAll(List.of(SHOWN, SAME_OUTPUT));
        DISPLAY.getInputs().addAll(List.of(ALARM_INPUT, SAME_INPUT));
        LOG.getInputs().add(LOGGED);
        ROOT.getOwnedFunctionalChains().add(CHAIN);
        // Written in the root function too, because it is the common ancestor of the ports.
        DISPLAY.getOwnedFunctionalExchanges().add(FIRST_EXCHANGE);
        ROOT.getOwnedFunctionalExchanges().add(SECOND_EXCHANGE);
        ROOT.getOwnedFunctionalExchanges().add(EXCHANGE_NAMED_LIKE_A_FUNCTION);
        var output = FaFactory.eINSTANCE.createFunctionOutputPort("FOP 1");
        var input = FaFactory.eINSTANCE.createFunctionInputPort("FIP 1");
        var source = function("Detect");
        var target = function("Beep");
        ALARM.getOwnedFunctions().addAll(List.of(source, target));
        source.getOutputs().add(output);
        target.getInputs().add(input);
        ROOT.getOwnedFunctionalExchanges().add(EXCHANGE_OF_ANOTHER_OWNER);
        EXCHANGE_OF_ANOTHER_OWNER.setSource(output);
        EXCHANGE_OF_ANOTHER_OWNER.setTarget(input);

        var components = LaFactory.eINSTANCE.createLogicalComponentPkg();
        architecture.setOwnedLogicalComponentPkg(components);
        components.getOwnedLogicalComponents().add(SYSTEM);
        SYSTEM.getOwnedLogicalComponents().addAll(List.of(CORE, SCREEN));
        SYSTEM.getOwnedFeatures().addAll(List.of(CORE_PORT, SYSTEM_PORT));
        CORE.getOwnedFeatures().add(SOURCE);
        SCREEN.getOwnedFeatures().add(TARGET);
        SYSTEM.getOwnedComponentExchanges().addAll(List.of(DELEGATION, FIRST_VIDEO, SECOND_VIDEO));
        for (var function : List.of(function("Process"), function("Process"))) {
            (SCREEN.getOwnedFunctionalAllocation().isEmpty() ? LOG : ALARM).getOwnedFunctions().add(function);
            var allocation = FaFactory.eINSTANCE.createComponentFunctionalAllocation();
            allocation.setSourceElement(SCREEN);
            allocation.setTargetElement(function);
            SCREEN.getOwnedFunctionalAllocation().add(allocation);
        }

        renamed = transform(architecture, false);
        kept = transform(architecture, true);
    }

    @Test
    @Rule("MIG-5")
    void exchangesWithTheSameNameAreRenamed() {
        assertSame(target(FIRST_EXCHANGE, renamed).getOwner(), target(SECOND_EXCHANGE, renamed).getOwner());
        assertRenamed("Shown", FIRST_EXCHANGE);
        assertRenamed("Shown (2)", SECOND_EXCHANGE);
        assertRenamed("Shown", EXCHANGE_OF_ANOTHER_OWNER);
    }

    @Test
    @Rule({ "MIG-5", "MIG-9" })
    void componentExchangesAreRenamedButNotThePortWithTheSameName() {
        assertRenamed("Video", SYSTEM_PORT);
        assertRenamed("Video (2)", FIRST_VIDEO);
        assertRenamed("Video (3)", SECOND_VIDEO);
    }

    @Test
    @Rule("MIG-9")
    void portsAreRenamedRatherThanFunctionsAndComponents() {
        assertRenamed("Alarm", ALARM);
        assertRenamed("Alarm (2)", ALARM_INPUT);
        assertRenamed("Core", CORE);
        assertRenamed("Core (2)", CORE_PORT);
        assertRenamed("CP 1", SOURCE);
        assertRenamed("CP 1", TARGET);
    }

    @Test
    @Rule("MIG-9")
    void oneOfTheOppositePortsIsRenamed() {
        assertEquals(List.of("Same", "Same (2)"),
                Stream.of(SAME_INPUT, SAME_OUTPUT).map(port -> target(port, renamed).getDeclaredName()).sorted().toList());
    }

    @Test
    @Rule("MIG-9")
    void packagesAndFunctionsKeepTheirName() {
        assertRenamed("Group", GROUP);
        assertRenamed("Group (2)", GROUP_HOMONYM);
        assertRenamed("Log", LOG);
        assertRenamed("Log (2)", CHAIN);
        assertRenamed("Display", DISPLAY);
        assertRenamed("Display (2)", EXCHANGE_NAMED_LIKE_A_FUNCTION);
    }

    @Test
    @Rule("MIG-9")
    void delegationsHaveNoNameToCompare() {
        assertRenamed(null, DELEGATION);
        assertEquals(List.of(), messages(DELEGATION, renamed));
    }

    @Test
    @Rule("MIG-53")
    void conflictsAreReportedInBothModes() {
        assertEquals(List.of("Name conflict: 'Shown' is renamed 'Shown (2)'"), messages(SECOND_EXCHANGE, renamed));
        assertEquals(List.of("Name conflict: 'Shown' is kept"), messages(SECOND_EXCHANGE, kept));
        assertEquals(List.of(), messages(FIRST_EXCHANGE, renamed));
        assertEquals(List.of(), messages(FIRST_EXCHANGE, kept));
        assertEquals(List.of("Name conflict: several allocated functions are named 'Process'"), messages(SCREEN, kept));
        assertEquals(renamed.diagnostics().stream().filter(diagnostic -> diagnostic.message().contains("named '")).map(diagnostic -> diagnostic.source()).toList(),
                kept.diagnostics().stream().filter(diagnostic -> diagnostic.message().contains("Name conflict")).map(diagnostic -> diagnostic.source()).toList());
    }

    @Test
    @Rule("MIG-53")
    void capellaNamesCanBeKept() {
        for (var source : List.of(FIRST_EXCHANGE, SECOND_EXCHANGE, ALARM_INPUT, CORE_PORT, CHAIN, FIRST_VIDEO, SECOND_VIDEO, GROUP_HOMONYM)) {
            assertEquals(source.getName(), target(source, kept).getDeclaredName());
        }
        assertEquals(Arrays.asList(null, null), performs(kept));
        assertEquals(Arrays.asList(null, "Process (2)"), performs(renamed));
    }

    private static List<String> performs(TransformationResult result) {
        return target(SCREEN, result).getOwnedElement().stream()
                .filter(PerformActionUsage.class::isInstance)
                .map(Element::getDeclaredName)
                .toList();
    }

    private static void assertRenamed(String name, EObject source) {
        assertEquals(name, target(source, renamed).getDeclaredName());
    }

    private static List<String> messages(EObject source, TransformationResult result) {
        return result.diagnostics().stream()
                .filter(diagnostic -> diagnostic.source() == source)
                .map(diagnostic -> diagnostic.message())
                .toList();
    }

    private static TransformationResult transform(EObject architecture, boolean keepNames) {
        var model = new CapellaForSysonResourceSet("Names");
        return new TransformationEngine(new MapperRegistry(CapellaMapperCatalog.createMappers()), model.getResourceSet(), keepNames)
                .transformAll(EObjectUtils.allContents(architecture), model.getDefaultStructure());
    }

    private static LogicalFunction function(String name) {
        var function = LaFactory.eINSTANCE.createLogicalFunction();
        function.setName(name);
        return function;
    }

    private static FunctionalExchange exchange(String name) {
        var exchange = FaFactory.eINSTANCE.createFunctionalExchange();
        exchange.setName(name);
        exchange.setSource(SHOWN);
        exchange.setTarget(LOGGED);
        return exchange;
    }

    private static ComponentPort port(String name, OrientationPortKind orientation) {
        var port = FaFactory.eINSTANCE.createComponentPort(name);
        port.setOrientation(orientation);
        return port;
    }

    private static ComponentExchange componentExchange(String name, ComponentExchangeKind kind, ComponentPort source, ComponentPort target) {
        var exchange = FaFactory.eINSTANCE.createComponentExchange(name);
        exchange.setKind(kind);
        exchange.setSource(source);
        exchange.setTarget(target);
        return exchange;
    }

    private static Element target(EObject source, TransformationResult result) {
        return (Element) result.traceability().lookupTarget(source).orElseThrow();
    }
}
