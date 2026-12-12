# Compatibility Notes

## Server/runtime

The project targets `1.21.11`, `26.1`, `26.2`, `26.3`, and `26.4`. The runtime version checker recognizes versions beginning with `1.21` and the `26.1`, `26.2`, `26.3`, or `26.4` prefixes; this detection behavior does not make every `1.21.x` release a supported target.

ZonePractice disables itself automatically on unsupported versions.

## Java

- **Java 25** is required.

## Required runtime dependency

- `PacketEvents` 2.x must be installed as a separate plugin. Paper 26.4 needs PacketEvents 2.15.0 or newer.

## Soft dependencies (optional)

- **PlaceholderAPI** — enables placeholder expansion (`zpp`, `zppro` identifiers)
- **Multiverse-Core** — world management integration
- **FastAsyncWorldEdit** — fast arena copy support
- **My_Worlds** — world management integration
- **TAB** — nametag and tab list integration

## Load order

ZonePractice Pro loads **before** CMI and CMILib to avoid item/name conflicts.

## Configuration migration behavior

- Core config files are updated by version key (current `config.yml` version: 96). Known bundled keys are migrated, removed plugin keys are deleted, and custom keys outside protected sections are removed. The plugin backs up each previous file before updating it.
- Put custom entries in protected sections so they are retained during updates. Keep a separate backup of your `plugins/ZonePracticePro/` folder before upgrading major plugin versions.

## Legacy data warning

Do not assume old setups from significantly different protocol/material eras are directly portable without validation. Always test migration on a staging server first.
