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
import org.obeonetwork.capella.sysmlv2.transformer.mapping.ElementMapper;
import org.obeonetwork.capella.sysmlv2.transformer.mapping.FeatureMapping;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.common.data.modellingcore.ModellingcorePackage;
import org.polarsys.capella.core.data.capellacore.Structure;

/**
 * Maps the packages of functions or of components of one perspective to {@link Package}. The package owned by the
 * architecture is the Functions or Structure package of the default structure.
 *
 * @param <S>
 *            the type of the packages
 */
public final class PackageMapper<S extends Structure> extends ElementMapper<S, Package> {

    private static final CommonCreationService COMMON_CREATION_SERVICE = new CommonCreationService();

    private final Function<ArcadiaModelStructure, Package> defaultPackage;

    public PackageMapper(Class<S> sourceClass, Function<ArcadiaModelStructure, Package> defaultPackage) {
        super(sourceClass, SysmlNames.PACKAGE);
        this.defaultPackage = defaultPackage;
    }

    @Override
    public List<FeatureMapping<S>> getFeatureMappings() {
        var name = new FeatureMapping<S>(ModellingcorePackage.Literals.ABSTRACT_NAMED_ELEMENT__NAME, SysmlNames.DECLARED_NAME, PackageMapper::mapName);
        return Stream.concat(Stream.of(name), FeatureMappingCatalog.<S> getArcadiaElementMetadataMappings().stream()).toList();
    }

    @Override
    public List<EObject> getCreationDependencies(S source) {
        if (MapperUtils.isArchitecturePackage(source)) {
            return List.of();
        }
        return List.of(source.eContainer());
    }

    @Rule({ "PKG-01", "PKG-05" })
    @Override
    protected Package createTarget(S source, TransformationContext context) {
        if (MapperUtils.isArchitecturePackage(source)) {
            return this.defaultPackage.apply(context.modelStructure());
        }
        return COMMON_CREATION_SERVICE.createPackage(MapperUtils.require(context.traceability(), source.eContainer(), Element.class));
    }

    /** The packages of the default structure keep their name. */
    private static void mapName(Structure source, TransformationContext context) {
        if (!MapperUtils.isArchitecturePackage(source)) {
            MapperUtils.require(context.traceability(), source, Package.class).setDeclaredName(source.getName());
        }
    }

    @Override
    public Set<String> getIgnoredFeatures() {
        return FeatureMappingCatalog.ARCADIA_ELEMENT_IGNORED_FEATURES;
    }
}
