# Void Draw

A Minecraft mod (Fabric, **Minecraft 26.4**) where the world starts out invisible and you and your friends paint it back in.

![A partly painted world](screenshots/painted-world.png)

Every block looks like the sky, and every item, liquid and piece of armour starts out invisible. The first time anyone breaks a block, picks up an item, touches a liquid or puts on armour that nobody has painted yet, a paint editor opens. Whatever you paint becomes how **every** one of those looks, for everyone, **forever**.

This is a port of [Void Draw by xuemetic](https://github.com/xuemetic/void-draw) (Minecraft 1.21.5) to Minecraft 26.4, with a new 3D editor.

## How to install

1. Install [Fabric](https://fabricmc.net/use/) for **Minecraft 26.4**.
2. Put these two jars in your `.minecraft/mods` folder:
   - **`void-draw-1.6.0.jar`** from the [latest release](../../releases/latest)
   - [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=26.4) for 26.4
3. Start Minecraft with the **Fabric 26.4** profile.

To play together, everyone needs the same version of the mod, including the server or whoever hosts.

**Doesn't work with Sodium.** The game won't start if both are installed.

### Updating from 1.5.3

Delete the old jar and back up your world first. Your paintings carry over: doors, beds and tall plants get the old painting on both halves. Don't go back to 1.5.3 afterwards, because it can't read the new paintings for those.

## Painting

Blocks, armour and shields are painted in 3D, straight onto their real shape. Items and liquids have a flat canvas. Yellow outlines show every spot that will change before you click.

| Do this | To |
| --- | --- |
| Left-click or drag | Paint |
| Right-click | Pick up a colour |
| Right-drag, drag empty space, or arrow keys | Turn it |
| Scroll | Zoom |
| B, E, F, I | Brush, eraser, fill, colour picker |
| M | Mirror |
| T | Trace the normal texture |
| Ctrl+Z | Undo |

For blocks there's also:

| Do this | To |
| --- | --- |
| V | Switch between 3D and the flat canvas |
| A | Paint all faces at once, or one at a time |
| 1-6 | Go to one face |
| Shift-click a face | Link it, so linked faces are painted together |
| H | Switch halves (doors, beds and tall plants) |

Good to know:

- **Done is permanent**, so it asks twice. **Later** closes the editor, and you can paint that thing another time.
- Pixels left empty show the sky. On things you can normally see through, like glass and leaves, they stay see-through.
- Doors, beds and tall plants have a separate painting for each half.
- Armour has two paintings: its icon, when you pick it up, and how it looks when worn, when you put it on. The worn one covers the whole set, from helmet to boots.
- Some parts of a block can't be reached in 3D, like the top half of a double slab. If you leave those empty, they're copied from the most similar part.
- `/paintedvoid` shows how much has been painted so far.

## Building it yourself

You need Java 25. Run `./gradlew build` and the jar ends up in `build/libs`. To try it out, run `./gradlew runClient`.

## License

[MIT](LICENSE)
