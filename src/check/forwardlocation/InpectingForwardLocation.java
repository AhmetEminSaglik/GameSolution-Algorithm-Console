package check.forwardlocation;

import drone.Drone;
import game.Game;
import game.location.Direction;

import java.util.ArrayList;

public class InpectingForwardLocation {

    /** {@code direction} yonundeki kareye gidilse, oradan ilerlenebilecek yonler. */
    public ArrayList<Direction> inspectLocationAndGetAvailableSquareNumbers(Game game, Direction direction) {
        ArrayList<Direction> availableLocationList = new ArrayList<>();
        Drone drone = buildDrone(game, direction);
        for (Direction next : Direction.FORWARD) {
            if (game.getModel().isFree(drone.getLocation().getX() + next.dx, drone.getLocation().getY() + next.dy)) {
                availableLocationList.add(next);
            }
        }
        return availableLocationList;
    }

    Drone buildDrone(Game game, Direction direction) {
        Drone drone = new Drone();
        drone.getLocation().setX(game.getPlayer().getLocation().getX() + direction.dx);
        drone.getLocation().setY(game.getPlayer().getLocation().getY() + direction.dy);
        return drone;
    }
}
