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

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import org.eclipse.capella.model.transverse.services.CommonCreationService;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.Package;
import org.obeonetwork.capella.sysmlv2.transformer.arcadia.ArcadiaModelStructure;
import org.obeonetwork.capella.sysmlv2.transformer.arcadia.ArcadiaPerspectiveStructure;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.ElementMapper;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.FeatureMapping;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.common.data.modellingcore.ModellingcorePackage;
import org.polarsys.capella.core.data.cs.ComponentPkg;

/**
 * Maps the packages of components of one perspective to {@link Package}. The package owned by the architecture is the
 * Structure package of the default structure.
 *
 * @param <S>
 *            the type of the packages of components in the perspective
 */
public final class ComponentPkgMapper<S extends ComponentPkg> extends ElementMapper<S, Package> {

    private static final CommonCreationService COMMON_CREATION_SERVICE = new CommonCreationService();

    private final Function<ArcadiaModelStructure, ArcadiaPerspectiveStructure> perspective;

    public ComponentPkgMapper(Class<S> sourceClass, Function<ArcadiaModelStructure, ArcadiaPerspectiveStructure> perspective) {
        super(sourceClass, SysmlNames.PACKAGE);
        this.perspective = perspective;
    }

    @Override
    public List<FeatureMapping<S>> getFeatureMappings() {
        var name = new FeatureMapping<S>(ModellingcorePackage.Literals.ABSTRACT_NAMED_ELEMENT__NAME, SysmlNames.DECLARED_NAME, ComponentPkgMapper::mapName);
        return Stream.concat(Stream.of(name), FeatureMappingCatalog.<S> getArcadiaElementMetadataMappings().stream()).toList();
    }

    @Override
    public List<EObject> getCreationDependencies(S source) {
        if (MapperUtils.isArchitecturePackage(source)) {
            return List.of();
        }
        return List.of(source.eContainer());
    }

    @Rule("PKG-05")
    @Override
    protected Package createTarget(S source, TransformationContext context) {
        if (MapperUtils.isArchitecturePackage(source)) {
            return this.perspective.apply(context.modelStructure()).structurePackage();
        }
        return COMMON_CREATION_SERVICE.createPackage(MapperUtils.require(context.traceability(), source.eContainer(), Element.class));
    }

    /** The Structure package keeps its name, which is the one of the default structure. */
    private static void mapName(ComponentPkg source, TransformationContext context) {
        if (!MapperUtils.isArchitecturePackage(source)) {
            MapperUtils.require(context.traceability(), source, Package.class).setDeclaredName(source.getName());
        }
    }

    @Override
    public Set<String> getIgnoredFeatures() {
        return FeatureMappingCatalog.ARCADIA_ELEMENT_IGNORED_FEATURES;
    }
}
