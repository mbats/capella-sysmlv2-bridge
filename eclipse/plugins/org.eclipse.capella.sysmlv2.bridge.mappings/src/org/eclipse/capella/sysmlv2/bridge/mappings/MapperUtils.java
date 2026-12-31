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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.eclipse.capella.model.transverse.services.CommonCreationService;
import org.eclipse.capella.model.transverse.services.CommonMoveService;
import org.eclipse.capella.model.transverse.services.CommonUpdateService;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.ActionUsage;
import org.eclipse.syson.sysml.Element;
import org.eclipse.syson.sysml.Package;
import org.eclipse.syson.sysml.PartUsage;
import org.eclipse.syson.sysml.PerformActionUsage;
import org.eclipse.syson.sysml.Usage;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.EObjectUtils;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.Traceability;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.common.data.modellingcore.AbstractTrace;
import org.polarsys.capella.core.data.capellacore.Structure;
import org.polarsys.capella.core.data.cs.BlockArchitecture;
import org.polarsys.capella.core.data.cs.Component;
import org.polarsys.capella.core.data.cs.ComponentArchitecture;
import org.polarsys.capella.core.data.cs.ComponentPkg;
import org.polarsys.capella.core.data.fa.AbstractFunction;
import org.polarsys.capella.core.data.fa.FunctionPkg;
import org.polarsys.capella.core.data.information.Port;

/**
 * Utility class centralizing methods used by mappers.
 *
 * @author Raphaël Pagé
 */
public class MapperUtils {
    private static final CommonUpdateService COMMON_UPDATE_SERVICE = new CommonUpdateService();

    private static final CommonMoveService COMMON_MOVE_SERVICE = new CommonMoveService();

    private static final CommonCreationService COMMON_CREATION_SERVICE = new CommonCreationService();

    private MapperUtils() {
        // utility class
    }

    /**
     * Maps owned function allocations to SysML perform actions and records their outcomes.
     * 
     * @param source
     *            Capella element owning the allocations
     * @param target
     *            The transformed source
     * @param context
     *            transformation context
     */
    @Rule("COMP-08")
    public static void addFunctionAllocation(Component source, Usage target, TransformationContext context) {
        var traceability = context.traceability();
        var performedFunctions = new ArrayList<AbstractFunction>();
        source.getOwnedFunctionalAllocation().forEach(allocation -> {
            var resolvedFunction = Optional.ofNullable(allocation.getTargetElement())
                    .filter(function -> !function.eIsProxy());
            if (resolvedFunction.filter(traceability::isSkipped).isPresent()) {
                traceability.skip(allocation);
                return;
            }
            resolvedFunction.flatMap(traceability::lookupTarget)
                    .filter(ActionUsage.class::isInstance)
                    .map(ActionUsage.class::cast)
                    .ifPresentOrElse(action -> {
                        COMMON_UPDATE_SERVICE.setPerformAction(target, action);
                        performedFunctions.add((AbstractFunction) resolvedFunction.get());
                        renameLastPerform(source, target, performedFunctions, context);
                        traceability.markMapped(allocation);
                    }, () -> traceability.unregister(allocation));
        });
    }

    /** A perform without name takes the name of its function: the next functions with the same name need another one. */
    @Rule({ "MIG-53", "MIG-94" })
    private static void renameLastPerform(Component source, Usage target, List<AbstractFunction> performedFunctions, TransformationContext context) {
        var names = performedFunctions.stream().map(function -> UniqueNames.of(function, context)).toList();
        var name = UniqueNames.of(names).getLast();
        if (!Objects.equals(name, names.getLast()) && context.keepNames()) {
            context.diagnostics().addWarning(source, "Name conflict: several allocated functions are named '" + names.getLast() + "'");
        } else if (!Objects.equals(name, names.getLast())) {
            target.getOwnedElement().stream()
                    .filter(PerformActionUsage.class::isInstance)
                    .reduce((first, second) -> second)
                    .ifPresent(perform -> perform.setDeclaredName(name));
            context.diagnostics().addWarning(source, "Several allocated functions are named '" + names.getLast() + "': the allocation of "
                    + EObjectUtils.describe(performedFunctions.getLast()) + " is named '" + name + "'");
        }
    }

