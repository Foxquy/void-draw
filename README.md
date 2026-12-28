# Void Draw

A Minecraft mod (Fabric, **Minecraft 26.4**) where the world starts out invisible and you and your friends paint it back in.

![Painting oak leaves in the 3D editor](screenshots/painting-in-3d.png)

Every block looks like the sky, and every item, liquid and piece of armour starts out invisible. The first time anyone breaks a block, picks up an item, touches a liquid or puts on armour that nobody has painted yet, a paint editor opens. Whatever you paint becomes how **every** one of those looks, for everyone, **forever**.

> **This is an unofficial, modified version of [Void Draw by xuemetic](https://github.com/xuemetic/void-draw).** The idea and the mod are theirs, and all credit goes to them. I don't take any credit for this mod. The port to Minecraft 26.4 and the changes were made with the help of AI (Claude).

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


## What's different from the original

The original is for Minecraft 1.21.5. This version:

- runs on Minecraft 26.4
- lets you paint every block in 3D on its real shape, not only armour, shields and beds
- gives doors, beds and tall plants a separate painting for each half
- fixes some bugs that came up along the way

If something is broken here, please [report it here](../../issues) and not to the original creator.

## Credits and license

- **Original mod:** [Void Draw](https://github.com/xuemetic/void-draw) by [xuemetic](https://github.com/xuemetic)
- **Port and changes:** AI-assisted, written with Claude

[MIT](LICENSE), the same license as the original.
