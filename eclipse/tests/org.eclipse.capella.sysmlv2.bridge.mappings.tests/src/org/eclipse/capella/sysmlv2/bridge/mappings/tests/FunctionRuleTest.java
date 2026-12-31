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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.application.CapellaForSysonResourceSet;
import org.eclipse.capella.sysmlv2.bridge.mappings.CapellaMapperCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.ActionUsage;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.FlowUsage;
import org.eclipse.syson.sysml.Package;
import org.eclipse.syson.sysml.Usage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.TransformationEngine;
import org.obeonetwork.capella.sysmlv2.transformer.arcadia.ArcadiaModelStructure;
import org.obeonetwork.capella.sysmlv2.transformer.arcadia.ArcadiaPerspectiveStructure;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.MapperRegistry;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.core.data.ctx.CtxFactory;
import org.polarsys.capella.core.data.ctx.SystemFunction;
import org.polarsys.capella.core.data.fa.AbstractFunction;
import org.polarsys.capella.core.data.fa.FaFactory;
import org.polarsys.capella.core.data.fa.FunctionInputPort;
import org.polarsys.capella.core.data.fa.FunctionOutputPort;
import org.polarsys.capella.core.data.fa.FunctionPort;
import org.polarsys.capella.core.data.fa.FunctionalChain;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.information.InformationFactory;
import org.polarsys.capella.core.data.la.LaFactory;
import org.polarsys.capella.core.data.la.LogicalFunction;
import org.polarsys.capella.core.data.la.LogicalFunctionPkg;
import org.polarsys.capella.core.data.oa.OaFactory;
import org.polarsys.capella.core.data.oa.OperationalActivity;
import org.polarsys.capella.core.data.pa.PaFactory;
import org.polarsys.capella.core.data.pa.PhysicalFunction;

/**
 * Checks the rules that apply to functions. All the variants are in one source model, transformed once.
 */
class FunctionRuleTest {

    private static final CommonQueryService QUERY = new CommonQueryService();

    private static final OperationalActivity ACTIVITY = named(OaFactory.eINSTANCE.createOperationalActivity(), "Packaged");
    private static final SystemFunction SYSTEM_FUNCTION = named(CtxFactory.eINSTANCE.createSystemFunction(), "Packaged");
    private static final PhysicalFunction PHYSICAL_FUNCTION = named(PaFactory.eINSTANCE.createPhysicalFunction(), "Packaged");

    private static final LogicalFunction ROOT = logical("Root Logical Function");
    private static final LogicalFunction SECOND_ROOT = logical("Second Root");
    private static final LogicalFunction LOG = logical("Log Data");
    private static final LogicalFunction FORMAT = logical("Format Data");
    private static final LogicalFunction STORE = logical("Store");
    private static final LogicalFunction MANAGE = logical("Manage Power");
    private static final LogicalFunctionPkg FUNCTIONS = logicalPackage("Logical Functions");
    private static final LogicalFunctionPkg UTILITIES = logicalPackage("Utilities");
    private static final LogicalFunctionPkg ARCHIVE = logicalPackage("Archive");
    private static final LogicalFunctionPkg POWER = logicalPackage("Power Management");
    private static final FunctionalExchange ROOT_EXCHANGE = FaFactory.eINSTANCE.createFunctionalExchange();
    private static final FunctionalChain EMPTY_CHAIN = FaFactory.eINSTANCE.createFunctionalChain("Empty Chain");
    private static final FunctionalChain CAPABILITY_CHAIN = FaFactory.eINSTANCE.createFunctionalChain("Capability Chain");
    private static final FunctionalChain FUNCTION_CHAIN = FaFactory.eINSTANCE.createFunctionalChain("Function Chain");
    private static final List<LogicalFunction> HOMONYMS = List.of(logical("Same"), logical("Same"), logical("Same (2)"));
    private static final List<LogicalFunction> UNNAMED = List.of(logical(null), logical("Function 1"), logical(""));
    private static final List<FunctionPort> PORTS = List.of(FaFactory.eINSTANCE.createFunctionOutputPort("Out"),
            FaFactory.eINSTANCE.createFunctionOutputPort("Out"), FaFactory.eINSTANCE.createFunctionInputPort("Out"));
    private static final FunctionalExchange EXCHANGE = FaFactory.eINSTANCE.createFunctionalExchange();
    private static final FunctionalExchange MISPLACED_EXCHANGE = FaFactory.eINSTANCE.createFunctionalExchange();

    private static final FunctionInputPort REALIZING_PORT = FaFactory.eINSTANCE.createFunctionInputPort("In");
    private static final FunctionInputPort REALIZED_PORT = FaFactory.eINSTANCE.createFunctionInputPort("In");

