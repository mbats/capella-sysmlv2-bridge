# Reference output

The text that the bridge generates today. It is compared with each new output, see [Testing the Migration Rules](../../../../../../doc/migration-tests.adoc).

## Differences with the expected model of `05-component-canonical`

| Difference | Reason |
|---|---|
| The packages of components are missing | `PKG-05`, not implemented yet |
| The packages of functions are missing | `PKG-01`, not implemented yet |
| The realizations between roots are written twice | `STRUCT-13`, waiting for [syson#2722](https://github.com/eclipse-syson/syson/issues/2722) |
| Some realizations are written `connection` instead of `allocation` | [syson#2890](https://github.com/eclipse-syson/syson/issues/2890) |
| Performed functions are written `a::b` instead of `a.b` | [syson#2541](https://github.com/eclipse-syson/syson/issues/2541) |
| The default structure differs: imports, documentation, `Replicable Elements`, EPBS | Capella for SysON 2026.12.0 embeds version 0.1.0 of the Arcadia library |
| The elements are not in the same order | No effect on the model |
