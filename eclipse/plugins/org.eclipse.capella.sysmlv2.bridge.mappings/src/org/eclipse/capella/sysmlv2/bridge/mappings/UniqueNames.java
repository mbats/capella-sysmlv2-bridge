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
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.syson.sysml.BindingConnectorAsUsage;
import org.eclipse.syson.sysml.Element;
import org.obeonetwork.capella.sysmlv2.transformer.transformation.TransformationContext;
import org.polarsys.capella.core.data.capellacore.NamedElement;
import org.polarsys.capella.core.data.capellacore.Structure;
import org.polarsys.capella.core.data.cs.Component;
import org.polarsys.capella.core.data.fa.AbstractFunction;
import org.polarsys.capella.core.data.fa.ComponentExchange;
import org.polarsys.capella.core.data.fa.FunctionPort;
import org.polarsys.capella.core.data.fa.FunctionalChain;
import org.polarsys.capella.core.data.fa.FunctionalExchange;
import org.polarsys.capella.core.data.information.Port;

/**
 * Computes the names of the elements whose Capella name is not unique, which SysML does not accept. The first element
 * keeps its name, the next ones are suffixed with " (2)", " (3)"... in the order of the model. The functions without
 * name have a generated one.
 *
 * The names are compared in the SysML owner, which can be different from the Capella one: an exchange is written in the
 * common ancestor of its ports. So the names can only be computed when all the elements are created.
 */
public final class UniqueNames {

    private UniqueNames() {
        // utility class
    }

    /**
     * Writes the name of an element, made unique among its siblings, and reports the name conflicts.
     *
     * @param source
     *            Capella element
     * @param context
     *            transformation context
     */
    @Rule({ "MIG-4", "MIG-5", "MIG-9", "MIG-53" })
    public static void map(NamedElement source, TransformationContext context) {
        var name = source.getName();
        var homonyms = homonyms(source, context);
        var position = homonyms.indexOf(source);
        var uniqueName = of(source, context);
        MapperUtils.require(context.traceability(), source, Element.class).setDeclaredName(uniqueName);
        if (isUnnamedFunction(source)) {
            context.diagnostics().addWarning(source, "Function without name (I_10): it is named '" + uniqueName + "'");
        }
        if (position > 0) {
            var isCapellaError = homonyms.subList(0, position).stream().anyMatch(homonym -> isCapellaError(homonym, source));
            context.diagnostics().addWarning(source, (isCapellaError ? "Name conflict (I_19): '" : "Name conflict: '") + name
                    + (context.keepNames() ? "' is kept" : "' is renamed '" + uniqueName + "'"));
        }
    }

    /**
     * Returns the name to write for an element, made unique among its siblings unless the Capella names are kept.
     *
     * @param source
     *            Capella element
     * @param context
     *            transformation context
     * @return the name to write
     */
    public static String of(NamedElement source, TransformationContext context) {
        if (isUnnamedFunction(source)) {
            return generatedName(source, context);
        }
        var homonyms = homonyms(source, context);
        if (homonyms.size() < 2 || context.keepNames()) {
            return source.getName();
        }
        var otherNames = siblings(source, context).map(sibling -> name(sibling, context));
        return of(Stream.concat(homonyms.stream().map(homonym -> source.getName()), otherNames).toList()).get(homonyms.indexOf(source));
    }

    /** The exchanges, the ports, the allocations and the chains need a name to refer to the function, even when the names are kept. */
    @Rule("MIG-8")
    private static String generatedName(NamedElement source, TransformationContext context) {
        var names = siblings(source, context).map(sibling -> name(sibling, context)).collect(Collectors.toSet());
        var position = siblings(source, context)
                .flatMap(sibling -> context.traceability().lookupSource(sibling).stream())
                .filter(UniqueNames::isUnnamedFunction)
                .sorted(Comparator.comparing(UniqueNames::position, UniqueNames::compare))
                .toList()
                .indexOf(source);
        return IntStream.iterate(1, index -> index + 1)
                .mapToObj(index -> "Function " + index)
                .filter(name -> !names.contains(name))
                .skip(position)
                .findFirst()
                .orElseThrow();
    }

    private static boolean isUnnamedFunction(EObject source) {
        return source instanceof AbstractFunction function && (function.getName() == null || function.getName().isBlank());
    }

