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

import static org.eclipse.capella.sysmlv2.bridge.mappings.tests.CapellaTestFixtures.componentExchange;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.application.CapellaForSysonResourceSet;
import org.eclipse.capella.sysmlv2.bridge.mappings.CapellaMapperCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.capella.sysmlv2.bridge.mappings.tests.CapellaTestFixtures.ComponentExchangeFixture;
import org.eclipse.capella.sysmlv2.bridge.mappings.tests.CapellaTestFixtures.Perspective;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.BindingConnectorAsUsage;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.InterfaceUsage;
import org.eclipse.syson.sysml.PortUsage;
import org.eclipse.syson.sysml.Usage;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.TransformationEngine;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.MapperRegistry;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.core.data.cs.CsFactory;
import org.polarsys.capella.core.data.cs.Part;
import org.polarsys.capella.core.data.fa.ComponentExchangeKind;
import org.polarsys.capella.core.data.fa.ComponentPort;
import org.polarsys.capella.core.data.fa.FaFactory;
import org.polarsys.capella.core.data.fa.OrientationPortKind;
import org.polarsys.capella.core.data.information.InformationFactory;
import org.polarsys.capella.core.data.la.LogicalArchitecture;
import org.polarsys.capella.core.data.la.LogicalComponent;

/**
 * Checks the rules that apply to component exchanges and to delegations.
 */
class ComponentExchangeRuleTest {

    private static final CommonQueryService QUERY = new CommonQueryService();

