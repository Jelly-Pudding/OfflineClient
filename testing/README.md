# Testing

The rig starts the real game with the client in it and plays it the way a player does. It presses keys and clicks through the game's own input handlers and then asks the world and the screen what happened. Nothing here ships. The jar is built from `src/main` alone.

| Path | What it holds |
| --- | --- |
| `rig.gradle` | The gradle tasks. `build.gradle` applies it. |
| `src/java` | The rig and its suites. |
| `probe` | A small server plugin that tells the rig what the server saw. |
| `log4j.xml` | The log layout a jar run hands the game. |
| `local.properties` | Settings of your own machine. Git ignores it. |
| `plugins` | Server plugins that belong to the rig alone such as an anti cheat to test against. Git ignores it. |

## Running it

```
./gradlew rig                               every suite
./gradlew rig -Prig.filter=movement         one suite
./gradlew rig -Prig.filter="clicktp,farm"   every case whose name holds one of the words
./gradlew rig -Prig.name=mine               name the result folder
./gradlew rig -Prig.control=true            a control run
./gradlew rig -Prig.online=true             an online run
./gradlew rig -Prig.jar=true                a jar run
```

A full run takes about four hours. Most suites take a few minutes and Together an hour. The game runs in `build/run/clientGameTest` and that folder is emptied before every run. Your own `.minecraft` is never touched. The window stays small and never takes the keyboard or the mouse. Sound is off and no name outside this machine resolves.

A case that fails after the game lost its server says why the game lost it. A VPN that starts or stops whilst a run goes can reset the line to the test server even though that line never leaves this machine. The game logs such a cut as a connection reset and neither a kick nor a leave ever reads like that. The rig runs a case that was cut off once more and the summary lists it under `AGAIN`. A second player that loses the server fails the case it was in and is back on the server for the next one.

Results land in a folder under `build/rig`. It is named after the moment the run began such as `2026-11-14_15-03-06` unless you name it with `-Prig.name`. The file `build/rig/latest.txt` holds the path of the last one.

| File | What it holds |
| --- | --- |
| `summary.txt` | What passed and what failed with what the case saw. |
| `results.jsonl` | One line a case with what it measured. |
| `coverage.txt` | Which modules a case put to work and which few the rig works only in part. |
| `guard.txt` | What the anti cheat made of each move. |
| `shots` and `sheets` | A picture of every screen a case looked at. |
| `server.log` | The log of the test server. |
| `timeout.txt` | Where every thread stood when a run that hung was ended. |

## A control run

A case can pass for the wrong reason. A control run finds those. It plays the suites that prove a module with every module kept off. A case that fails there is sound and counts as passed. A case that still passes would pass whatever its module did. The run lists it as failed and it wants a harder proof.

Some cases prove what a module leaves alone such as a bed where beds are safe. A module that is off leaves it alone as well. A suite names those with `holdsBack` and a control run leaves them out. Each needs a case beside it that proves the same module at work.

A control run takes a little over an hour.

## A jar run

Every other run plays the classes gradle has just compiled. A player gets the jar. A jar run builds it and starts the game the way a launcher does. The game's own jar is untouched and the mod loader finds the built jar as a mod file with its libraries inside it. The rig goes in as a second mod file and plays the same suites. `-Prig.filter` picks among them as in any run. The game is started with the Java options its own version file has a launcher pass.

It finds what only the jar can get wrong such as a file that never went into it. Play it before a release. The Boot suite alone takes about a minute.

## A real server and a second player

Some things only show on a real server or to another player. For those the rig runs a Paper server and a second game on this machine. Tell it where a server is in `testing/local.properties`.

```
server=C:/path/to/a/paper/server
guard=NameOfAnAntiCheatPlugin
```

`server` is the folder of a Paper server for the game version the client is built for. Its newest Paper jar must have run there once. The rig never writes there. It copies the jar and its libraries to `build/rig-server` and runs the copy in offline mode on `127.0.0.1` with a fresh flat world. No account logs in. The copy runs no plugin but the rig's own. Every suite but Guard plays on a server with no anti cheat at all.

`guard` may be left out. It names anti cheats split by commas and the Guard suite plays once under each on a server of its own. A name is the start of the jar's file name. The jar is looked for among the plugins of your server and in `testing/plugins`.

Without the file the cases that need a server are left out and say why.

The single player server never checks the moves of its own host. A trick done with packets that passes there proves nothing until it has passed on the Paper server.

## An online run

A server in online mode checks who joins and wants chat signed. No real account may be used for a test. The rig plays the account services itself on `127.0.0.1` and both games and the server ask there. It lets in whoever asks and hands out chat keys it signs itself. The server checks those keys the way a real server checks real ones. It also takes the usage reports the game sends and keeps their names. Nothing leaves this machine.

