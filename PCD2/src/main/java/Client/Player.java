package Client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;


public class Player extends Thread implements Serializable {
    private final int Pid;
    private final int teamid;
    private int score = 0;
    private int scoreLastRound = 0;
    private String hostAddress;
    private int hostPort;


    public Player(int teamid, int id) {
        this.Pid = id;
        this.teamid = teamid;
        setName("Team" + teamid + "-Player" + id);
    }


    //Apenas usada para debug, para identificar o jogador 
    private String getIdentityLabel() {
        return "[" + getName() + "]";
    }

    public int getTeamid(){
        return teamid;
    }

    public int getPlayerId() {
        return Pid;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getScoreLastRound() {
        return scoreLastRound;
    }

    public void setScoreLastRound(int scoreLastRound) {
        this.scoreLastRound = scoreLastRound;
    }


    public void configureConnection(String hostAddress, int hostPort) {
        this.hostAddress = hostAddress;
        this.hostPort = hostPort;
    }

    @Override
    public void run() {
        System.out.println(getIdentityLabel() + " A ligar ao host " + hostAddress + ":" + hostPort);
        try (Socket socket = new Socket(hostAddress, hostPort);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {
            out.writeObject(this);
            out.flush();
            String confirmation = (String) in.readObject();
            while (true) {
                try {
                    String message = (String) in.readObject();
                    System.out.println(getIdentityLabel() + " " + message);
                } catch (ClassNotFoundException | IOException e) {
                    System.err.println(getIdentityLabel() + " Erro ao ler mensagem: " + e.getMessage());
                    break;
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println(getIdentityLabel() + " Falha ao conectar ao host: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Uso: java Player <IP> <PORT> <teamId> <playerId>");
            System.out.println("Exemplo: java Player localhost 8080 1 101");
            return;
        }
        
        try {
            String ip = args[0];
            int port = Integer.parseInt(args[1]);
            int teamId = Integer.parseInt(args[2]);
            int playerId = Integer.parseInt(args[3]);
            
            Player player = new Player(teamId, playerId);
            player.configureConnection(ip, port);
            player.start();
            player.join();
        } catch (NumberFormatException e) {
            System.err.println("Erro: PORT, teamId and playerId must be integers");
        } catch (InterruptedException e) {
            System.err.println("Player thread interrupted: " + e.getMessage());
        }
    }
}