    @Test
    @Rule("CE-08")
    void delegationsAreBindingsOwnedByTheDelegatingComponent() {
        var fixture = delegation();
        var port = port("System Port", OrientationPortKind.IN);
        ((LogicalComponent) fixture.root()).getOwnedFeatures().add(port);
        fixture.exchange().setSource(port);
        var result = transform(fixture);

        assertBinding(fixture, result);
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    @Test
    @Rule("MIG-11")
    void exchangesAreInTheCommonAncestorOfTheirEnds() {
        var fixture = componentExchange(Perspective.LOGICAL);
        var owner = (LogicalComponent) fixture.exchange().getSourcePort().eContainer();
        owner.getOwnedComponentExchanges().add(fixture.exchange());
        var result = transform(fixture);

        assertSame(target(fixture.root(), result), target(fixture.exchange(), result).getOwner());
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    @Test
    @Rule({ "CE-08", "MIG-11" })
    void delegationsBetweenComponentsThatAreNotNestedAreInTheirCommonAncestor() {
        var fixture = delegation();
        var owner = (LogicalComponent) fixture.exchange().getSourcePort().eContainer();
        owner.getOwnedComponentExchanges().add(fixture.exchange());

        assertBinding(fixture, transform(fixture));
    }

    @Test
    @Rule({ "CE-08", "MIG-14", "MIG-76" })
    void lossesOfDelegationsAreReported() {
        var fixture = delegation();
        fixture.exchange().setDescription("Carries data");
        var data = InformationFactory.eINSTANCE.createDataPkg();
        ((LogicalArchitecture) fixture.architecture()).setOwnedDataPkg(data);
        var item = InformationFactory.eINSTANCE.createExchangeItem("Data");
        data.getOwnedExchangeItems().add(item);
        fixture.exchange().getConvoyedInformations().add(item);
        var result = transform(fixture);

        assertBinding(fixture, result);
        assertEquals(List.of("Delegation migrated to a binding, without its description, exchange items"),
                result.diagnostics().stream().map(diagnostic -> diagnostic.message()).toList());
        var ports = List.of(target(fixture.exchange().getSourcePort(), result), target(fixture.exchange().getTargetPort(), result));
        KnownGap.of("CE-08", () -> assertFalse(((BindingConnectorAsUsage) target(fixture.exchange(), result)).getRelatedFeature().containsAll(ports)));
        KnownGap.of("MIG-14", () -> assertTrue(ports.stream().allMatch(port -> hasItem((PortUsage) port))));
        KnownGap.of("MIG-76", () -> assertTrue(ports.stream().allMatch(port -> hasItem((PortUsage) port))));
    }

    @Test
    @Rule("MIG-76")
    void delegationsAreNotRealized() {
        var realized = delegation(Perspective.SYSTEM);
        var realizing = componentExchange(Perspective.LOGICAL);
        var realization = FaFactory.eINSTANCE.createComponentExchangeRealization();
        realization.setSourceElement(realizing.exchange());
        realization.setTargetElement(realized.exchange());
        realizing.exchange().getOwnedComponentExchangeRealizations().add(realization);
        var result = transform(realized, realizing);

        assertEquals(List.of(), QUERY.getRealized((Usage) target(realizing.exchange(), result)));
        assertTrue(result.traceability().isSkipped(realization));
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    @Test
    @Rule("MIG-15")
    void exchangesWithoutPortsHaveGeneratedPorts() {
        var fixture = componentExchange(Perspective.LOGICAL);
        var source = part(fixture, (LogicalComponent) fixture.exchange().getSourcePort().eContainer());
        var target = part(fixture, (LogicalComponent) fixture.exchange().getTargetPort().eContainer());
        ((ComponentPort) fixture.exchange().getSourcePort()).setName("CP 1");
        ((ComponentPort) fixture.exchange().getTargetPort()).setName("CP 2");
        fixture.exchange().setKind(ComponentExchangeKind.ASSEMBLY);
        fixture.exchange().setSource(source);
        fixture.exchange().setTarget(target);
        var result = transform(fixture);

        var exchange = (InterfaceUsage) target(fixture.exchange(), result);
        assertEquals("Cable", exchange.getDeclaredName());
        assertEquals("CP 2", QUERY.getComponentExchangeSource(exchange).getDeclaredName());
        assertEquals("CP 1", QUERY.getComponentExchangeTarget(exchange).getDeclaredName());
        assertSame(target(source.getAbstractType(), result), QUERY.getComponentExchangeSource(exchange).getOwner());
        assertSame(target(target.getAbstractType(), result), QUERY.getComponentExchangeTarget(exchange).getOwner());
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    private static void assertBinding(ComponentExchangeFixture fixture, TransformationResult result) {
        var binding = (BindingConnectorAsUsage) target(fixture.exchange(), result);
        assertEquals(List.of(target(fixture.exchange().getSourcePort(), result), target(fixture.exchange().getTargetPort(), result)),
                binding.getRelatedFeature());
        assertSame(target(fixture.root(), result), binding.getOwner());
        assertEquals(null, binding.getDeclaredName());
        assertEquals(List.of(fixture.exchange().getId()), binding.getAliasIds());
    }

    private static boolean hasItem(PortUsage port) {
        return port.getNestedItem().stream().anyMatch(item -> "data".equalsIgnoreCase(item.getDeclaredName()));
    }

    private static ComponentExchangeFixture delegation() {
        return delegation(Perspective.LOGICAL);
    }

    private static ComponentExchangeFixture delegation(Perspective perspective) {
        var fixture = componentExchange(perspective);
        fixture.exchange().setKind(ComponentExchangeKind.DELEGATION);
        fixture.exchange().setDescription(null);
        ((ComponentPort) fixture.exchange().getSourcePort()).setOrientation(OrientationPortKind.IN);
        return fixture;
    }

    private static ComponentPort port(String name, OrientationPortKind orientation) {
        var port = FaFactory.eINSTANCE.createComponentPort(name);
        port.setOrientation(orientation);
        return port;
    }

    private static Part part(ComponentExchangeFixture fixture, LogicalComponent component) {
        var part = CsFactory.eINSTANCE.createPart("Part");
        part.setAbstractType(component);
        ((LogicalComponent) fixture.root()).getOwnedFeatures().add(part);
        return part;
    }

    private static Element target(EObject source, TransformationResult result) {
        return (Element) result.traceability().lookupTarget(source).orElseThrow();
    }

    private static TransformationResult transform(ComponentExchangeFixture... fixtures) {
        var inputs = new ArrayList<EObject>();
        for (var fixture : fixtures) {
            inputs.addAll(fixture.inputs());
        }
        var model = new CapellaForSysonResourceSet("Exchanges");
        return new TransformationEngine(new MapperRegistry(CapellaMapperCatalog.createMappers()), model.getResourceSet())
                .transformAll(inputs, model.getDefaultStructure());
    }
}
