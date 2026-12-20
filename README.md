# ⚠️ Read-only repository generated from [StackAnvil/patches](https://github.com/StackAnvil/patches)

**Submit all [issues](https://github.com/StackAnvil/patches/issues) and [pull requests](https://github.com/StackAnvil/patches/pulls) to StackAnvil/patches.**

---

# ViaFabricPlus Bedrock

Addon for [ViaFabricPlus](https://github.com/ViaVersion/ViaFabricPlus) that adds Minecraft: Bedrock Edition support.

## Usage

1. Install [ViaFabricPlus](https://modrinth.com/mod/viafabricplus) 5.1.0 or newer and this addon.
2. Select the Bedrock version in the ViaFabricPlus screen.
3. Optionally, log in under `Settings > Bedrock > Account for Bedrock Edition`. This is needed for online mode servers,
   `Bedrock Realms` and `Bedrock Friends`.

## Addresses

### Dressing Room

Open the `Bedrock` settings tab and select `Dressing Room`. Choose Steve or Alex, or import a custom skin PNG.
For a custom skin, choose the wide or slim model. You can also import or remove a cape PNG.
The screen previews the selected skin and cape. Your choice takes effect the next time you join a Bedrock world.
An imported cape is sent with your Bedrock appearance. It does not unlock an account cape, and other servers or clients
may choose not to show it.

Skin PNGs must be square, from 64 × 64 to 1024 × 1024 pixels. Cape PNGs must be twice as wide as they are tall,
from 64 × 32 to 1024 × 512 pixels. Each skin you import, including skins from a skin pack, also goes to
`Saved skins`. Open it to wear an earlier skin again or remove one.
The Dressing Room saves appearances and saved skins separately for each Bedrock account and for offline play.

Open `Bedrock Friends` to see your Xbox friends and their online status. The `Requests` tab lets you accept, decline,
or cancel friend requests. Use `Find players` to search by Gamertag and send a request. Select a player and click
`Profile` to see their Xbox details, or `Remove friend` to remove them.

The `Worlds` tab lists joinable worlds hosted by Xbox friends. Select a world and click `Join world`. You can also
select a friend with a joinable world from the `Friends` tab. The screen checks the world's protocol before joining.
Use `Refresh` to update the lists.

To join a NetherNet server, select the Bedrock version and enter an address from this table.

| Address                                | Signaling                     |
|----------------------------------------|-------------------------------|
| `host[:port]`                          | HTTP, default port 19132      |
| `nethernet://host[:port]`               | HTTP, default port 19132      |
| `nethernet-lan://host[:port]`          | LAN, default port 7551        |
| `nethernet-xbox://network-id`          | Xbox WebSocket, needs account |
| `nethernet-xbox-json-rpc://network-id` | Xbox JSON-RPC, needs account  |

Xbox signaling requires a Bedrock account.

## Gradle

```kotlin
repositories {
    maven("https://repo.viaversion.com")
}

dependencies {
    runtimeOnly("com.viaversion:viafabricplus-bedrock:x.x.x") // Replace with the latest release
}
```

## Contact

- Issues: https://github.com/ViaVersionAddons/viafabricplus-bedrock/issues
- Discord: https://florianreuth.de/discord
