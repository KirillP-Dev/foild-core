# foild-core

The foils, masks and rules of [Foild](https://github.com/KirillP-Dev/Foild), [foild-extension](https://github.com/KirillP-Dev/foild-extension) and [foild-embed](https://github.com/KirillP-Dev/foild-embed). Each of them builds from this folder when it lies next to theirs.

- `src`: the rules, in Kotlin
- `web`: what the extension and the embed share
- `assets`: masks, patterns, watermarks and shaders, the pictures as lossless WebP
- `originals`: the same pictures as PNG. After changing one, run `tools/compress.py`
- `tools`: scripts that draw the masks and compress the pictures

## Build

`./gradlew build`, or `./gradlew -Pweb build` for the web too.

## License

You may use, change and share this for free for any noncommercial purpose, under the [PolyForm Noncommercial License 1.0.0](LICENSE.md). Pass on that license and the line in [NOTICE](NOTICE) with it.

The license doesn't cover the names, symbols and artwork of Wizards of the Coast, or the shapes from the [Mana font](https://github.com/andrewgioia/mana) by Andrew Gioia (MIT). This is unofficial Fan Content, not made or endorsed by Wizards of the Coast.
