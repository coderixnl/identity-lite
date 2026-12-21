## MODIFIED Requirements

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