An online run plays the Online suite alone and takes about four minutes. Its servers run in online mode. One refuses unsigned chat. One takes it. One only says it refuses it the way a plugin does that wants the game's warning gone. That last server needs such a plugin among the plugins of your server or in `testing/plugins`. Name it in `testing/local.properties`.

```
claims=NameOfThePlugin
```

Without the name its cases are left out and say why.

## The suites

| Suite | What it proves |
| --- | --- |
| Boot | The game reaches the title screen. It makes no sound and its window leaves the keyboard alone. Every mixin applied. The log holds no fault of the client. The game has heard what a server changed before a case looks at it. A player who is still falling when a case ends starts the next one unhurt. A case that is cut off from the server runs once more and the suite cuts the line itself to prove it. A packet that arrives in the moment a join has made the player and not yet given it an id is read without a fault. The buttons the client adds to the title screen open their screens on a real click and the recovery screen asks twice before it clears anything. A jar run also proves that the client came out of the jar. |
| Smoke | Every module switches on and off in creative and in survival and again on the server beside a second player. Every command runs. Nothing throws or logs a fault and the server kicks nobody. A module that will not switch on says why and none fills the chat. |
| Settings | Every module goes on and every setting is put through its values. A switch is flipped and a choice takes each option and a number goes to both ends of its slider. The switches and choices go round again on the server. Then every setting is changed and saved and loaded and must come back as saved. A save of an older version has to be read across. |
| Screens | The HUD and the click GUI and each tab and the HUD editor are drawn at GUI scales 2 and 4. The same goes for every other screen of the client such as the waypoints list and the inspector and the world map and the recovery screen. The screens of the client are drawn again a size larger and in the game's own font. No text leaves its box or lies over another. A piece switched on in survival has to keep off the name of a newly held item and off the action bar line. The world map has to write the name of a waypoint on a dark plate. The action bar line has to follow its part and hide with it. A player's way through the click GUI and the editor of the overlay is then played by hand with real clicks and drags and typed words. The settings of every module and of every piece of the overlay are opened under their rows in the smooth font and in the game's own and no word in them may be cut short. A name too long for its row has to run on to a second line and take a click on either. The second reading sets every choice to its longest word. The overlay list has to grow by the options of an opened piece and give the room back. The same goes for the name of every module in its panel and of every piece in the overlay list. A click that opens a row may leave no hover help lying over what it opened and the wheel has to wait whilst a slider is held. |
| Keys | A module is bound with the bind command and switched by a real press of its key or of each mouse button. A held one keeps its module on only whilst it is down. A key bound with Ctrl waits for Ctrl. No bind answers under a screen and a hold ends when its key is let go under one. Right Shift opens the click GUI and shuts it. A command typed into the real chat box runs and never goes out as chat. The command key opens the chat box with the prefix typed and Tab finishes a name there. |
| Scenarios | One case for each thing a player reported. It plays what the player did and checks what the world shows. |
| Movement | One case for each movement module in single player and again on the server. The server says where the player ended up. A real server throws out whoever hangs in the air and Flight is held there through a long climb and a run of dips and a stall of the game. |
| Combat | The modules that fight a mob or manage your gear or wall you in or get you out of harm. Both grounds. |
| World | The modules that break and place and farm. The server says which blocks stand afterwards. Both grounds. |
| Player | The modules that look after you once you are hungry or hurt or burning or dead. Both grounds. |
| Misc | The modules that change what the game shows or says or does by itself. The screen is read back. Both grounds. |
| Stations | The modules that work a screen for you such as a crafting table or an anvil or a villager. The server counts the goods. Both grounds. |
| Builders | The modules that build or dig by themselves such as a staircase or a highway or a wither. Both grounds. |
| Hunting | Each finder gets the trace it looks for built on the stage and must count it. NewChunks plays on grown land and OreProbe on a server that hides its ores. StashFinder is taken into a trial chamber of that land and may mark none of it. |
| Together | What happens once more than one module is on. Each module alone is switched on and off and must leave every option and key and what the server believes of you as it found them. Two modules that cannot run at once must switch each other off. Each category and then every module at once runs on both grounds with no fault and no kick and nothing left behind. KillAura and Nuker and Scaffold and AutoTotem and AutoArmor and Flight and AutoEat are each played beside every other module in turn and must go on working. On the server each of them plays beside forty modules that a fixed seed picks. Modules that share a hand or a slot or a cooldown or the same keys are played together on both grounds for what a player would expect of them. Every module at once is taken through a death and a trip to the Nether and every game mode and leaving and joining again. A dead player and a spectator may send no hit and no use and no dig. Each module is tried for that in a crowd and alone. Crowds of eight picked by a fixed seed run on both grounds. The time a frame takes with everything on is held against the time with nothing on and each render module is timed alone. No crowd may send the server more packets than a server puts up with. |
| Modes | A module is played through every option of the choice that decides how it does its work such as each mode of Flight or each order of Nuker. Every option has to do what the others do. Both grounds. |
| Render | A still scene is pictured before a module goes on and whilst it is on and after it went off. The module must change the picture and leave nothing behind. A module that only draws once something happens has a case of its own. XRay must draw the blocks it hides faintly once it has an opacity. |
| Goto | The goto command walks built courses and the game's own land with and without Speed and Step. Every walk arrives and none is slower than the plain walk. |
| Server | What the server learns about the game with ServerSpoof on and off. A game with no mod loader in it joins as well and the server must hold the same about both. What a second player sees of you and what happens when it is hit or followed or talked to. The modules that need an enemy play against the second player. A packet that reaches the game just before a tick or just before a frame of two ticks has to count like any other. |
| Guard | The Movement and Combat cases again under each anti cheat. It writes down what was stopped. A plain walk must not be set back and the game must end up where the server has it. |
| Online | What only a server in online mode can show. Privacy keeps chat unsigned where the server takes it and a second player still reads it. Where the server refuses an unsigned line Privacy signs from then on and sends that line again once the server has the chat session. It does the same in the middle of the signed chat of the second player. A server that only says it refuses unsigned chat is not believed. BetterChat marks a signed line of the second player and leaves an unsigned one alone. A usage report of a join reaches the account services with Privacy off and never with it on. Only an online run plays it. |
| Typed | What a player types and never meant to. Every command gets words it has never heard of and numbers far past what a number holds and the tab key is asked what comes next. Every setting is typed the same nonsense. Every module then runs with its numbers at ten times the top of the slider and at the least they take. Nothing may throw or leave the world or hold the game up. |

