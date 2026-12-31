# Rules

This is the list of the rules that the bridge must follow. To find a rule, search for its number, for example `COMP-08`: it is in this table, in the `@Rule` annotation of the code that implements it, and in the one of its tests.

| Status | Meaning |
|---|---|
| `covered` | Implemented and tested. |
| `gap` | Tested, but the bridge does not follow the rule yet. The description says what is missing. |
| `export` | Followed by the textual export of SysON, and tested. The bridge has nothing to do. |
| `todo` | Not tested yet. |

`RuleRegistryIT` checks that this table matches the code. See [Testing the Migration Rules](migration-tests.adoc) to add or implement a rule.

The choices that still have to be confirmed are listed in [To validate](to-validate.md).

## Waiting for SysON

These rules depend on a SysON issue. Check them again when the issue is closed.

- `STRUCT-13`: SysON does not resolve the `self` end of the default realizations ([syson#2722](https://github.com/eclipse-syson/syson/issues/2722)). Keep the realization written by the mapper until then, even if it is a duplicate.
- `COMP-08`: with a feature chain (`perform a.b`), SysON does not find the performed action ([syson#2541](https://github.com/eclipse-syson/syson/issues/2541)). The bridge refers to the function directly (`perform a::b`).
- `REAL-01`: the realizations are correct in the model, but SysON exports them as `connection` instead of `allocation` ([syson#2890](https://github.com/eclipse-syson/syson/issues/2890)).

## Mapping rules

They are described in the [mapping of the Arcadia library](https://github.com/eclipse-capella/arcadia-sysmlv2-lib/tree/87f1b4f/doc/mapping). Only the rules on components, on the orientation of their ports, on delegations, on function packages and on progress statuses are listed for now. No test checks that this list is complete: compare it with the mapping when the version of the library changes.

| Rule | Status | Description | Implementation | Test |
|---|---|---|---|---|
| CE-08 | gap | Delegations. One binding links the two ports, instead of one binding for each exchange item | [Delegations](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/Delegations.java) | [ComponentExchangeRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentExchangeRuleTest.java) |
| COMP-01 | covered | One component per Capella component, in every perspective | [EntityMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/oa/EntityMapper.java), [LogicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/la/LogicalComponentMapper.java), [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java), [SystemComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ctx/SystemComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-02 | covered | isActor | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-03 | covered | isHuman | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-04 | covered | Nature given by the type, see NODE-01 and NODE-02 | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-05 | covered | Kind is not translated | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-06 | covered | Abstract is not translated | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-07 | covered | Generalizations are not translated | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-08 | covered | Allocated functions | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-09 | covered | Sub-components | [EntityMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/oa/EntityMapper.java), [LogicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/la/LogicalComponentMapper.java), [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java), [SystemComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ctx/SystemComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| COMP-10 | covered | Roles are not translated | [EntityMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/oa/EntityMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| CP-02 | gap | Orientation of the component ports. It is written on the port, as in version 0.1.0 of the library, instead of on its features | [ComponentPortMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentPortMapper.java) | [ComponentPortRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentPortRuleTest.java) |
| NODE-01 | covered | Physical components of nature Node are node components | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| NODE-02 | covered | Physical components of nature Behavior are behavior components | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| NODE-03 | covered | The physical root stays a plain component | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| PKG-01 | covered | Function packages | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java), [PackageMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/PackageMapper.java) | [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| PKG-05 | covered | Component packages | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java), [PackageMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/PackageMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| PKG-06 | covered | Descriptions and progress statuses of packages | [ProgressStatuses](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ProgressStatuses.java) | [ProgressStatusMappingTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ProgressStatusMappingTest.java) |
| PKG-12 | covered | Interface packages owned by a component are not translated | [CapellaMapperCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/CapellaMapperCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| STRUCT-12 | covered | The root component is the system part of the default structure | [LogicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/la/LogicalComponentMapper.java), [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java), [SystemComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ctx/SystemComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| STRUCT-13 | gap | The realizations between the roots are written twice: by the default structure and by the mapper | - | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| REAL-01 | covered | Component realizations | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| REAL-05 | covered | Transition traces are not translated | [CapellaMapperCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/CapellaMapperCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| ELEM-02 | covered | Names are kept as they are | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| ELEM-07 | covered | Progress statuses | [ProgressStatuses](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ProgressStatuses.java) | [ProgressStatusMappingTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ProgressStatusMappingTest.java) |

## Migration rules

They are described in [Capella to SysML v2 migration rules](migration-rules.md).

| Rule | Status | Description | Implementation | Test |
|---|---|---|---|---|
| MIG-1 | covered | Root component name. The root component keeps its Capella name | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| MIG-2 | covered | Root function name | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-3 | covered | Model name and short name. The `--short-name` option gives a short name | [CapellaForSysonResourceSet](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.application/src/org/eclipse/capella/sysmlv2/bridge/application/CapellaForSysonResourceSet.java) | [ModelRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ModelRuleTest.java) |
| MIG-4 | covered | Sibling functions, components or function ports with the same name. The next ones are renamed and reported | [UniqueNames](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/UniqueNames.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java), [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-5 | covered | Exchanges with the same name. The next ones are renamed and reported | [UniqueNames](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/UniqueNames.java) | [NameConflictRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NameConflictRuleTest.java) |
| MIG-6 | covered | Component typed by several parts (multipart mode). It is written once and reported, with the exchanges connected to its parts | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java), [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| MIG-7 | covered | Non-root physical component of unset nature. Behavior, unless it is an actor or contains nodes | [PhysicalComponentMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/pa/PhysicalComponentMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| MIG-8 | covered | Function without name. It has a generated name, reported | [UniqueNames](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/UniqueNames.java) | [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-9 | covered | Port with the same name as a sub-function, a sub-component or an opposite port. The port is renamed and reported. The same goes for the other elements with the same name: packages keep their name first, then functions and components, then ports | [UniqueNames](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/UniqueNames.java) | [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java), [NameConflictRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NameConflictRuleTest.java) |
| MIG-10 | covered | Operational interaction and communication mean. Their ports are generated. The ones of an interaction have its exchange items; for communication means, see CP-02 | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java), [FunctionalExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/FunctionalExchangeMapper.java) | [OperationalAnalysisRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/OperationalAnalysisRuleTest.java) |
| MIG-11 | covered | Exchange owned by a container that is not a common ancestor of its ends | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java), [Delegations](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/Delegations.java), [FunctionalExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/FunctionalExchangeMapper.java) | [ComponentExchangeRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentExchangeRuleTest.java), [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-12 | export | Type named like a neighbouring usage: qualified name | - | [TextExportIT](../eclipse/official-product-it/src/test/java/org/eclipse/capella/sysmlv2/bridge/product/TextExportIT.java) |
| MIG-13 | todo | Names of the features of a component port | - | - |
| MIG-14 | gap | Delegation carrying its own exchange items. The exchange items are reported, but not added to the ports | [Delegations](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/Delegations.java) | [ComponentExchangeRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentExchangeRuleTest.java) |
| MIG-15 | covered | Component exchange without ports. A port is generated at each end | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java) | [ComponentExchangeRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentExchangeRuleTest.java) |
| MIG-16 | export | Name equal to a reserved word: quoted | - | [TextExportIT](../eclipse/official-product-it/src/test/java/org/eclipse/capella/sysmlv2/bridge/product/TextExportIT.java) |
| MIG-17 | todo | Control nodes of a functional chain | - | - |
| MIG-18 | todo | Interface nested in an interface | - | - |
| MIG-19 | todo | Component port that provides or requires interfaces | - | - |
| MIG-20 | todo | Predefined Types package | - | - |
| MIG-21 | todo | Excluded bounds | - | - |
| MIG-22 | todo | Complex values | - | - |
| MIG-23 | todo | ISQ quantity of a physical quantity or of a bounded type with a unit | - | - |
| MIG-24 | todo | Collection of classes | - | - |
| MIG-25 | todo | Property typed by a class with an unset aggregation kind | - | - |
| MIG-26 | todo | Property or exchange item element without type | - | - |
| MIG-27 | todo | Domain elements of the Operational Analysis | - | - |
| MIG-28 | covered | Standard libraries: imported at the top of the model, whether used or not | [CapellaForSysonResourceSet](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.application/src/org/eclipse/capella/sysmlv2/bridge/application/CapellaForSysonResourceSet.java) | [ModelRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ModelRuleTest.java) |
| MIG-29 | todo | Names of the ends of an association | - | - |
| MIG-30 | todo | Return parameter of an operation | - | - |
| MIG-31 | todo | Property or association role without name | - | - |
| MIG-32 | todo | Capella unary operators | - | - |
| MIG-33 | todo | Null value of a type | - | - |
| MIG-34 | todo | Default value of a type | - | - |
| MIG-35 | todo | Machine without mode nor state | - | - |
| MIG-36 | todo | Empty regions | - | - |
| MIG-37 | todo | Choice | - | - |
| MIG-38 | todo | Names of the history emulation | - | - |
| MIG-39 | todo | Several items or several triggers | - | - |
| MIG-40 | todo | Change and time events | - | - |
| MIG-41 | todo | Transition between two levels | - | - |
| MIG-42 | todo | Transition without name | - | - |
| MIG-43 | todo | Function available in a state that already launches it | - | - |
| MIG-44 | todo | Initial state followed by a choice | - | - |
| MIG-45 | todo | Item created for a realizing exchange or function | - | - |
| MIG-46 | todo | Mission packages and capability sub-packages | - | - |
| MIG-47 | todo | Physical links and component exchanges written in the package | - | - |
| MIG-48 | todo | Values not stored in the Capella file | - | - |
| MIG-49 | todo | Elements exposed by a view | - | - |
| MIG-50 | todo | Association navigable both ways | - | - |
| MIG-51 | todo | Diagram attached to a region | - | - |
| MIG-52 | covered | Invalid but saved Capella models. Human components with sub-components and functional chains without exchange are migrated and reported | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java), [FunctionalChainMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/FunctionalChainMapper.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java), [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-53 | covered | Two naming modes. The elements are renamed, unless the `--keep-names` option is used. The conflicts are reported in both modes | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java), [UniqueNames](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/UniqueNames.java) | [NameConflictRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NameConflictRuleTest.java) |
| MIG-54 | covered | Realization of a function port, or of a component port | [FeatureMappingCatalog](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/FeatureMappingCatalog.java), [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [ComponentPortRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentPortRuleTest.java), [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-55 | todo | Scenario named like its type: qualified type | - | - |
| MIG-56 | todo | Synchronous message | - | - |
| MIG-57 | todo | Fragments | - | - |
| MIG-58 | todo | Function on a lifeline that is not allocated to the component of the lifeline | - | - |
| MIG-59 | todo | Elements not written | - | - |
| MIG-60 | todo | Scenario name and view | - | - |
| MIG-61 | todo | ALT fragment with a free-text guard | - | - |
| MIG-62 | todo | Return message | - | - |
| MIG-63 | todo | Machine without initial state | - | - |
| MIG-64 | todo | Time order | - | - |
| MIG-65 | todo | LAB view | - | - |
| MIG-66 | todo | Two scenarios with the same name in the same capability | - | - |
| MIG-67 | todo | Root whose name is taken again by a descendant: qualified path | - | - |
| MIG-68 | todo | Numeric type whose `kind` and `discrete` contradict each other | - | - |
| MIG-69 | todo | Fork, join, terminate, entry and exit points | - | - |
| MIG-70 | todo | Project-specific progress statuses. `TODO` is translated and the unknown statuses are reported, but the table of statuses cannot be set by the user | [ProgressStatuses](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/ProgressStatuses.java) | - |
| MIG-71 | gap | Interface, data and capability packages owned by a component. Their exchange items and capabilities are moved, and the lost visibility is reported. The interfaces and the data are not migrated yet | [NotTranslated](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/NotTranslated.java) | [NotTranslatedRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NotTranslatedRuleTest.java) |
| MIG-72 | covered | Direction of realizations | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [FunctionRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/FunctionRuleTest.java) |
| MIG-73 | covered | Transition traces: one information in the report for each element, with the key values | [NotTranslated](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/NotTranslated.java) | [NotTranslatedRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NotTranslatedRuleTest.java) |
| MIG-74 | todo | Property values | - | - |
| MIG-75 | todo | Exchange categories | - | - |
| MIG-76 | gap | Delegation. The losses are reported, but the exchange items of a port are not added to the other port | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java), [Delegations](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/Delegations.java) | [ComponentExchangeRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentExchangeRuleTest.java) |
| MIG-77 | todo | Units | - | - |
| MIG-78 | todo | Report entries for data, modes and states, scenarios and other sections | - | - |
| MIG-79 | todo | Non-navigable association role named like a property | - | - |
| MIG-80 | covered | Residual attributes of the Capella metamodel: reported with their element when they do not have their default value | [NotTranslated](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/NotTranslated.java) | [NotTranslatedRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/NotTranslatedRuleTest.java) |
| MIG-81 | todo | Constraint attached to an element | - | - |
| MIG-82 | todo | Free text where SysML v2 expects an expression | - | - |
| MIG-83 | todo | Replicable elements (REC/RPL) | - | - |
| MIG-84 | todo | View with exposed elements that hide each other: absolute paths | - | - |
| MIG-85 | todo | Configuration item of kind NDICI | - | - |
| MIG-87 | todo | Function packages inside a function | - | - |
| MIG-88 | todo | Element named like a perspective package: qualified path | - | - |
| MIG-89 | todo | Model types named like standard types | - | - |
| MIG-90 | todo | Cardinality typed "n", "N" or "-1" | - | - |
| MIG-91 | todo | Sequence link end inside a referenced chain | - | - |
| MIG-92 | todo | Inconsistent association | - | - |
| MIG-93 | todo | Two properties of a class, or two elements of an exchange item, with the same name | - | - |
| MIG-94 | covered | Two functions with the same name allocated to the same component. The next allocations are named and reported | [MapperUtils](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/MapperUtils.java) | [ComponentRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentRuleTest.java) |
| MIG-95 | todo | Property value on an enumeration | - | - |
| MIG-96 | todo | Requirements add-on | - | - |
| MIG-97 | todo | Enumeration that generalizes another one, abstract enumeration | - | - |
| MIG-98 | todo | Traces drawn by the modeler | - | - |
| MIG-99 | todo | Port allocations | - | - |
| MIG-100 | todo | History and fork attributes, terminate | - | - |
| MIG-101 | todo | Interface of a message | - | - |
| MIG-102 | gap | Port whose Capella orientation is not the one of its exchange items. The exchange is migrated and reported, but the direction is not read on the exchange items | [ComponentExchangeMapper](../eclipse/plugins/org.eclipse.capella.sysmlv2.bridge.mappings/src/org/eclipse/capella/sysmlv2/bridge/mappings/fa/ComponentExchangeMapper.java) | [ComponentPortRuleTest](../eclipse/tests/org.eclipse.capella.sysmlv2.bridge.mappings.tests/src/org/eclipse/capella/sysmlv2/bridge/mappings/tests/ComponentPortRuleTest.java) |
