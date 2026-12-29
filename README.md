# Game Solution Algorithm (Console)

🔗 **[Web demo](https://aesaglik.com/projects/launch/PathExplorerGame)**: a playable React version of the game. The solving algorithm, which is the main goal of this project, is written in Java and lives in this repo.

🎮 **[JavaFX version](https://github.com/AhmetEminSaglik/GameSolution-With-FXML)**: the same game with a desktop interface.

A console program that finds every solution of a puzzle game on an N x N board. You can also play the game yourself. I first wrote and compared the solving algorithms here, then moved them to the JavaFX version.

![Second algorithm on a 6x6 board](https://raw.githubusercontent.com/AhmetEminSaglik/GameSolution-Algorithm-Console/04dc3961aecae9d5ee4c6241f525c841987d29ce/images%20%20of%20results/6%20lik%20second%20solution%20tamm.png)

## The game

Start on any square of the board and visit every square once. You move by jumping over 2 squares in a straight line or 1 square diagonally. The game ends when there is no legal move left. A game is solved when all squares are visited.

## The algorithms

- **First solution (combination):** tries every legal move and goes back from each dead end.
- **Second solution (forward ways):** before each move, counts how many free squares the next square leads to. It prefers narrow paths first and detects dead ends early, so it goes back much less often.
- **Third solution:** a newer solver, also in the menu.

The first and the second find the same number of solutions. My measurements from the first version of the project:

| Board | Solutions | First solution | Second solution |
|---|---|---|---|
| 5x5 | 12,400 | 2.9 s | 1.1 s |
| 6x6 | 8,250,272 | 6 h 35 min | 14 min 23 s |

The algorithms are in `src/game/gamerepo/player/robot/solution`.

The solutions can be saved to PostgreSQL. A long run of the second algorithm can also save checkpoints.

## Technologies

Java 21, Maven, PostgreSQL (optional), Docker

## Run

You need JDK 21 and Maven.

```
git clone https://github.com/AhmetEminSaglik/GameSolution-Algorithm-Console.git
cd GameSolution-Algorithm-Console
mvn package -DskipTests
java -jar target/game-solution-algorithm.jar --save=none
```

Enter the board size, choose the robot and then an algorithm. Start with 5x5, because larger boards take much longer. The 6x6 board can take hours with the first solution.

**With the database:** start PostgreSQL first. The tables are created on the first start.

```
docker compose up -d
java -jar target/game-solution-algorithm.jar --save=flat
```

## Screenshots

From the first version of the project:

<table>
<tr><td width="50%"><img src="https://raw.githubusercontent.com/AhmetEminSaglik/GameSolution-Algorithm-Console/04dc3961aecae9d5ee4c6241f525c841987d29ce/images%20%20of%20results/6%20lik%20first%20solution%20tamm.png" alt="First solution on a 6x6 board"><br>First solution on a 6x6 board</td><td width="50%"><img src="https://raw.githubusercontent.com/AhmetEminSaglik/GameSolution-Algorithm-Console/04dc3961aecae9d5ee4c6241f525c841987d29ce/images%20%20of%20results/5%20lik%20birinci%20ve%20ikinci%20cozumlerin%20suresi%20ve%20roundCounter%20degeri.png" alt="5x5 board: first and second solution"><br>5x5 board: first (left) and second (right) solution</td></tr>
</table>

## More details (in Turkish)

- [Pseudocode of the second algorithm](sozde-kod.md)
- [Saving solutions](PERSISTENCE.md)
- [Checkpoints](CHECKPOINT.md)
- [Running on a server](server/README.md)
