# Game Solution Algorithm (Console)

🔗 **[Web demo](https://aesaglik.com/projects/launch/PathExplorerGame)**: a playable React version of the game. The solving algorithm, which is the main goal of this project, is written in Java and lives in this repo.

🎮 **[JavaFX version](https://github.com/AhmetEminSaglik/GameSolution-With-FXML)**: the same game with a desktop interface.

A console program that finds the solutions of a puzzle game. You can also play the game yourself.

## The game

Start on any square of the board and visit every square once. You move by jumping over 2 squares in a straight line or 1 square diagonally. The game ends when there is no legal move left.

## The solution

The first algorithm tries every legal move. The second one gives each move a weight and leaves dead ends early. On a 6x6 board both find the same 8.25 million solutions, and the second one is about 25 times faster in my measurements.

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

Enter the board size, choose the robot and then an algorithm. Start with 5x5, because larger boards take much longer. The 6x6 board takes hours.

**With the database:** start PostgreSQL first. The tables are created on the first start.

```
docker compose up -d
java -jar target/game-solution-algorithm.jar --save=flat
```

## More details (in Turkish)

- [Pseudocode of the second algorithm](sozde-kod.md)
- [Saving solutions](PERSISTENCE.md)
- [Checkpoints](CHECKPOINT.md)
