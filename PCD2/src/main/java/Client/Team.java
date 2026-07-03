package Client;

import java.io.Serializable;

public class Team implements Serializable {
    private final int id;
    private final Player[] players;

    public Team(int id, Player[] players) {
        this.id = id;
        this.players = players;
    }
    public int getId(){
        return id;
    }

    public Player[] getPlayers(){
        return players;
    }

}
