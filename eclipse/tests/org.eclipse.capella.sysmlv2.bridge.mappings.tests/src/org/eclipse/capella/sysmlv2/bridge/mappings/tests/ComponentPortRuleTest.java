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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.application.CapellaForSysonResourceSet;
import org.eclipse.capella.sysmlv2.bridge.mappings.CapellaMapperCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.capella.sysmlv2.bridge.mappings.tests.CapellaTestFixtures.ComponentExchangeFixture;
import org.eclipse.capella.sysmlv2.bridge.mappings.tests.CapellaTestFixtures.Perspective;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.FeatureDirectionKind;
import org.eclipse.syson.sysml.InterfaceUsage;
import org.eclipse.syson.sysml.PortUsage;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.TransformationEngine;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.MapperRegistry;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.core.data.fa.ComponentPort;
import org.polarsys.capella.core.data.fa.OrientationPortKind;
import org.polarsys.capella.core.data.information.InformationFactory;

/**
 * Checks the rules that apply to the ports of components and to the direction of their exchanges.
 */
class ComponentPortRuleTest {

    private static final CommonQueryService QUERY = new CommonQueryService();

    @Test
    @Rule("CP-02")
    void portsWithoutOrientationHaveNoDirection() {
        var fixture = componentExchange(Perspective.LOGICAL);
        orient(fixture, OrientationPortKind.UNSET, OrientationPortKind.UNSET);
        var result = transform(fixture);

        for (var source : List.of(fixture.exchange().getSourcePort(), fixture.exchange().getTargetPort())) {
            assertTrue(QUERY.isComponentPort(port(source, result)));
            assertEquals(null, port(source, result).getDirection());
        }
        assertExchange(fixture, result);
        assertTrue(result.diagnostics().isEmpty(), result.diagnostics().toString());
    }

    @Test
    @Rule("CP-02")
    void directionIsWrittenOnTheFeaturesOfThePort() {
        var fixture = componentExchange(Perspective.LOGICAL);
        orient(fixture, OrientationPortKind.OUT, OrientationPortKind.IN);
        var port = port(fixture.exchange().getSourcePort(), transform(fixture));

        assertEquals(FeatureDirectionKind.OUT, port.getDirection());
        KnownGap.of("CP-02", () -> assertTrue(hasFeature(port, FeatureDirectionKind.OUT)));
    }

    @Test
    @Rule("MIG-102")
    void reversedExchangesAreMigratedAndReported() {
        var fixture = componentExchange(Perspective.LOGICAL);
        orient(fixture, OrientationPortKind.IN, OrientationPortKind.OUT);
        var result = transform(fixture);

        assertExchange(fixture, result);
        var sourcePort = port(fixture.exchange().getSourcePort(), result);
        assertEquals(FeatureDirectionKind.IN, sourcePort.getDirection());
        assertEquals(FeatureDirectionKind.OUT, port(fixture.exchange().getTargetPort(), result).getDirection());
        assertEquals(List.of(fixture.exchange()), result.diagnostics().stream().map(diagnostic -> diagnostic.source()).toList());
        assertEquals("WARNING", result.diagnostics().getFirst().severity().name());
        KnownGap.of("MIG-102", () -> assertTrue(hasFeature(sourcePort, FeatureDirectionKind.OUT)));
    }

    @Test
    @Rule("MIG-54")
    void realizationsOfPortsAreOnlyReported() {
        var realized = componentExchange(Perspective.SYSTEM);
        var realizing = componentExchange(Perspective.LOGICAL);
        var source = (ComponentPort) realizing.exchange().getSourcePort();
        var realization = InformationFactory.eINSTANCE.createPortRealization();
        realization.setSourceElement(source);
        realization.setTargetElement(realized.exchange().getSourcePort());
        source.getOwnedPortRealizations().add(realization);
        var result = transform(realized, realizing);

        assertEquals(List.of(), QUERY.getRealized(port(source, result)));
        assertEquals(List.of(source), result.diagnostics().stream().map(diagnostic -> diagnostic.source()).toList());
        assertEquals("WARNING", result.diagnostics().getFirst().severity().name());
    }

    private static void assertExchange(ComponentExchangeFixture fixture, TransformationResult result) {
        var target = (InterfaceUsage) result.traceability().lookupTarget(fixture.exchange()).orElseThrow();
        assertTrue(QUERY.isComponentExchange(target));
        assertSame(port(fixture.exchange().getSourcePort(), result), QUERY.getComponentExchangeSource(target));
        assertSame(port(fixture.exchange().getTargetPort(), result), QUERY.getComponentExchangeTarget(target));
    }

    private static boolean hasFeature(PortUsage port, FeatureDirectionKind direction) {
        return port.getOwnedFeature().stream().anyMatch(feature -> feature.getDirection() == direction);
    }

    private static void orient(ComponentExchangeFixture fixture, OrientationPortKind source, OrientationPortKind target) {
        ((ComponentPort) fixture.exchange().getSourcePort()).setOrientation(source);
        ((ComponentPort) fixture.exchange().getTargetPort()).setOrientation(target);
    }

    private static PortUsage port(EObject source, TransformationResult result) {
        return (PortUsage) result.traceability().lookupTarget(source).orElseThrow();
    }

    private static TransformationResult transform(ComponentExchangeFixture... fixtures) {
        var inputs = Stream.of(fixtures).flatMap(fixture -> fixture.inputs().stream()).toList();
        var model = new CapellaForSysonResourceSet("Ports");
        return new TransformationEngine(new MapperRegistry(CapellaMapperCatalog.createMappers()), model.getResourceSet())
                .transformAll(inputs, model.getDefaultStructure());
    }
}