    private static ArcadiaModelStructure structure;
    private static TransformationResult result;

    @BeforeAll
    static void transformAllVariants() {
        var model = new CapellaForSysonResourceSet("Functions");
        structure = model.getDefaultStructure();
        var engine = new TransformationEngine(new MapperRegistry(CapellaMapperCatalog.createMappers()), model.getResourceSet());
        var sources = Stream.of(operationalAnalysis(), systemAnalysis(), logicalArchitecture(), physicalArchitecture())
                .flatMap(architecture -> EObjectUtils.allContents(architecture).stream())
                .toList();
        result = engine.transformAll(sources, structure);
        assertEquals(Set.of(EMPTY_CHAIN, CAPABILITY_CHAIN, FUNCTION_CHAIN, HOMONYMS.get(1), PORTS.get(0), PORTS.get(1),
                UNNAMED.get(0), UNNAMED.get(2), REALIZING_PORT),
                result.diagnostics().stream().map(diagnostic -> diagnostic.source()).collect(Collectors.toSet()));
    }

    @Test
    @Rule("PKG-01")
    void functionPackagesOwnedByAFunctionAreKept() {
        assertPackage("Utilities", target(ROOT), UTILITIES);
        assertPackage("Archive", target(UTILITIES), ARCHIVE);
        assertSame(target(UTILITIES), target(LOG).getOwner());
        assertSame(target(LOG), target(FORMAT).getOwner());
        assertSame(target(ARCHIVE), target(STORE).getOwner());
    }

    @Test
    @Rule("PKG-01")
    void functionPackagesOwnedByAPackageAreKept() {
        assertEquals("Functions", target(FUNCTIONS).getDeclaredName());
        assertSame(target(FUNCTIONS), target(ROOT).getOwner());
        assertPackage("Power Management", target(FUNCTIONS), POWER);
        assertSame(target(POWER), target(MANAGE).getOwner());
    }

    @Test
    @Rule("PKG-01")
    void functionPackagesOfEveryPerspectiveAreKept() {
        for (var source : List.of(ACTIVITY, SYSTEM_FUNCTION, PHYSICAL_FUNCTION)) {
            assertTrue(target(source) instanceof ActionUsage);
            assertPackage("Group", target(source.eContainer().eContainer()), source.eContainer());
            assertSame(target(source.eContainer()), target(source).getOwner());
        }
    }

    @Test
    @Rule("PKG-01")
    void functionsInPackagesKeepTheirExchangesAndRealizations() {
        assertTrue(target(EXCHANGE) instanceof FlowUsage);
        assertSame(target(ROOT), target(EXCHANGE).getOwner());
        assertEquals(List.of(target(SYSTEM_FUNCTION)), QUERY.getRealized((ActionUsage) target(LOG)));
    }

    @Test
    @Rule("MIG-11")
    void exchangesAreInTheCommonAncestorOfTheirEnds() {
        assertTrue(target(MISPLACED_EXCHANGE) instanceof FlowUsage);
        assertSame(target(ROOT), target(MISPLACED_EXCHANGE).getOwner());
    }

    @Test
    @Rule("MIG-54")
    void realizationsOfPortsAreOnlyReported() {
        assertEquals(List.of(), QUERY.getRealized((Usage) target(REALIZING_PORT)));
        assertEquals(1, result.diagnostics().stream().filter(diagnostic -> diagnostic.source() == REALIZING_PORT).count());
    }

    @Test
    @Rule("MIG-72")
    void realizationsGoFromTheRealizedToTheRealizingFunction() {
        var realizing = (ActionUsage) target(LOG);
        var realized = (ActionUsage) target(SYSTEM_FUNCTION);
        assertEquals(List.of(realized), QUERY.getRealized(realizing));
        assertEquals(List.of(realizing), QUERY.getRealizing(realized));
        assertEquals(List.of(), QUERY.getRealized(realized));
        assertSame(realizing, QUERY.getRealizations(realizing).getFirst().getOwner());
    }

    @Test
    @Rule("MIG-2")
    void rootFunctionsKeepTheirName() {
        assertRoot("Main Activity", structure.operationalAnalysis(), ACTIVITY.eContainer().eContainer());
        assertRoot("Main System Function", structure.systemAnalysis(), SYSTEM_FUNCTION.eContainer().eContainer());
        assertRoot("Root Logical Function", structure.logicalArchitecture(), ROOT);
        assertRoot("Main Physical Function", structure.physicalArchitecture(), PHYSICAL_FUNCTION.eContainer().eContainer());
    }

    private static void assertRoot(String name, ArcadiaPerspectiveStructure perspective, EObject source) {
        assertSame(perspective.rootFunction(), target(source));
        assertEquals(name, target(source).getDeclaredName());
    }

