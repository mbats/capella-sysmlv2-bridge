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
package org.obeonetwork.capella.sysmlv2.transformer.transformation;

import org.obeonetwork.capella.sysmlv2.transformer.arcadia.ArcadiaModelStructure;
import org.obeonetwork.capella.sysmlv2.transformer.diagnostic.DiagnosticsCollector;

/**
 * Services shared by mappers during one transformation.
 *
 * @author Raphaël Pagé
 */
public final class TransformationContext {
    private final Traceability traceability = new Traceability();

    private final DiagnosticsCollector diagnostics = new DiagnosticsCollector();

    private final ArcadiaModelStructure modelStructure;

    private final boolean keepNames;

    /**
     * Creates a context for a model structure, where the elements whose name is not unique are renamed.
     *
     * @param modelStructure
     *            generated Arcadia structure shared by the mappers
     */
    public TransformationContext(ArcadiaModelStructure modelStructure) {
        this(modelStructure, false);
    }

    /**
     * Creates a context for a model structure.
     *
     * @param modelStructure
     *            generated Arcadia structure shared by the mappers
     * @param keepNames
     *            whether the Capella names are kept even when they are not unique
     */
    public TransformationContext(ArcadiaModelStructure modelStructure, boolean keepNames) {
        this.modelStructure = java.util.Objects.requireNonNull(modelStructure, "modelStructure must not be null");
        this.keepNames = keepNames;
    }

    /**
     * Returns the source-to-target correspondences.
     *
     * @return traceability for this transformation
     */
    public Traceability traceability() {
        return traceability;
    }

    /**
     * Returns the diagnostics collected during this transformation.
     *
     * @return diagnostics service
     */
    public DiagnosticsCollector diagnostics() {
        return diagnostics;
    }

    /**
     * Returns the generated Arcadia model structure.
     *
     * @return model structure
     */
    public ArcadiaModelStructure modelStructure() {
        return modelStructure;
    }

    /**
     * Returns whether the Capella names are kept even when they are not unique.
     *
     * @return {@code true} to keep the names, {@code false} to rename the elements
     */
    public boolean keepNames() {
        return keepNames;
    }
}