    /** Returns the element and its siblings with the same name, the one that keeps its name first. */
    private static List<EObject> homonyms(NamedElement source, TransformationContext context) {
        var name = source.getName();
        if (name == null || name.isBlank()) {
            return List.of(source);
        }
        return siblings(source, context)
                .filter(sibling -> name.equals(name(sibling, context)))
                .map(sibling -> context.traceability().lookupSource(sibling).orElse(sibling))
                .sorted(Comparator.comparingInt(UniqueNames::rank).thenComparing(UniqueNames::position, UniqueNames::compare))
                .toList();
    }

    private static Stream<Element> siblings(NamedElement source, TransformationContext context) {
        var target = MapperUtils.require(context.traceability(), source, Element.class);
        return target.getOwner() == null ? Stream.of(target) : target.getOwner().getOwnedElement().stream();
    }

    /** The targets do not have their final name yet, except the ones that do not come from the Capella model. */
    private static String name(Element target, TransformationContext context) {
        if (target instanceof BindingConnectorAsUsage) {
            return null;
        }
        var source = context.traceability().lookupSource(target)
                .filter(element -> !(element instanceof Structure structure && MapperUtils.isArchitecturePackage(structure)))
                .filter(NamedElement.class::isInstance)
                .map(NamedElement.class::cast);
        // An element without name has none, whatever its target is named for now.
        return source.isPresent() ? source.get().getName() : target.getDeclaredName();
    }

    /** The elements with the lowest rank keep their name. */
    @Rule("MIG-9")
    private static int rank(EObject element) {
        return switch (element) {
            case Element generated -> 0;
            case Structure structure -> 0;
            case Port port -> 2;
            case FunctionalExchange exchange -> 3;
            case ComponentExchange exchange -> 3;
            case FunctionalChain chain -> 3;
            default -> 1;
        };
    }

    /** Returns the position of an element in each of its ancestors, from the root of the model. */
    private static List<Integer> position(EObject element) {
        var position = new ArrayList<Integer>();
        for (var current = element; current.eContainer() != null; current = current.eContainer()) {
            position.addFirst(current.eContainer().eContents().indexOf(current));
        }
        return position;
    }

    private static int compare(List<Integer> left, List<Integer> right) {
        for (int index = 0; index < Math.min(left.size(), right.size()); index++) {
            if (!Objects.equals(left.get(index), right.get(index))) {
                return left.get(index) - right.get(index);
            }
        }
        return left.size() - right.size();
    }

    /** Capella only reports the functions, components and function ports of the same kind. */
    private static boolean isCapellaError(EObject left, NamedElement right) {
        return left.eClass() == right.eClass() && left.eContainer() == right.eContainer()
                && (right instanceof AbstractFunction || right instanceof Component || right instanceof FunctionPort);
    }

    /**
     * Names a port that does not exist in Capella: "CP 1", "CP 2"... The service of Capella for SysON also gives a name,
     * but the other elements do not have their final name yet.
     *
     * @param owner
     *            Capella owner of the port
     * @param port
     *            generated port
     * @param prefix
     *            prefix of the names that Capella gives to this kind of port
     * @param context
     *            transformation context
     */
    public static void nameGeneratedPort(NamedElement owner, Element port, String prefix, TransformationContext context) {
        var capellaNames = owner.eContents().stream()
                .filter(NamedElement.class::isInstance)
                .map(element -> ((NamedElement) element).getName());
        var generatedNames = port.getOwner().getOwnedElement().stream()
                .filter(element -> element != port && context.traceability().lookupSource(element).isEmpty())
                .map(Element::getDeclaredName);
        var names = Stream.concat(capellaNames, generatedNames).collect(Collectors.toSet());
        port.setDeclaredName(IntStream.iterate(1, index -> index + 1)
                .mapToObj(index -> prefix + " " + index)
                .filter(name -> !names.contains(name))
                .findFirst()
                .orElseThrow());
    }

    /**
     * Makes the names of a list unique.
     *
     * @param names
     *            names, in the order of the model
     * @return the unique names, in the same order
     */
    public static List<String> of(List<String> names) {
        var taken = new HashSet<>(names);
        var kept = new HashSet<String>();
        var uniqueNames = new ArrayList<String>();
        for (var name : names) {
            var uniqueName = name;
            if (!kept.add(name) && name != null && !name.isBlank()) {
                for (int index = 2; !taken.add(uniqueName); index++) {
                    uniqueName = name + " (" + index + ")";
                }
            }
            uniqueNames.add(uniqueName);
        }
        return uniqueNames;
    }
}
