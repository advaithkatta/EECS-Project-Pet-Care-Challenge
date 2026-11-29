# PET PANIC!

You run a pet care shop. Customers drop off their pets, and you feed, wash, groom, play with and treat them before the clock runs out. Each shift has an earning goal. Meet it and you move on to the next shift; miss it and the game is over.

The game is written in Java with JavaFX. Everything is played with the keyboard.

## Which way should I use?

| Your device | How to play |
|---|---|
| Windows, Mac or Linux computer | [Install and run it](#play-on-a-computer) (best: full speed, with music) |
| Chromebook | [Turn on Linux, then install and run it](#chromebook) |
| iPad, Android tablet, phone, or a computer where you can't install anything | [Play in a web browser with GitHub Codespaces](#play-in-a-web-browser-any-device) |

A **physical keyboard is required** on every device. The game has no touch controls, so on a tablet or phone you need a Bluetooth or USB keyboard.

## Get the code

This repository is private. You need to have been added to it to see it.

- **Easiest:** on the repository page, click the green **Code** button, then **Download ZIP**, and unzip it.
- **With git:** `git clone https://github.com/advaithkatta/EECS-Project-Pet-Care-Challenge.git`

## Play on a computer

You need two free tools: **Java 17 or newer** (the JDK) and **Maven**. You only install them once.

### 1. Install Java and Maven

**Mac** (with [Homebrew](https://brew.sh)):
```
brew install openjdk maven
```

**Windows:**
1. Install Java: download the JDK installer from [adoptium.net](https://adoptium.net) and run it. Or, in PowerShell, run `winget install EclipseAdoptium.Temurin.21.JDK`.
2. Install Maven: download the "Binary zip archive" from [maven.apache.org/download.cgi](https://maven.apache.org/download.cgi), unzip it (for example to `C:\maven`), and add its `bin` folder to your `Path` environment variable.
3. Close and reopen PowerShell.

**Linux** (Ubuntu, Debian and similar):
```
sudo apt update
sudo apt install openjdk-17-jdk maven
```

To check that both installed, run `java -version` and `mvn -v`. Each should print a version number.

### 2. Run the game

Open a terminal (Terminal on Mac and Linux, PowerShell on Windows) in the project folder, then go into the `pet-pnic` folder and start the game:

```
cd pet-pnic
mvn clean compile javafx:run
```

The first run takes a minute or two while Maven downloads JavaFX. After that it starts in a few seconds. The game opens in its own window.

### Chromebook

1. Open **Settings → About ChromeOS → Developers → Linux development environment** and click **Set up**.
2. Open the **Terminal** app and follow the **Linux** steps above. Install with `apt`, then run the game.

Your school or work may have turned off Linux on a managed Chromebook. If so, use the [web browser option](#play-in-a-web-browser-any-device) instead.

## Play in a web browser (any device)

GitHub Codespaces runs the game on a computer in the cloud and shows it in your browser. Nothing is installed on your device. It works on iPads, Android tablets and locked-down computers, as long as you have a keyboard.

1. Sign in to GitHub and open this repository.
2. Click the green **Code** button, choose the **Codespaces** tab, and click **Create codespace on main**.
3. Wait for setup to finish (a few minutes the first time). A code editor opens in your browser.
4. Open the **Ports** tab at the bottom, find port **6080 (Game desktop)**, and click the globe icon to open it in a new browser tab.
5. Click **Connect**. If it asks for a password, enter `vscode`.
6. Back in the code editor's **Terminal** tab, run:
   ```
   cd pet-pnic
   mvn clean compile javafx:run
   ```
7. Switch to the desktop tab. The game window appears there. Click it once so it receives your key presses.

Things to know:
- There is **no sound** in the browser version.
- It can feel slightly laggy compared with playing on a computer.
- GitHub gives personal accounts a free monthly allowance of Codespaces hours. To save it, stop the codespace when you're done: go to [github.com/codespaces](https://github.com/codespaces), click **⋯** next to it, and choose **Stop codespace**.

## How to play

### Controls

| Key | Action |
|---|---|
| **W A S D** or **arrow keys** | Move |
| **E** | Pick up from a station, or use your item on a nearby pet |
| **Space** | Drop the item you're holding |
| **Enter** | Start the next shift |
| **1**, **2**, **3** | Buy an upgrade between shifts |
| **Esc** | Pause |
| **M** | Music on or off |
| **F11** | Fullscreen on or off |

### Rules

- **Shifts and goals:** the first shift's goal is $100, and each later shift's goal is $50 higher. Your money carries over from shift to shift, but you have to earn each shift's goal during that shift.
- **Getting paid:** every pet has care bars. A customer pays less for each part of a bar you leave unfilled, and a pet's overall condition also affects the payment.
- **Upgrades** (between shifts that you pass):
  - **1** Extra time: +15 seconds per shift, $60
  - **2** Premium supplies: customers pay 10% more, $90
  - **3** Safety net: blocks one bull hit, $75
- **What unlocks when:**

  | Shift | New pets | New care stations |
  |---|---|---|
  | 1 | Dogs, cats | — |
  | 2 | Sheep | Bathing |
  | 3 | Raccoons | Grooming |
  | 4 | Chickens | Medical care, red muleta |

- **Trouble to watch for:**
  - **Raccoons** steal fun from other pets.
  - **Sheep** drop wool. Pick it up and carry it to the bin.
  - **Chicken eggs** hatch. Stepping on one costs you $25.
  - **The bull** can show up in later shifts and chase pets. Grab the red muleta from the wall to lure it out and protect your money.
  - **Obstacles** block your path.

## Troubleshooting

- **`mvn` or `java` is "not recognized" or "command not found":** the install didn't finish, or the terminal was open before you installed. Close the terminal, open a new one, and try again. On Windows, check that Maven's `bin` folder is in your `Path`.
- **"release version 17 not supported":** your Java is too old. Install Java 17 or newer.
- **The game doesn't respond to keys:** click the game window once so it has focus.
- **No sound:** press **M** to turn music on. The browser version never has sound.
