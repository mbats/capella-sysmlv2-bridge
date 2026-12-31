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
package org.eclipse.capella.sysmlv2.bridge.mappings.pa;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.capella.model.transverse.services.ArcadiaLibraryServices;
import org.eclipse.capella.model.transverse.services.CommonCreationService;
import org.eclipse.capella.sysmlv2.bridge.mappings.ArcadiaNames;
import org.eclipse.capella.sysmlv2.bridge.mappings.FeatureMappingCatalog;
import org.eclipse.capella.sysmlv2.bridge.mappings.MapperUtils;
import org.eclipse.capella.sysmlv2.bridge.mappings.Rule;
import org.eclipse.capella.sysmlv2.bridge.mappings.SysmlNames;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.PartUsage;
import org.eclipse.syson.sysml.SysmlPackage;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.ElementMapper;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.FeatureMapping;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.core.data.pa.PaPackage;
import org.polarsys.capella.core.data.pa.PhysicalComponent;
import org.polarsys.capella.core.data.pa.PhysicalComponentNature;

/**
 * Maps {@link PhysicalComponent} to {@link PartUsage}.
 *
 * @author Raphaël Pagé
 */
public final class PhysicalComponentMapper extends ElementMapper<PhysicalComponent, PartUsage> {

    private static final CommonCreationService COMMON_CREATION_SERVICE = new CommonCreationService();

    private static final ArcadiaLibraryServices ARCADIA_LIBRARY_SERVICES = new ArcadiaLibraryServices();

    public PhysicalComponentMapper() {
        super(PhysicalComponent.class, ArcadiaNames.COMPONENT);
    }

    @Override
    public List<FeatureMapping<PhysicalComponent>> getFeatureMappings() {
        List<FeatureMapping<PhysicalComponent>> arcadiaElementMappings = FeatureMappingCatalog.getArcadiaElementMappings();
        List<FeatureMapping<PhysicalComponent>> componentMappings = FeatureMappingCatalog.getComponentMappings();

        // Last on purpose: the services of Capella for SysON only accept the exact type Component as a parent or to set realizations.
        var nature = new FeatureMapping<PhysicalComponent>(PaPackage.Literals.PHYSICAL_COMPONENT__NATURE, SysmlNames.FEATURE_TYPE,
                Set.of(ArcadiaNames.NODE_COMPONENT, ArcadiaNames.BEHAVIOR_COMPONENT), PhysicalComponentMapper::mapNature);

        return Stream.concat(Stream.concat(arcadiaElementMappings.stream(), componentMappings.stream()), Stream.of(nature)).toList();
    }

    @Override
    public List<EObject> getCreationDependencies(PhysicalComponent source) {
        if (MapperUtils.isArchitectureRootComponent(source)) {
            return List.of();
        }
        return MapperUtils.componentDependencies(source, PhysicalComponent.class);
    }

    @Rule({ "COMP-01", "COMP-09", "STRUCT-12", "NODE-03" })
    @Override
    protected PartUsage createTarget(PhysicalComponent source, TransformationContext context) {
        if (MapperUtils.isArchitectureRootComponent(source)) {
            return context.modelStructure().physicalArchitecture().systemPart().orElseThrow();
        }

        var sourceParent = MapperUtils.creationParent(source, PhysicalComponent.class);
        Element parent;
        if (sourceParent.isPresent()) {
            parent = MapperUtils.require(context.traceability(), sourceParent.get(), PartUsage.class);
        } else if (source.isActor()) {
            parent = context.modelStructure().physicalArchitecture().structurePackage();
        } else {
            parent = context.modelStructure().physicalArchitecture().systemPart().orElseThrow();
        }

        var target = source.isActor() ? COMMON_CREATION_SERVICE.createActor(parent) : COMMON_CREATION_SERVICE.createComponent(parent);
        return MapperUtils.moveToPackage(source, target, context.traceability());
    }

    /** Types the component by its nature. The root component has none and stays a plain component. */
    @Rule({ "COMP-04", "NODE-01", "NODE-02", "MIG-7" })
    private static void mapNature(PhysicalComponent source, TransformationContext context) {
        if (MapperUtils.isArchitectureRootComponent(source)) {
            return;
        }
        var node = switch (source.getNature()) {
            case NODE -> true;
            case BEHAVIOR -> false;
            case UNSET -> source.isActor()
                    || source.getOwnedPhysicalComponents().stream().anyMatch(child -> child.getNature() == PhysicalComponentNature.NODE);
        };
        ARCADIA_LIBRARY_SERVICES.typeWithLibrary(MapperUtils.require(context.traceability(), source, PartUsage.class),
                node ? ArcadiaNames.NODE_COMPONENT : ArcadiaNames.BEHAVIOR_COMPONENT, SysmlPackage.eINSTANCE.getPartDefinition());
    }

    @Rule("COMP-05")
    @Override
    public Set<String> getIgnoredFeatures() {
        return Stream.of(
                FeatureMappingCatalog.ARCADIA_ELEMENT_IGNORED_FEATURES,
                FeatureMappingCatalog.GENERALIZABLE_ELEMENT_IGNORE_FEATURE,
                List.of(PaPackage.Literals.PHYSICAL_COMPONENT__KIND.getName()))
                .flatMap(Collection::stream)
                .collect(Collectors.toSet());
    }
}
