# morph-commands Specification

## Purpose

TBD - created by archiving change document-morph-behavior. Update Purpose after archive.

## Requirements

### Requirement: Morph command applies a mob morph

The `/morph <players> <entity_type_id> [baby]` command SHALL morph every
targeted player into the specified mob type. The optional `baby` flag SHALL
request the baby variant when the entity type supports it.

#### Scenario: Admin morphs players

- **WHEN** a player with GameMaster permission runs `/morph Steve minecraft:creeper`
- **THEN** Steve renders as a creeper for all viewers
- **AND** the command reports success with the morph id, variant suffix
  (`(baby)` when the first target's morph is a baby) and target count

#### Scenario: Multiple targets

- **WHEN** `/morph Steve Alex minecraft:zombie` is run
- **THEN** every targeted player is morphed
- **AND** the success message reports the number of morphed players

#### Scenario: Baby variant

- **WHEN** `/morph Steve minecraft:cow true` is run
- **THEN** the cow morph uses the baby variant (smaller model)

#### Scenario: Baby flag on a non-babyable type

- **WHEN** `/morph Steve minecraft:creeper true` is run
- **THEN** the morph is applied with the adult variant (the baby flag is
  ignored for types that cannot be babies)

### Requirement: Unmorph command restores the player

The `/unmorph <players>` command SHALL remove the morph from every targeted
player.

#### Scenario: Admin unmorphs a player

- **WHEN** a player with GameMaster permission runs `/unmorph Steve`
- **THEN** Steve renders as a player again for all viewers
- **AND** the command reports the number of unmorphed players

### Requirement: Commands require GameMaster permission

Both commands SHALL require the `COMMANDS_GAMEMASTER` permission level;
players without it SHALL NOT see or run them.

#### Scenario: Non-op tries to morph

- **WHEN** a player without GameMaster permission runs `/morph`
- **THEN** the command is rejected with a permission error

### Requirement: Only living entity types are accepted

The command SHALL validate that the requested entity type can be created as
a `LivingEntity` in the target level; unknown ids or ids that fail the
living check SHALL be rejected with a failure message, and no player SHALL
be modified.

#### Scenario: Morph into an unknown type

- **WHEN** `/morph Steve minecraft:nonexistent` is run
- **THEN** the command fails with an "unknown or non-living entity type"
  message
- **AND** no player is morphed

### Requirement: Entity type autocomplete

The `<type>` argument SHALL offer suggestions of living entity type ids
present on the server.

#### Scenario: Typing the id

- **WHEN** the user types `/morph Steve minecraft:` and presses Tab
- **THEN** suggestions list available living entity type ids
