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

import static org.eclipse.capella.model.transverse.services.CommonQueryService.MODELING_METADATA_STATUS_INFO;
import static org.eclipse.capella.model.transverse.services.CommonQueryService.STATUS;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.eclipse.capella.model.transverse.services.ArcadiaLibraryServices;
import org.eclipse.capella.model.transverse.services.CommonQueryService;
import org.eclipse.capella.model.transverse.services.CommonUpdateService;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.Feature;
import org.eclipse.syson.sysml.Package;
import org.eclipse.syson.sysml.SysmlFactory;
import org.eclipse.syson.sysml.SysmlPackage;
import org.eclipse.syson.sysml.metamodel.services.MetamodelMutationElementService;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.core.data.capellacore.CapellaElement;

/**
 * Maps the Capella progress statuses to the values of StatusKind.
 */
public final class ProgressStatuses {

    /** The names of the Capella statuses are written with spaces or with underscores, depending on the version of Capella. */
    @Rule({ "ELEM-07", "MIG-70" })
    private static final Map<String, String> STATUS_KINDS = Map.of(
            "DRAFT", "tbd",
            "TODO", "tbd",
            "TO BE REVIEWED", "tbr",
            "TO BE DISCUSSED", "tbc",
            "REWORK NECESSARY", "open",
            "UNDER REWORK", "open",
            "REVIEWED", "done",
            "REVIEWED OK", "done");

    private static final CommonQueryService QUERY_SERVICE = new CommonQueryService();

    private static final CommonUpdateService UPDATE_SERVICE = new CommonUpdateService();

    private static final ArcadiaLibraryServices LIBRARY_SERVICES = new ArcadiaLibraryServices();

    private static final MetamodelMutationElementService MUTATION_SERVICE = new MetamodelMutationElementService();

    private ProgressStatuses() {
        // utility class
    }

    /**
     * Writes the status of an element. A status that is not in the table is not written, but reported.
     *
     * @param source
     *            Capella element
     * @param context
     *            transformation context
     */
    public static void map(CapellaElement source, TransformationContext context) {
        if (source.getStatus() == null) {
            return;
        }
        var name = String.valueOf(source.getStatus().getName()).strip().replace('_', ' ').toUpperCase(Locale.ROOT);
        var status = STATUS_KINDS.get(name);
        if (status == null) {
            context.diagnostics().addWarning(source, "Unable to map custom progress status: " + EObjectUtils.describe(source.getStatus()));
        } else if (MapperUtils.require(context.traceability(), source, Element.class) instanceof Package target) {
            setPackageStatus(target, status);
        } else {
            UPDATE_SERVICE.setStatusKind(MapperUtils.require(context.traceability(), source, Feature.class), status);
        }
    }

    /** The service of Capella for SysON only accepts features. */
    @Rule("PKG-06")
    private static void setPackageStatus(Package target, String status) {
        QUERY_SERVICE.getStatusKindEnum(target).stream()
                .filter(kind -> status.equals(kind.getDeclaredName()))
                .findFirst()
                .ifPresent(kind -> {
                    var metadata = SysmlFactory.eINSTANCE.createMetadataUsage();
                    MUTATION_SERVICE.addChildInParent(target, metadata);
                    LIBRARY_SERVICES.typeWithLibrary(metadata, MODELING_METADATA_STATUS_INFO, SysmlPackage.eINSTANCE.getMetadataDefinition());
                    UPDATE_SERVICE.setFeatureReferenceValues(metadata, MODELING_METADATA_STATUS_INFO, STATUS, List.of(kind),
                            SysmlPackage.eINSTANCE.getAttributeUsage());
                });
    }
}
