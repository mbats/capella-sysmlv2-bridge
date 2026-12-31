occurrence def 'MappingTest-05-Component' {
	metadata ArcadiaPackage {
		engineeringPerspective = ArcadiaEngineeringPerspective::SystemEngineering;
	}
	private import Arcadia::*;
	private import ModelingMetadata::*;
	private import ScalarValues::*;
	private import ISQ::*;
	private import SI::*;
	private import MeasurementReferences::*;
	private import Quantities::*;
	private import KerML::Core::FeatureDirectionKind;
	package <OA> 'Operational Analysis' {
		metadata ArcadiaPackage {
			engineeringPerspective = ArcadiaEngineeringPerspective::OperationalAnalysis;
		}
		doc /* Defines the operational view of the system context and stakeholder needs.
		 * Captures missions, actors, and activities without technical constraints.
		 * Serves as the foundation for deriving system-level requirements. */
		package Functions {
			private import Data::*;
			action 'Root Operational Activity' : Function {
				action 'Use Mouse' : Function;
			}
		}
		package Capabilities {
			private import Functions::*;
			private import Structure::*;
		}
		package Interfaces;
		package Data;
		package Structure {
			private import Functions::*;
			private import Data::*;
			part 'Computer User' : Component {
				:>> isActor = true;
				perform 'Root Operational Activity'::'Use Mouse';
				:>> isHuman = true;
			}
			part Office : Component {
				part 'Help Desk' : Component;
			}
			part 'Network Provider' : Component {
				:>> isActor = true;
			}
		}
		package Requirements;
	}
	package <SA> 'System Analysis' {
		metadata ArcadiaPackage {
			engineeringPerspective = ArcadiaEngineeringPerspective::SystemAnalysis;
		}
		doc /* Defines the system’s intended behavior and responsibilities in response to stakeholder needs.
		 * Describes system functions, interfaces, and interactions, independently from implementation choices.
		 * Serves as a basis for the logical architecture. */
		package Functions {
			private import Data::*;
			action 'Root System Function' : Function {
				allocation : Realization allocate OA::Functions::'Root Operational Activity' to Occurrences::Occurrence::self;
				action 'Move Cursor' : Function;
				action 'Use Mouse' : Function;
				connection allocation2 : Realization connect OA::Functions::'Root Operational Activity' to 'Root System Function';
			}
		}
		package Capabilities {
			private import Functions::*;
			private import Structure::*;
		}
		package Interfaces;
		package Data;
		package Structure {
			private import Data::*;
			private import Functions::*;
			part System : Component {
				perform 'Root System Function'::'Move Cursor';
			}
			part 'Computer User' : Component {
				:>> isActor = true;
				perform 'Root System Function'::'Use Mouse';
				:>> isHuman = true;
			}
			part Computer : Component {
				:>> isActor = true;
			}
		}
		package Requirements;
	}
	package <LA> 'Logical Architecture' {
		metadata ArcadiaPackage {
			engineeringPerspective = ArcadiaEngineeringPerspective::LogicalArchitecture;
		}
		doc /* Defines the logical architecture of the system.
		 * Contains logical components, functions, and their interactions, abstracted from implementation details.
		 * Serves as a bridge between system needs and physical design. */
		package Functions {
			private import Data::*;
			action 'Root Logical Function' : Function {
				allocation : Realization allocate SA::Functions::'Root System Function' to Occurrences::Occurrence::self;
				action 'Capture Movement' : Function;
				action 'Use Mouse' : Function;
				action 'Process Movement' : Function;
				package Processing {
					action 'Filter Noise' : Function;
				}
				connection allocation2 : Realization connect SA::Functions::'Root System Function' to 'Root Logical Function';
			}
		}
		package Capabilities {
			private import Functions::*;
			private import Structure::*;
		}
		package Interfaces;
		package Data;
		package Structure {
			private import Data::*;
			private import Functions::*;
			part 'Logical System' : Component {
				allocation : Realization allocate SA::Structure::System to Occurrences::Occurrence::self;
				part 'Optical Sensor Unit' : Component {
					part 'Lens Assembly' : Component;
					part 'Calibration Bench' : Component {
						:>> isActor = true;
					}
					perform 'Root Logical Function'::'Capture Movement';
				}
				part 'Operator Team' : Component {
					:>> isHuman = true;
				}
				part Sensor : Component;
				part 'Sensor 2' : Component;
				part 'Mouse "Pro" l\'édition ' : Component;
				part 'Wheel Part' : Component;
				package Electronics {
					part Controller : Component {
						part Watchdog : Component;
						perform 'Root Logical Function'::'Process Movement';
						perform 'Root Logical Function'::Processing::'Filter Noise';
					}
				}
				connection allocation2 : Realization connect SA::Structure::System to 'Logical System';
			}
			part 'Computer User' : Component {
				:>> isActor = true;
				perform 'Root Logical Function'::'Use Mouse';
				:>> isHuman = true;
			}
			part 'Generic Host' : Component {
				:>> isActor = true;
				part 'Host Driver' : Component;
			}
			package Peripherals {
				package Wireless {
					part 'Wireless Receiver' : Component {
						:>> isActor = true;
					}
				}
			}
		}
		package Requirements;
	}
	package <PA> 'Physical Architecture' {
		metadata ArcadiaPackage {
			engineeringPerspective = ArcadiaEngineeringPerspective::PhysicalArchitecture;
		}
		doc /* Defines the physical components and their interactions that realize the logical architecture.
		 * Includes hardware, software, and communication elements, with consideration for implementation constraints.
		 * Supports integration, validation, and preparation for deployment. */
		package Functions {
			private import Data::*;
			action 'Root Physical Function' : Function {
				allocation : Realization allocate LA::Functions::'Root Logical Function' to Occurrences::Occurrence::self;
				action 'Run Firmware' : Function;
				connection allocation2 : Realization connect LA::Functions::'Root Logical Function' to 'Root Physical Function';
			}
		}
		package Capabilities {
			private import Functions::*;
			private import Structure::*;
		}
		package Interfaces;
		package Data;
		package Structure {
			private import Data::*;
			private import Functions::*;
			part 'Physical System' : Component {
				allocation : Realization allocate LA::Structure::'Logical System' to Occurrences::Occurrence::self;
				part 'Mouse PCB' : NodeComponent {
					part 'PCB Connector' : NodeComponent;
				}
				part 'Mouse Firmware' : BehaviorComponent {
					part 'Driver Module' : BehaviorComponent;
					part 'Firmware Updater' : BehaviorComponent {
						:>> isActor = true;
					}
					perform 'Root Physical Function'::'Run Firmware';
				}
				part Sensor : BehaviorComponent {
					connection allocation1 : Realization connect LA::Structure::'Logical System'::Sensor to Sensor;
				}
				connection allocation2 : Realization connect LA::Structure::'Logical System' to 'Physical System';
			}
			part 'Computer User' : NodeComponent {
				:>> isActor = true;
				:>> isHuman = true;
			}
			part 'Host Software' : BehaviorComponent {
				:>> isActor = true;
			}
		}
		package Requirements;
	}
	package <EPBS> 'EPBS Architecture' {
		metadata ArcadiaPackage {
			engineeringPerspective = ArcadiaEngineeringPerspective::EPBS;
		}
		doc /* Defines the configuration of the system as delivered to the customer.
		 * Describes the breakdown of end products, including deliverable items, versions, and traceability to physical components and requirements.
		 * Supports verification, acceptance, and product management. */
		package Functions {
			private import Data::*;
			action 'Root Function' : Function;
		}
		package Capabilities {
			private import Functions::*;
			private import Structure::*;
		}
		package Interfaces;
		package Data;
		package Structure {
			private import Data::*;
			private import Functions::*;
			part system : Component {
				allocation : Realization allocate PA::Structure::'Physical System' to Occurrences::Occurrence::self;
			}
		}
		package Requirements;
	}
}
