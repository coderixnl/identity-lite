# morph-sync Specification

## Purpose

TBD - created by archiving change document-morph-behavior. Update Purpose after archive.

## Requirements

### Requirement: Morphs are visible to other players

When a player morphs, the morph SHALL be sent to that player and to every
player currently tracking them, so all viewers see the morph instead of the
player model.

#### Scenario: Another player watches a morph

- **WHEN** player A morphs while player B is within tracking distance
- **THEN** player B sees player A rendered as the morph

### Requirement: Late joiners see existing morphs

When a player starts tracking an already-morphed player, the morph state
SHALL be sent to the new tracker so the morph is visible immediately.

#### Scenario: Joining an existing session

- **WHEN** player C starts tracking morphed player A
- **THEN** player C sees player A as the morph without waiting for a new
  morph event

### Requirement: Serverbound morph requests are validated

The client-initiated morph request payload SHALL be rejected unless the
sending player has GameMaster permission, the requested id resolves to a
registered living entity type, and processing runs on the server thread.
Rejections SHALL be logged with sanitized identifiers (control characters
replaced).

#### Scenario: Crafted request without permission

- **WHEN** a client sends a morph request without GameMaster permission
- **THEN** the server ignores it and no morph is applied

#### Scenario: Crafted request with invalid id

- **WHEN** a client sends a morph request with an unregistered or
  non-living entity id
- **THEN** the server rejects it and logs a sanitized warning

### Requirement: Morphs persist across sessions

The current morph (type and baby flag) SHALL be stored in the player's NBT
under the mod's own tags and survive reconnects and world reloads; a
missing or unparsable morph tag SHALL mean no morph, and the player data
SHALL load without errors.

#### Scenario: Reconnect

- **WHEN** a morphed player disconnects and rejoins the same world
- **THEN** the player is still morphed into the same mob and variant

#### Scenario: Corrupt morph tag

- **WHEN** a player's saved morph id cannot be parsed or no longer exists
- **THEN** the player loads unmorphed and no error is raised

### Requirement: Morphs are synchronized on tracking start

The morph state SHALL be included in the payload sent when tracking starts
(clientbound sync), covering both the tracked player and observers.

#### Scenario: Observer joins mid-morph

- **WHEN** an observer begins tracking a morphed player
- **THEN** the observer receives the morph sync payload for that player