    /**
     * Reports the realizations of a port, which are not written: the Arcadia library does not cover them yet (OP-PORT-REAL).
     *
     * @param source
     *            port that can realize other ports
     * @param context
     *            transformation context
     */
    @Rule("MIG-54")
    public static void reportPortRealizations(Port source, TransformationContext context) {
        var realized = source.getOwnedPortRealizations().stream()
                .map(AbstractTrace::getTargetElement)
                .filter(Objects::nonNull)
                .map(EObjectUtils::describe)
                .toList();
        if (!realized.isEmpty()) {
            context.diagnostics().addWarning(source, "Realization of a port: it is not written. Realized: " + String.join(", ", realized));
        }
    }

    /**
     * Maps Capella realization traces using the service that maintains both realization directions. The source of a Capella
     * trace is the realizing element, whereas the source of the allocation is the realized one: the service swaps the ends.
     *
     * @param realizations
     *            realization traces to map
     * @param traceability
     *            source-to-target correspondences
     */
    @Rule({ "MIG-72", "REAL-01" })
    public static void mapRealizationLinks(Collection<? extends AbstractTrace> realizations, Traceability traceability) {
        realizations.forEach(realization -> {
            var sourceElement = realization.getSourceElement();
            var targetElement = realization.getTargetElement();
            if (sourceElement == null || targetElement == null || sourceElement.eIsProxy() || targetElement.eIsProxy()) {
                traceability.unregister(realization);
                return;
            }
            if (traceability.isSkipped(sourceElement) || traceability.isSkipped(targetElement)) {
                traceability.skip(realization);
                return;
            }
            var source = traceability.lookupTarget(sourceElement).filter(Usage.class::isInstance).map(Usage.class::cast);
            var target = traceability.lookupTarget(targetElement).filter(Usage.class::isInstance);
            if (source.isPresent() && target.isPresent()) {
                COMMON_UPDATE_SERVICE.setRealized(source.get(), target.get());
                traceability.markMapped(realization);
            } else {
                traceability.unregister(realization);
            }
        });
    }

    /**
     * Utility method used to find and cast the equivalent of an already transformed element.
     * 
     * @param <T>
     *            The expected type of the already mapped element
     * @param context
     *            The context of the transformation
     * @param source
     *            The element whose equivalent we are trying to find
     * @param expectedType
     *            The expected type of the already mapped element
     * @return The equivalent of an element
     */
    public static <T extends EObject> T require(Traceability traceability, EObject source, Class<T> expectedType) {
        var target = traceability.lookupTarget(source)
                .orElseThrow(() -> new IllegalStateException(
                        "No mapped target for " + source.eClass().getName() + " " + EObjectUtils.describe(source)));

        if (!expectedType.isInstance(target)) {
            throw new IllegalStateException(
                    "Expected target " + expectedType.getSimpleName() + " for "
                            + source.eClass().getName() + " but was "
                            + target.eClass().getName() + " (source: " + EObjectUtils.describe(source) + ")");
        }
        return expectedType.cast(target);
    }

    /** Selects the nearest compatible source ancestor without crossing a perspective boundary. */
    public static Optional<EObject> creationParent(EObject source, Class<? extends EObject> type) {
        return Stream.iterate(source.eContainer(), Objects::nonNull, EObject::eContainer)
                .takeWhile(parent -> !(parent instanceof BlockArchitecture))
                .filter(type::isInstance)
                .findFirst();
    }

    /** Returns the elements to create before a component: the component and the package that contain it. */
    public static List<EObject> componentDependencies(Component source, Class<? extends Component> type) {
        return Stream.concat(creationParent(source, type).stream(), targetPackage(source).stream()).toList();
    }