    @Test
    @Rule("PKG-01")
    void functionsBesideTheRootAreKept() {
        assertEquals("Root Logical Function", target(ROOT).getDeclaredName());
        assertEquals("Second Root", target(SECOND_ROOT).getDeclaredName());
        assertSame(target(FUNCTIONS), target(SECOND_ROOT).getOwner());
        assertSame(target(FUNCTIONS), target(ROOT_EXCHANGE).getOwner());
    }

    @Test
    @Rule({ "MIG-4", "MIG-9" })
    void siblingHomonymsAreRenamed() {
        assertEquals(List.of("Same", "Same (3)", "Same (2)"), HOMONYMS.stream().map(source -> target(source).getDeclaredName()).toList());
        assertEquals(List.of("Out (2)", "Out (3)", "Out"), PORTS.stream().map(source -> target(source).getDeclaredName()).toList());
    }

    @Test
    @Rule("MIG-8")
    void functionsWithoutNameHaveAGeneratedOne() {
        assertEquals(List.of("Function 2", "Function 1", "Function 3"), UNNAMED.stream().map(source -> target(source).getDeclaredName()).toList());
        assertEquals(List.of("Function without name (I_10): it is named 'Function 2'"), result.diagnostics().stream()
                .filter(diagnostic -> diagnostic.source() == UNNAMED.get(0)).map(diagnostic -> diagnostic.message()).toList());
    }

    @Test
    @Rule("MIG-52")
    void emptyChainsAreMigratedAndReported() {
        for (var chain : List.of(EMPTY_CHAIN, CAPABILITY_CHAIN, FUNCTION_CHAIN)) {
            assertTrue(QUERY.isFunctionalChain(target(chain)), chain.getName());
            assertEquals(chain.getName(), target(chain).getDeclaredName());
            assertSame(target(chain.eContainer()), target(chain).getOwner());
            assertEquals(1, result.diagnostics().stream().filter(diagnostic -> diagnostic.source() == chain).count());
        }
        assertEquals(List.of(), QUERY.getInvolvedFunctions((ActionUsage) target(EMPTY_CHAIN)));
        assertEquals(List.of(target(LOG), target(STORE)), QUERY.getInvolvedFunctions((ActionUsage) target(FUNCTION_CHAIN)));
    }

    private static void assertPackage(String name, Element owner, EObject source) {
        assertTrue(target(source) instanceof Package, name);
        assertEquals(name, target(source).getDeclaredName());
        assertSame(owner, target(source).getOwner(), name);
    }

    private static EObject operationalAnalysis() {
        var analysis = OaFactory.eINSTANCE.createOperationalAnalysis();
        var functions = OaFactory.eINSTANCE.createOperationalActivityPkg();
        var root = named(OaFactory.eINSTANCE.createOperationalActivity(), "Main Activity");
        var group = OaFactory.eINSTANCE.createOperationalActivityPkg();
        group.setName("Group");
        analysis.setOwnedFunctionPkg(functions);
        functions.getOwnedOperationalActivities().add(root);
        root.getOwnedOperationalActivityPkgs().add(group);
        group.getOwnedOperationalActivities().add(ACTIVITY);
        return analysis;
    }

    private static EObject systemAnalysis() {
        var analysis = CtxFactory.eINSTANCE.createSystemAnalysis();
        var functions = CtxFactory.eINSTANCE.createSystemFunctionPkg();
        var root = named(CtxFactory.eINSTANCE.createSystemFunction(), "Main System Function");
        var group = CtxFactory.eINSTANCE.createSystemFunctionPkg();
        group.setName("Group");
        analysis.setOwnedFunctionPkg(functions);
        functions.getOwnedSystemFunctions().add(root);
        root.getOwnedSystemFunctionPkgs().add(group);
        group.getOwnedSystemFunctions().add(SYSTEM_FUNCTION);
        return analysis;
    }

