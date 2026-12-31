# To validate

These choices were made while the rules were implemented. Each one must be confirmed, or changed, by the person in charge. When it is done, check the box and write the decision next to it. When a decision changes a rule, update [the migration rules](migration-rules.md) too.

To find the code and the tests of a rule, search for its number in [the table of rules](rules.md).

## With the author of the migration rules

The rules do not say what to do in these cases, or the bridge does something different.

- [ ] `MIG-9`: an input port and an output port of the same function have the same name. The first one in the Capella model keeps its name.
- [ ] `MIG-9`: a port and an exchange have the same name. The port keeps its name and the exchange is renamed.
- [ ] `MIG-9`: a function, or a component, and an exchange have the same name. The function, or the component, keeps its name and the exchange is renamed.
- [ ] `MIG-5`: the case `12-component-exchange` announces 47 renamings for the IFE. The bridge renames 42 exchanges. The physical links are not migrated yet: 7 of them have the name of another one, which would give 49. How was 47 counted?
- [ ] `MIG-8`, `MIG-53`: with the `--keep-names` option, a function without name still has a generated name, because the other elements need it to refer to the function.
- [ ] `MIG-52`: a functional chain without exchange is created with its functions only, in the function or in the capability that contains it, and reported.
- [ ] `PKG-01`, `PKG-05`: when an architecture has several functions, or several components that are not actors, beside each other, the first one is the root and the others are created beside it.
- [ ] `ELEM-07`, `MIG-70`: the progress status `REVIEWED OK` gives `done`, as `REVIEWED` does.
- [ ] `CE-08`: a delegation is one binding between the two ports, and not one for each exchange item, until the bridge uses version 1.0 of the library.
- [ ] `MIG-76`: a realization from or to a delegation is not written, because a binding cannot be realized. It is not reported either.
- [ ] `MIG-54`: the rule is about function ports. The realizations of component ports are not written either, but reported, as in the expected model of `12-component-exchange` and in `REAL-07`.
- [ ] `COMP-08`: a performed function is written `perform a::b`, where the expected models have `perform a.b`, until [syson#2541](https://github.com/eclipse-syson/syson/issues/2541) is closed.

## With the maintainer of the bridge

- [ ] The engine has a new method, `Traceability.lookupSource`, and a new setting, `keepNames`, set by the `--keep-names` option of the command line (`MIG-53`).
- [ ] A `FeatureMapping` can declare several created concepts, for the types of the physical components (`NODE-01`, `NODE-02`).
- [ ] `ComponentExchangeMapper` creates an interface or a binding, so its target type is now `Usage` (`CE-08`).
- [ ] Seven existing tests expect a new behavior:
  - packages are kept: `PhysicalFunctionMapperTest` and `MapperUtilsTest` (`PKG-01`, `PKG-05`);
  - chains without exchange are migrated: two tests of `FunctionalChainMapperTest` and one of `ApplicationServicesTest` (`MIG-52`);
  - reversed exchanges are migrated: one test of `ComponentExchangeMapperTest` (`MIG-102`);
  - the realizations of ports, which the bridge used to write, are now only reported: `RealizationCoverageTest` (`MIG-54`).
- [ ] The functions of the test models now have a name, because a function without name is reported (`MIG-8`): `CapellaTestFixtures`, `CapabilityMapperTest`, `ComponentPortMapperTest`, `MapperUtilsTest`, `OperationalActivityMapperTest`, `ProgressStatusMappingTest` and `TransformationInstanceAnalyzerTest`. The assertions are the same.
