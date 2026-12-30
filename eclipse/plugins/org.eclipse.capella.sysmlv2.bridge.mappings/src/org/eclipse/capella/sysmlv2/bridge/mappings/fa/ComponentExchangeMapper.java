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

import static org.eclipse.capella.model.transverse.services.CommonQueryService.ARCADIA_PREFIX;
import static org.eclipse.capella.model.transverse.services.CommonQueryService.ARCADIA_REALIZATION;
import static org.eclipse.capella.model.transverse.services.CommonQueryService.ARCADIA_REALIZED;
import static org.eclipse.capella.model.transverse.services.CommonQueryService.ARCADIA_REALIZING;
import static org.eclipse.capella.model.transverse.services.CommonQueryService.PATH_SEPARATOR;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.capella.model.transverse.services.CommonCreationService;
import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.model.transverse.services.CommonUpdateService;
import org.eclipse.capella.sysmlv2.bridge.mappings.ArcadiaNames;
import org.eclipse.capella.sysmlv2.bridge.mappings.FeatureMappingCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.MapperUtils;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.capella.sysmlv2.bridge.mappings.SysmlNames;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Feature;
import org.eclipse.syson.sysml.FeatureDirectionKind;
import org.eclipse.syson.sysml.InterfaceUsage;
import org.eclipse.syson.sysml.PartUsage;
import org.eclipse.syson.sysml.PortUsage;
import org.eclipse.syson.sysml.SysmlPackage;
import org.eclipse.syson.sysml.Usage;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.DocumentingMapping;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.ElementMapper;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.FeatureMapping;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.common.data.modellingcore.ModellingcorePackage;
import org.polarsys.capella.core.data.cs.Component;
import org.polarsys.capella.core.data.cs.Part;
import org.polarsys.capella.core.data.fa.ComponentExchange;
import org.polarsys.capella.core.data.fa.ComponentExchangeEnd;
import org.polarsys.capella.core.data.fa.FaPackage;
import org.polarsys.capella.core.data.information.Port;
import org.polarsys.capella.core.data.oa.CommunicationMean;

/**
 * Maps a Capella {@link ComponentExchange} to Arcadia interfaces.
 *
 * @author Raphaël Pagé
 */
public final class ComponentExchangeMapper extends ElementMapper<ComponentExchange, Usage> {
    private static final CommonCreationService CREATION_SERVICE = new CommonCreationService();

    private static final CommonUpdateService UPDATE_SERVICE = new CommonUpdateService();

    private static final CommonQueryService QUERY_SERVICE = new CommonQueryService();

    public ComponentExchangeMapper() {
        super(ComponentExchange.class, ArcadiaNames.COMPONENT_EXCHANGE);
    }

    @Override
    public List<EObject> getCreationDependencies(ComponentExchange source) {
        if (source instanceof CommunicationMean cm) {
            if (cm.getSourceEntity() == null || cm.getTargetEntity() == null) {
                throw new IllegalArgumentException("Missing or unsupported communication mean endpoint");
            }
            return List.of(cm.getSourceEntity(), cm.getTargetEntity());
        }

        return List.of(endpoint(source.getSourcePort(), source.getSource()), endpoint(source.getTargetPort(), source.getTarget()));
    }

    /** Returns the port, or the component when the exchange has no port: the service then creates one. */
    @Rule("MIG-15")
    private static EObject endpoint(Port port, EObject end) {
        if (port != null) {
            return port;
        }
        return part(end).map(Part::getAbstractType)
                .filter(Component.class::isInstance)
                .orElseThrow(() -> new IllegalArgumentException("Missing or unsupported ComponentExchange endpoint"));
    }

    private static Optional<Part> part(EObject end) {
        if (end instanceof ComponentExchangeEnd exchangeEnd) {
            return Optional.ofNullable(exchangeEnd.getPart());
        }
        return Optional.ofNullable(end).filter(Part.class::isInstance).map(Part.class::cast);
    }

