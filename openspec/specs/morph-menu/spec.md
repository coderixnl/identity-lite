# morph-menu Specification

## Purpose

TBD - created by archiving change document-morph-behavior. Update Purpose after archive.

## Requirements

### Requirement: Morph menu opens with the keybind

The mod SHALL register a configurable keybind (default `~`,
`key.identity_lite.morph`) that opens the morph menu screen on the client
while the player is in a world.

#### Scenario: Pressing the key

- **WHEN** the player presses the morph key while in-game
- **THEN** the morph menu screen opens

### Requirement: Menu shows adult and baby mob icons

The morph menu SHALL display a scrollable grid of icons (6 per row) for all
living mob types, filtered by the selected variant mode. In Adult mode the
grid SHALL list every living mob type; in Baby mode it SHALL list only
mob types that can be babies. Selecting an icon SHALL morph the local
player into that mob with the variant matching the active mode.

#### Scenario: Selecting a mob

- **WHEN** the player clicks a mob icon in the menu
- **THEN** the local player morphs into that mob
- **AND** the menu closes

#### Scenario: Baby mode filters the list

- **WHEN** the player switches the menu to Baby mode
- **THEN** the grid shows only babyable mob types
- **AND** selecting an icon morphs the player into the baby variant

#### Scenario: Adult mode is the default

- **WHEN** the menu is opened
- **THEN** Adult mode is active and the grid lists all living mob types
  without baby duplicates or corner badges

#### Scenario: Baby entries marked

- **WHEN** a mob type with a baby variant is shown in the menu
- **THEN** the baby icon no longer carries a corner badge (the mode
  switcher replaces the badge as the variant indicator)

### Requirement: Menu scroll

The menu grid SHALL be scrollable with the mouse wheel, clamped so rows
never scroll past the first or last visible row.

#### Scenario: Scrolling the grid

- **WHEN** the player scrolls the mouse wheel over the menu
- **THEN** the grid moves by one row per scroll step, within bounds

### Requirement: Reset button removes the morph

The menu SHALL provide a reset control that removes the current morph.

#### Scenario: Resetting

- **WHEN** the player clicks the reset button while morphed
- **THEN** the player returns to normal rendering

### Requirement: Menu requires GameMaster permission

Players without GameMaster permission SHALL NOT open the menu; the client
SHALL show an overlay message explaining the requirement instead.

#### Scenario: Non-op presses the morph key

- **WHEN** a player without GameMaster permission presses the morph key
- **THEN** an overlay message explains the permission requirement
- **AND** the menu does not open

### Requirement: Paper-doll inventory icon

While morphed, the player's inventory and creative-inventory screens SHALL
show the morph entity as the player portrait (paper-doll).

#### Scenario: Opening the inventory

- **WHEN** a morphed player opens their inventory
- **THEN** the portrait shows the current morph instead of the player model

### Requirement: Menu does not pause the game

The morph menu SHALL NOT pause singleplayer (it is not a pause screen).

#### Scenario: Menu open in singleplayer

- **WHEN** the morph menu is open in singleplayer
- **THEN** the game continues running
