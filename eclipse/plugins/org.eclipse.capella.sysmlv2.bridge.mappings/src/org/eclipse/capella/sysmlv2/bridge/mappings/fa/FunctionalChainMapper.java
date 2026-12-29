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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.capella.model.transverse.services.CommonCreationService;
import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.sysmlv2.bridge.mappings.ArcadiaNames;
import org.eclipse.capella.sysmlv2.bridge.mappings.FeatureMappingCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.MapperUtils;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.ActionUsage;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.FlowUsage;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.DocumentingMapping;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.ElementMapper;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.FeatureMapping;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.core.data.fa.AbstractFunction;
import org.polarsys.capella.core.data.fa.FaPackage;
import org.polarsys.capella.core.data.fa.FunctionalChain;
import org.polarsys.capella.core.data.fa.FunctionalChainInvolvement;
import org.polarsys.capella.core.data.fa.FunctionalChainInvolvementFunction;
import org.polarsys.capella.core.data.fa.FunctionalChainInvolvementLink;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.interaction.AbstractCapability;

/**
 * Maps functional chain and operational process membership without control flow.
 *
 * @author Raphaël Pagé
 */
public final class FunctionalChainMapper extends ElementMapper<FunctionalChain, ActionUsage> {
    private static final CommonCreationService CREATION_SERVICE = new CommonCreationService();

    private static final CommonQueryService QUERY_SERVICE = new CommonQueryService();

    public FunctionalChainMapper() {
        super(FunctionalChain.class, ArcadiaNames.FUNCTIONAL_CHAIN);
    }

    @Override
    public List<EObject> getCreationDependencies(FunctionalChain source) {
        var exchanges = involvedExchanges(source);
        if (exchanges.isEmpty()) {
            return container(source).stream().toList();
        }
        return new ArrayList<>(exchanges);
    }

    @Override
    protected ActionUsage createTarget(FunctionalChain source, TransformationContext context) {
        var traceability = context.traceability();
        var involvedExchanges = involvedExchanges(source);
        if (involvedExchanges.isEmpty()) {
            return createChainWithoutExchange(source, context);
        }
        List<Object> exchanges = involvedExchanges.stream()
                .map(exchange -> (Object) MapperUtils.require(traceability, exchange, FlowUsage.class))
                .toList();
        // The service derives containment from the exchanges and ignores its container argument.
        var target = CREATION_SERVICE.createFunctionalChain((FlowUsage) exchanges.getFirst(), exchanges);
        if (target != null) {
            source.getOwnedFunctionalChainInvolvements().stream()
                    .filter(FunctionalChainInvolvementLink.class::isInstance)
                    .filter(involvement -> involvedExchanges.contains(involvement.getInvolved()))
                    .forEach(traceability::markMapped);
        }
        return target;
    }

    /** Capella saves such chains. Without exchange, the service creates the chain in the given container. */
    @Rule("MIG-52")
    private static ActionUsage createChainWithoutExchange(FunctionalChain source, TransformationContext context) {
        var container = container(source);
        if (container.isEmpty()) {
            context.traceability().skip(source);
            source.getOwnedFunctionalChainRealizations().forEach(context.traceability()::skip);
            context.diagnostics().addWarning(source, "Skipping functional chain with no involved functional exchanges and no container");
            return null;
        }
        context.diagnostics().addWarning(source, "Functional chain with no involved functional exchanges: it is migrated with its functions only");
        return CREATION_SERVICE.createFunctionalChain(MapperUtils.require(context.traceability(), container.get(), Element.class), List.of());
    }

    /** The functions of a chain come with its exchanges, except when it has none. */
    @Rule("MIG-52")
    private static void mapFunctionsWithoutExchange(FunctionalChain source, TransformationContext context) {
        if (!involvedExchanges(source).isEmpty()) {
            return;
        }
        var traceability = context.traceability();
        var target = MapperUtils.require(traceability, source, ActionUsage.class);
        source.getOwnedFunctionalChainInvolvements().stream()
                .filter(FunctionalChainInvolvementFunction.class::isInstance)
                .filter(involvement -> involvement.getInvolved() != null)
                .forEach(involvement -> traceability.lookupTarget(involvement.getInvolved())
                        .filter(ActionUsage.class::isInstance)
                        .map(ActionUsage.class::cast)
                        .ifPresent(function -> {
                            if (!QUERY_SERVICE.getInvolvedFunctions(target).contains(function)) {
                                CREATION_SERVICE.createFunctionalChainInvolvementFunction(target, function);
                            }
                            traceability.markMapped(involvement);
                        }));
    }

    private static Optional<EObject> container(FunctionalChain source) {
        return Optional.ofNullable(source.eContainer())
                .filter(container -> container instanceof AbstractFunction || container instanceof AbstractCapability);
    }

    private static Set<FunctionalExchange> involvedExchanges(FunctionalChain source) {
        // CREATION_SERVICE#createFunctionalChain maps the elements of the functional chain to
        // involved functional exchanges, hence this filter
        return source.getOwnedFunctionalChainInvolvements().stream()
                .map(FunctionalChainInvolvement::getInvolved)
                .filter(FunctionalExchange.class::isInstance)
                .map(FunctionalExchange.class::cast)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    public List<FeatureMapping<FunctionalChain>> getFeatureMappings() {
        var mappings = new ArrayList<FeatureMapping<FunctionalChain>>(FeatureMappingCatalog.getArcadiaElementMappings());
        mappings.add(FeatureMapping.forReferencedElements(FaPackage.Literals.FUNCTIONAL_CHAIN__OWNED_FUNCTIONAL_CHAIN_INVOLVEMENTS,
                FaPackage.Literals.FUNCTIONAL_CHAIN_INVOLVEMENT_LINK, ArcadiaNames.FUNCTIONAL_CHAIN_INVOLVED_FUNCTIONAL_EXCHANGES,
                // Exchange involvements are mapped during target creation.
                FunctionalChainMapper::mapFunctionsWithoutExchange));
        mappings.add(new FeatureMapping<>(FaPackage.Literals.FUNCTIONAL_CHAIN__OWNED_FUNCTIONAL_CHAIN_REALIZATIONS,
                ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZED, ARCADIA_PREFIX + ARCADIA_REALIZATION,
                (source, context) -> MapperUtils.mapRealizationLinks(source.getOwnedFunctionalChainRealizations(), context.traceability())));
        mappings.add(new DocumentingMapping<>(FaPackage.Literals.FUNCTIONAL_CHAIN__REALIZED_FUNCTIONAL_CHAINS, ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZED));
        mappings.add(new DocumentingMapping<>(FaPackage.Literals.FUNCTIONAL_CHAIN__REALIZING_FUNCTIONAL_CHAINS, ARCADIA_PREFIX + ARCADIA_REALIZATION + PATH_SEPARATOR + ARCADIA_REALIZING));
        return mappings;
    }

    @Override
    public Set<String> getIgnoredFeatures() {
        var ignored = new HashSet<>(FeatureMappingCatalog.ARCADIA_ELEMENT_IGNORED_FEATURES);
        ignored.addAll(List.of(
                FaPackage.Literals.FUNCTIONAL_CHAIN__PRE_CONDITION.getName(),
                FaPackage.Literals.FUNCTIONAL_CHAIN__POST_CONDITION.getName()));
        return Set.copyOf(ignored);
    }
}
