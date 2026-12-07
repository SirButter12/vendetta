# Building Vendetta as a Linux program

This guide turns Vendetta into a normal Linux program: it opens from the applications menu, has its own icon and does not need a terminal. The program carries its own Java, so whoever uses it does not need Java installed.


## 1. Install Java 21 with jmods

`jlink` and `jpackage` need a JDK that includes the `jmods` folder. The Java that comes with many distributions (for example `/usr/lib/jvm/java-25-openjdk`) does not include it, and `jlink` fails. The project also targets Java 21, so we install **Eclipse Temurin 21** with SDKMAN. This does not touch the system Java.

**Only the first time:**

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk list java | grep tem
```

In the list, find the line that starts with `21.` and copy its identifier (the last column), for example `21.0.13.1+2-tem`. Then:

```bash
sdk install java 21.0.13.1+2-tem
```

When it asks *"Do you want java … to be set as default?"*, answer **n**.

**Every time you build** (in each new terminal):

```bash
sdk use java 21.0.13.1+2-tem
java -version                   # must say 21
ls $JAVA_HOME/jmods | head -3   # must list .jmod files
```

`sdk use` only changes Java in that terminal.

## 2. Build the runtime image

From the project folder:

```bash
cd ~/NetBeansProjects/vendetta
mvn clean javafx:jlink
```

It must end with `BUILD SUCCESS`. The warning `The 0 argument for --compress is deprecated` comes from the plugin and can be ignored.

This creates:

| Path | What it is |
| --- | --- |
| `target/vendetta/` | Vendetta with its own Java |
| `target/vendetta.zip` | The same folder, compressed |

Quick test:

```bash
target/vendetta/bin/vendetta
```

## 3. Build the program

```bash
jpackage --type app-image \
  --name Vendetta \
  --runtime-image target/vendetta \
  --module linear.vendetta.vendetta/linear.vendetta.vendetta.App \
  --icon vendetta.png \
  --dest dist
```

This creates `dist/Vendetta/`, the complete program. Test it:

```bash
dist/Vendetta/bin/Vendetta
```

If `dist/Vendetta` already exists from a previous build, delete it first: `rm -rf dist/Vendetta`.

## 4. Add it to the applications menu

Copy the program to your applications folder:

```bash
mkdir -p ~/Applications
rm -rf ~/Applications/Vendetta
cp -r dist/Vendetta ~/Applications/
```

Create its menu entry:

```bash
mkdir -p ~/.local/share/applications
cat > ~/.local/share/applications/vendetta.desktop <<EOF
[Desktop Entry]
Type=Application
Name=Vendetta
Comment=Linear algebra calculator
Exec=$HOME/Applications/Vendetta/bin/Vendetta
Icon=$HOME/Applications/Vendetta/lib/Vendetta.png
Terminal=false
Categories=Education;Math;
EOF
```

**Vendetta** now appears in the applications menu. If it does not, log out and log back in.

To update it after changing the code, repeat sections 2, 3 and the first block of section 4. The menu entry does not need to be created again.

To uninstall it:

```bash
rm -rf ~/Applications/Vendetta ~/.local/share/applications/vendetta.desktop
```

## 5. Optional: an installer to share

To give Vendetta to someone else as a package that installs with a double click, change `--type app-image` according to their distribution. The package installs the program in `/opt/vendetta` and adds it to the applications menu.

**Fedora (`.rpm`):**

```bash
sudo dnf install rpm-build
jpackage --type rpm \
  --name Vendetta \
  --runtime-image target/vendetta \
  --module linear.vendetta.vendetta/linear.vendetta.vendetta.App \
  --icon vendetta.png \
  --app-version 0.3.0 \
  --linux-shortcut \
  --linux-menu-group Education \
  --dest dist
```

**Ubuntu or Debian (`.deb`):**

```bash
sudo apt install fakeroot dpkg-dev
jpackage --type deb \
  --name Vendetta \
  --runtime-image target/vendetta \
  --module linear.vendetta.vendetta/linear.vendetta.vendetta.App \
  --icon vendetta.png \
  --app-version 0.3.0 \
  --linux-shortcut \
  --linux-menu-group Education \
  --dest dist
```

The package appears in `dist/`. Build each one on its own distribution: a `.rpm` on Fedora, a `.deb` on Ubuntu or Debian.

## 6. Console mode

The console version is inside the same program:

```bash
~/Applications/Vendetta/bin/Vendetta --console
```

## 7. Troubleshooting

| Error | Cause | Solution |
| --- | --- | --- |
| `Error: …/conf/security/java.security has been modified` | Maven is using the distribution's Java, which has no `jmods` | Run `sdk use java 21.0.13.1+2-tem` in that terminal and build again (section 1) |
| `Stop! java … is not available` | The SDKMAN identifier is wrong | Copy it exactly from `sdk list java \| grep tem` |
| `java -version` does not say 21 | `sdk use` was run in another terminal | Run it again in the current terminal |
| `jpackage: command not found` | The terminal is not using Temurin 21 | Run `sdk use java 21.0.13.1+2-tem` |
| jpackage says the icon does not exist | The command is not running from the project folder, or the file has another name | `cd` to the folder with `pom.xml` and check the name in `--icon` |
| jpackage says `dist/Vendetta` already exists | A previous build is still there | `rm -rf dist/Vendetta` |
| Vendetta does not appear in the menu | The desktop has not reloaded its entries | Log out and log back in |
| `rpmbuild` or `fakeroot` not found | The packaging tools are missing | Install them as shown in section 5 |