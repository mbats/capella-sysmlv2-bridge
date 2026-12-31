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

import java.util.List;

import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.application.CapellaForSysonResourceSet;
import org.eclipse.capella.sysmlv2.bridge.mappings.CapellaMapperCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.FeatureDirectionKind;
import org.eclipse.syson.sysml.FlowUsage;
import org.eclipse.syson.sysml.InterfaceUsage;
import org.eclipse.syson.sysml.Usage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.obeonetwork.capella.sysmlv2.transformer.TransformationEngine;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.MapperRegistry;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationResult;
import org.polarsys.capella.core.data.cs.CsFactory;
import org.polarsys.capella.core.data.fa.FaFactory;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.information.ExchangeItem;
import org.polarsys.capella.core.data.information.InformationFactory;
import org.polarsys.capella.core.data.oa.CommunicationMean;
import org.polarsys.capella.core.data.oa.Entity;
import org.polarsys.capella.core.data.oa.OaFactory;
import org.polarsys.capella.core.data.oa.OperationalActivity;

/**
 * Checks the rules that only apply to the Operational Analysis. All the variants are in one source model, transformed once.
 */
class OperationalAnalysisRuleTest {

    private static final CommonQueryService QUERY = new CommonQueryService();

    private static final OperationalActivity OBSERVE = activity("Observe");
    private static final OperationalActivity DECIDE = activity("Decide");
    private static final OperationalActivity HOMONYM = activity("FIP 1");
    private static final ExchangeItem REPORT = InformationFactory.eINSTANCE.createExchangeItem("Report");
    private static final FunctionalExchange SITUATION = interaction("Situation", OBSERVE, DECIDE);
    private static final FunctionalExchange BRIEFING = interaction("Briefing", OBSERVE, DECIDE);
    private static final FunctionalExchange ORDER = interaction("Order", DECIDE, OBSERVE);
    private static final Entity CENTER = entity("Center");
    private static final Entity TEAM = entity("Team");
    private static final CommunicationMean RADIO = communicationMean("Radio", CENTER, TEAM);
    private static final CommunicationMean PHONE = communicationMean("Phone", TEAM, CENTER);

    private static TransformationResult result;

    @BeforeAll
    static void transformAllVariants() {
        var analysis = OaFactory.eINSTANCE.createOperationalAnalysis();
        var interfaces = CsFactory.eINSTANCE.createInterfacePkg();
        analysis.setOwnedInterfacePkg(interfaces);
        interfaces.getOwnedExchangeItems().add(REPORT);
        BRIEFING.getExchangedItems().add(REPORT);
        var activities = OaFactory.eINSTANCE.createOperationalActivityPkg();
        analysis.setOwnedFunctionPkg(activities);
        var root = activity("Root");
        activities.getOwnedOperationalActivities().add(root);
        root.getOwnedFunctions().addAll(List.of(OBSERVE, DECIDE));
        DECIDE.getOwnedFunctions().add(HOMONYM);
        root.getOwnedFunctionalExchanges().addAll(List.of(SITUATION, BRIEFING, ORDER));
        var entities = OaFactory.eINSTANCE.createEntityPkg();
        analysis.setOwnedEntityPkg(entities);
        entities.getOwnedEntities().addAll(List.of(CENTER, TEAM));
        entities.getOwnedCommunicationMeans().addAll(List.of(RADIO, PHONE));

        var model = new CapellaForSysonResourceSet("Operational Analysis");
        result = new TransformationEngine(new MapperRegistry(CapellaMapperCatalog.createMappers()), model.getResourceSet())
                .transformAll(EObjectUtils.allContents(analysis), model.getDefaultStructure());
        assertEquals(List.of(), result.diagnostics());
    }

    @Test
    @Rule("MIG-10")
    void portsAreGeneratedForInteractions() {
        assertPort("FOP 1", OBSERVE, FeatureDirectionKind.OUT, outputPort(SITUATION));
        assertPort("FOP 2", OBSERVE, FeatureDirectionKind.OUT, outputPort(BRIEFING));
        assertPort("FIP 1", OBSERVE, FeatureDirectionKind.IN, inputPort(ORDER));
        assertPort("FOP 1", DECIDE, FeatureDirectionKind.OUT, outputPort(ORDER));
    }

    @Test
    @Rule("MIG-10")
    void generatedPortsDoNotTakeTheNameOfAnotherElement() {
        assertEquals("FIP 1", target(HOMONYM).getDeclaredName());
        assertPort("FIP 2", DECIDE, FeatureDirectionKind.IN, inputPort(SITUATION));
        assertPort("FIP 3", DECIDE, FeatureDirectionKind.IN, inputPort(BRIEFING));
    }

    @Test
    @Rule("MIG-10")
    void generatedPortsHaveTheExchangeItemsOfTheInteraction() {
        for (var port : List.of(outputPort(BRIEFING), inputPort(BRIEFING))) {
            assertEquals(List.of(target(REPORT)), QUERY.getFunctionPortExchangeItems((Usage) port));
        }
        for (var port : List.of(outputPort(SITUATION), inputPort(SITUATION))) {
            assertEquals(List.of(), QUERY.getFunctionPortExchangeItems((Usage) port));
        }
    }

    @Test
    @Rule("MIG-10")
    void portsAreGeneratedForCommunicationMeans() {
        var radio = (InterfaceUsage) target(RADIO);
        var phone = (InterfaceUsage) target(PHONE);
        assertPort("CP 1", CENTER, FeatureDirectionKind.OUT, QUERY.getComponentExchangeSource(radio));
        assertPort("CP 1", TEAM, FeatureDirectionKind.IN, QUERY.getComponentExchangeTarget(radio));
        assertPort("CP 2", TEAM, FeatureDirectionKind.OUT, QUERY.getComponentExchangeSource(phone));
        assertPort("CP 2", CENTER, FeatureDirectionKind.IN, QUERY.getComponentExchangeTarget(phone));
    }

    private static void assertPort(String name, EObject owner, FeatureDirectionKind direction, Element port) {
        assertEquals(name, port.getDeclaredName());
        assertSame(target(owner), port.getOwner());
        assertEquals(direction, ((Usage) port).getDirection());
    }

    private static Element outputPort(FunctionalExchange interaction) {
        return QUERY.getFunctionalExchangeSource((FlowUsage) target(interaction));
    }

    private static Element inputPort(FunctionalExchange interaction) {
        return QUERY.getFunctionalExchangeTarget((FlowUsage) target(interaction));
    }

    private static OperationalActivity activity(String name) {
        var activity = OaFactory.eINSTANCE.createOperationalActivity();
        activity.setName(name);
        return activity;
    }

    private static Entity entity(String name) {
        var entity = OaFactory.eINSTANCE.createEntity();
        entity.setName(name);
        return entity;
    }

    private static FunctionalExchange interaction(String name, OperationalActivity source, OperationalActivity target) {
        var interaction = FaFactory.eINSTANCE.createFunctionalExchange();
        interaction.setName(name);
        interaction.setSource(source);
        interaction.setTarget(target);
        return interaction;
    }

    private static CommunicationMean communicationMean(String name, Entity source, Entity target) {
        var mean = OaFactory.eINSTANCE.createCommunicationMean();
        mean.setName(name);
        mean.setSource(source);
        mean.setTarget(target);
        return mean;
    }

    private static Element target(EObject source) {
        return (Element) result.traceability().lookupTarget(source).orElseThrow();
    }
}
