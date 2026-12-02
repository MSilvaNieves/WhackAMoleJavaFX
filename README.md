# Whack-a-Mole JavaFX

A desktop Whack-a-Mole game built with Java 17 and JavaFX. The board uses layered JavaFX shapes to recreate the green turf, orange bases, and brown holes shown in the prototype image in `docs`.

## Run

From the `whackamole` directory, launch the application with Maven:

```shell
mvn javafx:run
```

Choose a difficulty, press **Start**, and click the mole when it appears. **Pause** suspends the round and changes to **Resume**; the game ends when the timer runs out or the player records three misses. The best score is displayed and saved between launches using Java Preferences.
