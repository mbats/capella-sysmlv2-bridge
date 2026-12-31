# Real Capella models

`ReferenceModelIT` transforms these models with the packaged product and compares the generated components with the Capella ones. They have no expected file. The In-Flight Entertainment System is not here: the build downloads it from the Capella repository.

| Folder | Capella project | Origin | License |
| --- | --- | --- | --- |
| `coffee-machine` | coffee-machine-demo | [DSD-DBS/coffee-machine](https://github.com/DSD-DBS/coffee-machine), commit `db45166`. Copyright DB Netz AG and contributors | [Apache-2.0](coffee-machine/LICENSE) |

The license of a model is not the one of the bridge.

Changes made to `coffee-machine`: the model was migrated from Capella 6.0 to Capella 7.1, which the bridge needs. Its content is the same.