    @Override
    protected Usage createTarget(ComponentExchange source, TransformationContext context) {
        var endpoints = getCreationDependencies(source);
        var from = target(endpoints.getFirst(), context);
        var to = target(endpoints.getLast(), context);
        reportLostPart(source, source.getSource(), context);
        reportLostPart(source, source.getTarget(), context);
        if (Delegations.isDelegation(source)) {
            return Delegations.create(source, from, to, context);
        }
        InterfaceUsage target;
        if (from.getDirection() == FeatureDirectionKind.IN || to.getDirection() == FeatureDirectionKind.OUT) {
            target = createReversedExchange(source, from, to, context);
        } else {
            target = CREATION_SERVICE.createComponentExchange(from, to);
        }
        if (target != null) {
            nameGeneratedPort(endpoints.getFirst(), QUERY_SERVICE.getComponentExchangeSource(target), context);
            nameGeneratedPort(endpoints.getLast(), QUERY_SERVICE.getComponentExchangeTarget(target), context);
        }
        return target;
    }

    private static Feature target(EObject endpoint, TransformationContext context) {
        if (endpoint instanceof Component) {
            return MapperUtils.require(context.traceability(), endpoint, PartUsage.class);
        }
        return MapperUtils.require(context.traceability(), endpoint, PortUsage.class);
    }

    /** The other ports do not have their final name yet: the name given by the service can be the one of a Capella port. */
    @Rule("MIG-15")
    private static void nameGeneratedPort(EObject endpoint, Feature port, TransformationContext context) {
        if (!(endpoint instanceof Component component)) {
            return;
        }
        var names = new HashSet<String>();
        component.getContainedComponentPorts().forEach(existing -> names.add(existing.getName()));
        port.getOwner().getOwnedElement().stream()
                .filter(PortUsage.class::isInstance)
                .filter(other -> other != port && !context.traceability().containsTarget(other))
                .forEach(other -> names.add(other.getDeclaredName()));
        var index = 1;
        while (names.contains("CP " + index)) {
            index++;
        }
        port.setDeclaredName("CP " + index);
    }

    /** Capella saves an exchange that leaves an input port or enters an output port, but the service refuses it: hide the directions from it. */
    @Rule("MIG-102")
    private static InterfaceUsage createReversedExchange(ComponentExchange source, Feature from, Feature to, TransformationContext context) {
        var fromDirection = from.getDirection();
        var toDirection = to.getDirection();
        try {
            from.setDirection(null);
            to.setDirection(null);
            var target = CREATION_SERVICE.createComponentExchange(from, to);
            context.diagnostics().addWarning(source, "Exchange that leaves an input port or enters an output port: it is migrated as it is");
            return target;
        } finally {
            from.setDirection(fromDirection);
            to.setDirection(toDirection);
        }
    }

    /** An exchange can be connected to one of the parts of a component, but the component is written once. */
    @Rule("MIG-6")
    private static void reportLostPart(ComponentExchange source, EObject end, TransformationContext context) {
        part(end).filter(part -> part.getAbstractType() instanceof Component component && component.getRepresentingParts().size() > 1)
                .ifPresent(part -> context.diagnostics().addWarning(source, "Exchange connected to the part " + EObjectUtils.describe(part)
                        + " of a component used by several parts: it is connected to the component"));
    }

