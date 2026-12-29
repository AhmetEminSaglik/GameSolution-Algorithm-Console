package game.gamerepo.player;

import game.location.Direction;

public interface UpdateableVistedDirection {

    void updateVisitedDirection(boolean sealOrUnseal,int step, Direction direction);
}