## Writing a case

A case is one method that gets a `Rig` and reads like the thing it proves.

```java
private void speed(Rig rig) {
    Paces plain = paces(rig);
    rig.client().enable("Speed");
    Moved moved = Motion.hold(rig, RUN_TICKS, FORWARD);
    rig.note(told(moved.across()) + " blocks against " + told(plain.sprinted()) + " at a sprint");
    rig.expect(moved.across() >= plain.sprinted() * 1.3, "Speed did not outrun a sprint");
    expectNoSetback(rig, moved);
}
```

- `rig.world()` runs server commands and asks the server what it holds. A server sends what it changed a tick later. The rig waits for the game to hear of it before a case next looks at the game or presses a key.
- `rig.client()` switches modules and changes settings and types the client's own commands.
- `rig.controls()` is the keyboard and the mouse. Mouse buttons use the game's numbers. Left is 1 and right is 3.
- `rig.until` waits for something and fails with what it waited for. `rig.expect` fails with what was seen. `rig.note` adds a measured value to the result.
- The blanket suites hurry the game to several times its pace. A module that keeps time by the clock is then out of step with the ticks. A case that proves such a module plays at the plain pace.
- `rig.frames().capture(name)` takes a picture and returns every text and box drawn in it.
- A suite resets its stage before every case. The ground and the player and every setting go back to how they began and the chat on the screen is emptied. It hands that reset to `rig.run` beside the case. A case the machine cut off from the server is then made ready and run again.
- A case of the Server suite also gets a `Duo`. `duo.server()` asks the probe what the server saw and `duo.partner()` gives the second player orders.
- The game takes its packets into the world once as a frame begins. `Incoming.of(kind)` waits until the game has read a packet and lets no tick pass. The tick after that wait runs before the packet has changed the world. `RigClock.twoTicksNext()` makes the next frame run two ticks the way a slow frame does.

Prove a new case both ways. Take the fix out and the case must fail. Put it back and it must pass.

A case never ends with the player dead. One that kills on purpose calls `Stage.revive` before it ends. A death nobody asked for fails the case.

A fault that is found and not yet fixed is marked on its case with `known` and a line on what was seen. The run then counts it as a known fault and says when the mark can come off.

## What the rig cannot see

- A real account or the real account services. An online run plays them on this machine with keys of its own.
- The turn of a real mouse. The rig sets the view and holds keys and never touches a device.
- Anything beyond this machine such as a web service. A proxy and a web hook are played against a listener on `127.0.0.1`.
- Sound. The rig runs with the volume at nought.
- Anything that needs eyes such as whether a colour is pleasant. The pictures are kept for that.