    @Override
    public List<FeatureMapping<ComponentExchange>> getFeatureMappings() {
        var mappings = new ArrayList<FeatureMapping<ComponentExchange>>(FeatureMappingCatalog.<ComponentExchange> getArcadiaElementMappings().stream()
                .map(ComponentExchangeMapper::exceptForDelegations)
                .toList());
        mappings.add(new DocumentingMapping<>(ModellingcorePackage.Literals.ABSTRACT_INFORMATION_FLOW__SOURCE, ArcadiaNames.COMPONENT_EXCHANGE_CP1));
        mappings.add(new DocumentingMapping<>(ModellingcorePackage.Literals.ABSTRACT_INFORMATION_FLOW__TARGET, ArcadiaNames.COMPONENT_EXCHANGE_CP2));
        mappings.add(new DocumentingMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__OWNED_COMPONENT_EXCHANGE_FUNCTIONAL_EXCHANGE_ALLOCATIONS,
                SysmlNames.OWNED_RELATIONSHIP));
        mappings.add(new DocumentingMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__SOURCE_PORT, ArcadiaNames.COMPONENT_EXCHANGE_CP1));
        mappings.add(new DocumentingMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__TARGET_PORT, ArcadiaNames.COMPONENT_EXCHANGE_CP2));
        mappings.add(new FeatureMapping<>(ModellingcorePackage.Literals.ABSTRACT_INFORMATION_FLOW__CONVOYED_INFORMATIONS, ArcadiaNames.COMPONENT_EXCHANGE_ALLOCATED_EXCHANGE_ITEMS,
                (source, context) -> {
                    if (!Delegations.isDelegation(source)) {
                        mapReferences(source, source.getConvoyedInformations(), ArcadiaNames.ALLOCATED_EXCHANGE_ITEMS, SysmlPackage.eINSTANCE.getItemUsage(), context);
                    }
                }));
        mappings.add(new FeatureMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__OWNED_COMPONENT_EXCHANGE_REALIZATIONS,
                ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZED, ARCADIA_PREFIX + ARCADIA_REALIZATION,
                ComponentExchangeMapper::mapRealizations));
        mappings.add(
                new DocumentingMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__OUTGOING_COMPONENT_EXCHANGE_REALIZATIONS, ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZED));
        mappings.add(
                new DocumentingMapping<>(FaPackage.Literals.COMPONENT_EXCHANGE__INCOMING_COMPONENT_EXCHANGE_REALIZATIONS, ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZING));
        return mappings;
    }

    /** A binding only keeps the identifier of the delegation. */
    @Rule("MIG-76")
    private static FeatureMapping<ComponentExchange> exceptForDelegations(FeatureMapping<ComponentExchange> mapping) {
        if (mapping.getCapellaFeature() == ModellingcorePackage.Literals.MODEL_ELEMENT__ID) {
            return mapping;
        }
        return new FeatureMapping<>(mapping.getCapellaFeature(), mapping.getSysmlFeature(), mapping.getCreatedConcepts(), (source, context) -> {
            if (!Delegations.isDelegation(source)) {
                mapping.transform(source, context);
            }
        });
    }

    /** A binding neither realizes nor is realized. */
    private static void mapRealizations(ComponentExchange source, TransformationContext context) {
        var realizations = source.getOwnedComponentExchangeRealizations().stream()
                .collect(Collectors.partitioningBy(realization -> Delegations.isDelegation(source)
                        || realization.getTargetElement() instanceof ComponentExchange realized && Delegations.isDelegation(realized)));
        realizations.get(true).forEach(context.traceability()::skip);
        MapperUtils.mapRealizationLinks(realizations.get(false), context.traceability());
    }

    private static void mapReferences(ComponentExchange source, Collection<? extends EObject> values, String name, EClass type, TransformationContext context) {
        var targets = new ArrayList<Feature>();
        values.stream().distinct().forEach(value -> {
            var target = context.traceability().lookupTarget(value).filter(type::isInstance);
            if (target.isPresent()) {
                targets.add((Feature) target.get());
            } else {
                context.diagnostics().addError(source, "Unable to map " + name + " reference: " + EObjectUtils.describe(value));
            }
        });
        UPDATE_SERVICE.setFeatureReferenceValues(MapperUtils.require(context.traceability(), source, InterfaceUsage.class),
                ArcadiaNames.COMPONENT_EXCHANGE, name, targets, type);
    }

    @Override
    public Set<String> getIgnoredFeatures() {
        return FeatureMappingCatalog.ARCADIA_ELEMENT_IGNORED_FEATURES;
    }
}