    /**
     * Moves a component to its package. The creation services of Capella for SysON do not accept a package as a parent.
     *
     * @param source
     *            Capella component
     * @param target
     *            created component
     * @param traceability
     *            source-to-target correspondences
     * @return the created component
     */
    @Rule("PKG-05")
    public static PartUsage moveToPackage(Component source, PartUsage target, Traceability traceability) {
        targetPackage(source).ifPresent(pkg -> move(target, require(traceability, pkg, Package.class)));
        return target;
    }

    private static void move(Element target, Package pkg) {
        var status = COMMON_MOVE_SERVICE.moveSemanticElement(target, pkg);
        if (!status.isSuccess()) {
            throw new IllegalStateException("Unable to move the element to its package: " + status.message());
        }
    }

    /** Returns the package to which the component must be moved. In the package of the architecture, it is only needed for the components beside the root. */
    private static Optional<ComponentPkg> targetPackage(Component source) {
        return Optional.ofNullable(source.eContainer())
                .filter(ComponentPkg.class::isInstance)
                .map(ComponentPkg.class::cast)
                .filter(pkg -> pkg.eContainer() instanceof ComponentArchitecture && !source.isActor() && !isArchitectureRootComponent(source)
                        || pkg.eContainer() != null && !isArchitecturePackage(pkg));
    }

    /**
     * Creates a function in the function or in the package that contains it.
     *
     * @param source
     *            Capella function, which is not the root of its architecture
     * @param rootFunction
     *            root function of the perspective, used when the function has no container
     * @param traceability
     *            source-to-target correspondences
     * @return the created function
     */
    @Rule("PKG-01")
    public static ActionUsage createFunction(AbstractFunction source, ActionUsage rootFunction, Traceability traceability) {
        var parent = functionParent(source).map(container -> require(traceability, container, Element.class)).orElse(rootFunction);
        var target = COMMON_CREATION_SERVICE.createFunction(parent);
        // Capella for SysON creates in the root function the functions that are asked for in the Functions package.
        if (parent instanceof Package pkg && target.getOwner() != pkg) {
            move(target, pkg);
        }
        return target;
    }

    /** Returns the function or the package that contains the function. */
    public static Optional<EObject> functionParent(AbstractFunction source) {
        return Optional.ofNullable(source.eContainer())
                .filter(parent -> parent instanceof AbstractFunction || parent instanceof FunctionPkg pkg && pkg.eContainer() != null);
    }

    /** Returns whether the package is the one owned by an architecture. */
    public static boolean isArchitecturePackage(Structure source) {
        return source.eContainer() instanceof BlockArchitecture;
    }

    /**
     * Returns whether the component is the root of an architecture: the first non-actor component of its package.
     *
     * @param source
     *            component to inspect
     * @return {@code true} when the component is an architecture root
     */
    public static boolean isArchitectureRootComponent(Component source) {
        var packageContainer = source.eContainer();
        return !source.isActor() && packageContainer instanceof ComponentPkg componentPkg
                && componentPkg.eContainer() instanceof ComponentArchitecture
                && isFirst(source, componentPkg.eContents().stream()
                        .filter(element -> element instanceof Component component && !component.isActor()));
    }

    /**
     * Returns whether the function is the root of an architecture: the first function of its package.
     * It is mapped to the root function of the default structure, which takes its Capella name.
     *
     * @param source
     *            function to inspect
     * @return {@code true} when the function is an architecture root
     */
    @Rule("MIG-2")
    public static boolean isArchitectureRootFunction(AbstractFunction source) {
        var packageContainer = source.eContainer();
        return packageContainer instanceof FunctionPkg functionPkg
                && functionPkg.eContainer() instanceof BlockArchitecture
                && isFirst(source, functionPkg.eContents().stream().filter(AbstractFunction.class::isInstance));
    }

    private static boolean isFirst(EObject source, Stream<EObject> elements) {
        return elements.findFirst().filter(first -> first == source).isPresent();
    }
}