    private static EObject logicalArchitecture() {
        var architecture = LaFactory.eINSTANCE.createLogicalArchitecture();
        architecture.setOwnedFunctionPkg(FUNCTIONS);
        FUNCTIONS.getOwnedLogicalFunctions().addAll(List.of(ROOT, SECOND_ROOT));
        FUNCTIONS.getOwnedLogicalFunctionPkgs().add(POWER);
        POWER.getOwnedLogicalFunctions().add(MANAGE);
        MANAGE.getOwnedFunctions().addAll(HOMONYMS);
        MANAGE.getOwnedFunctions().addAll(UNNAMED);
        MANAGE.getOutputs().addAll(List.of((FunctionOutputPort) PORTS.get(0), (FunctionOutputPort) PORTS.get(1)));
        MANAGE.getInputs().add((FunctionInputPort) PORTS.get(2));
        ROOT.getOwnedLogicalFunctionPkgs().add(UTILITIES);
        UTILITIES.getOwnedLogicalFunctions().add(LOG);
        LOG.getOwnedFunctions().add(FORMAT);
        UTILITIES.getOwnedLogicalFunctionPkgs().add(ARCHIVE);
        ARCHIVE.getOwnedLogicalFunctions().add(STORE);

        var output = FaFactory.eINSTANCE.createFunctionOutputPort("Out");
        LOG.getOutputs().add(output);
        STORE.getInputs().add(REALIZING_PORT);
        SYSTEM_FUNCTION.getInputs().add(REALIZED_PORT);
        var portRealization = InformationFactory.eINSTANCE.createPortRealization();
        portRealization.setSourceElement(REALIZING_PORT);
        portRealization.setTargetElement(REALIZED_PORT);
        REALIZING_PORT.getOwnedPortRealizations().add(portRealization);
        EXCHANGE.setName("Data");
        EXCHANGE.setSource(output);
        EXCHANGE.setTarget(REALIZING_PORT);
        ROOT.getOwnedFunctionalExchanges().add(EXCHANGE);
        var misplacedOutput = FaFactory.eINSTANCE.createFunctionOutputPort("Misplaced Out");
        var misplacedInput = FaFactory.eINSTANCE.createFunctionInputPort("Misplaced In");
        FORMAT.getOutputs().add(misplacedOutput);
        STORE.getInputs().add(misplacedInput);
        MISPLACED_EXCHANGE.setName("Misplaced");
        MISPLACED_EXCHANGE.setSource(misplacedOutput);
        MISPLACED_EXCHANGE.setTarget(misplacedInput);
        LOG.getOwnedFunctionalExchanges().add(MISPLACED_EXCHANGE);
        ROOT.getOwnedFunctionalChains().addAll(List.of(EMPTY_CHAIN, FUNCTION_CHAIN));
        for (var function : List.of(LOG, STORE, LOG)) {
            var involvement = FaFactory.eINSTANCE.createFunctionalChainInvolvementFunction();
            involvement.setInvolved(function);
            FUNCTION_CHAIN.getOwnedFunctionalChainInvolvements().add(involvement);
        }
        var capabilities = LaFactory.eINSTANCE.createCapabilityRealizationPkg();
        var capability = LaFactory.eINSTANCE.createCapabilityRealization("Capability");
        architecture.setOwnedAbstractCapabilityPkg(capabilities);
        capabilities.getOwnedCapabilityRealizations().add(capability);
        capability.getOwnedFunctionalChains().add(CAPABILITY_CHAIN);
        var rootInput = FaFactory.eINSTANCE.createFunctionInputPort("Root In");
        SECOND_ROOT.getInputs().add(rootInput);
        ROOT_EXCHANGE.setName("Root Data");
        ROOT_EXCHANGE.setSource(output);
        ROOT_EXCHANGE.setTarget(rootInput);
        ROOT.getOwnedFunctionalExchanges().add(ROOT_EXCHANGE);

        var realization = FaFactory.eINSTANCE.createFunctionRealization();
        realization.setSourceElement(LOG);
        realization.setTargetElement(SYSTEM_FUNCTION);
        LOG.getOwnedFunctionRealizations().add(realization);
        return architecture;
    }

    private static EObject physicalArchitecture() {
        var architecture = PaFactory.eINSTANCE.createPhysicalArchitecture();
        var functions = PaFactory.eINSTANCE.createPhysicalFunctionPkg();
        var root = named(PaFactory.eINSTANCE.createPhysicalFunction(), "Main Physical Function");
        var group = PaFactory.eINSTANCE.createPhysicalFunctionPkg();
        group.setName("Group");
        architecture.setOwnedFunctionPkg(functions);
        functions.getOwnedPhysicalFunctions().add(root);
        root.getOwnedPhysicalFunctionPkgs().add(group);
        group.getOwnedPhysicalFunctions().add(PHYSICAL_FUNCTION);
        return architecture;
    }

    private static LogicalFunction logical(String name) {
        return named(LaFactory.eINSTANCE.createLogicalFunction(), name);
    }

    private static LogicalFunctionPkg logicalPackage(String name) {
        var pkg = LaFactory.eINSTANCE.createLogicalFunctionPkg();
        pkg.setName(name);
        return pkg;
    }

    private static <T extends AbstractFunction> T named(T function, String name) {
        function.setName(name);
        return function;
    }

    private static Element target(EObject source) {
        return (Element) result.traceability().lookupTarget(source).orElseThrow();
    }
}
