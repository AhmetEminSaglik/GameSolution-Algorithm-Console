# Game Solution (Console)

🔗 **[Web demo](https://aesaglik.com/projects/launch/PathExplorerGame)**: a playable React version of the game. · 🎮 **[JavaFX version](https://github.com/AhmetEminSaglik/GameSolution-With-FXML)**: the same game with a user interface.

A console program that finds every solution of a puzzle game on an N x N board. This is the first version of the project: I wrote and compared the solving algorithms here, then moved them to the JavaFX version.

![Second algorithm on a 6x6 board](images%20%20of%20results/6%20lik%20second%20solution%20tamm.png)

## The game

Start on any square of the board and visit every square once. You move by jumping over 2 squares in a straight line or 1 square diagonally. The game ends when there is no legal move left. A game is solved when all squares are visited.

## The algorithms

- **First solution (combination):** tries every legal move and goes back from each dead end.
- **Second solution (forward ways):** before each move, counts how many free squares the next square leads to. It prefers narrow paths first and detects dead ends early, so it goes back much less often.

Both find the same number of solutions. My measurements:

| Board | Solutions | First solution | Second solution |
|---|---|---|---|
| 5x5 | 12,400 | 2.9 s | 1.1 s |
| 6x6 | 8,250,272 | 6 h 35 min | 14 min 23 s |

The algorithms are in `src/game/gamerepo/player/robot/solution`. The pseudocode of the second solution is in [sozde-kod.md](sozde-kod.md) (in Turkish). A third solution is in progress and is not in the menu yet.

## Technologies

Java 8, NetBeans

## Run

You need JDK 8 or newer.

```
git clone https://github.com/AhmetEminSaglik/GameSolution-Algorithm-Console.git
cd GameSolution-Algorithm-Console
javac -d out $(find src -name "*.java")
java -cp out Main.Main
```

Use Git Bash on Windows for the `find` command, or open the folder in NetBeans and run it.

The program asks for the board edge, then for the player: **1** to play yourself, **2** to let the robot solve it. The robot writes its solutions to `.txt` files in the working folder.

## Screenshots

<table>
<tr><td width="50%"><img src="images%20%20of%20results/6%20lik%20first%20solution%20tamm.png" alt="First solution on a 6x6 board"><br>First solution on a 6x6 board</td><td width="50%"><img src="images%20%20of%20results/5%20lik%20birinci%20ve%20ikinci%20cozumlerin%20suresi%20ve%20roundCounter%20degeri.png" alt="5x5 board: first and second solution"><br>5x5 board: first (left) and second (right) solution</td></tr>
</table>
