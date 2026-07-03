package Server;

import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import Client.Player;
import Client.Team;
import GameState.GameHandler;
import Game_GUI.GameView;
import Synchronization.ModifiedCyclicBarrier;

public class Host {
    public final int PORT = 8080;
    int totalPlayersExpected;
    private int numberOfQuestions;
    final AtomicInteger connectedPlayers = new AtomicInteger(0);
    final List<AcceptClient> connectedClients = new ArrayList<>();
    private boolean gameStarted = false;
    private GameHandler gameHandler;
    private ModifiedCyclicBarrier starterBarrier;

    public void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Uso: java Host <numberOfTeams> <numberOfPlayers> <numberOfQuestions>");
            System.out.println("Exemplo: java Host 4 5 10");
            return;
        }
        
        try {
            int numberOfTeams = Integer.parseInt(args[0]);
            int numberOfPlayers = Integer.parseInt(args[1]);
            int numberOfQuestions = Integer.parseInt(args[2]);
            startHost(PORT, numberOfTeams, numberOfPlayers, numberOfQuestions);
        } catch (NumberFormatException e) {
            System.err.println("Erro: numberOfTeams, numberOfPlayers, and numberOfQuestions must be integers");
        }
    }

    public void startHost(int port, int numberOfTeams, int numberOfPlayers, int numberOfQuestionsParam){
        totalPlayersExpected = numberOfTeams * numberOfPlayers;
        numberOfQuestions = numberOfQuestionsParam;
        starterBarrier = new ModifiedCyclicBarrier(totalPlayersExpected, 10000000, () ->{
            synchronized (Host.class){
                if(!gameStarted){
                    gameStarted = true;
                    System.out.println("\n=== TODOS OS JOGADORES PRONTOS ===");
                    startGameCountdown();
                }
            }
        });
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while(true){
                Socket socket = serverSocket.accept();
                new AcceptClient(socket, this).start();
            }
        } catch (BindException e) {
            System.err.println("Não foi possível iniciar o host na porta " + port + ": endereço já em uso.");
        } catch (IOException e) {
            throw new RuntimeException("Erro ao iniciar host na porta " + port, e);
        }
    }

    public void waitForAllPlayers() {
        try {
            starterBarrier.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    //Método de informação na consola (Clientes)
    public void broadcastStatus() {
        int currentConnected = connectedPlayers.get();
        int remaining = totalPlayersExpected - currentConnected;
        String statusMessage = "Status: " + currentConnected + "/" + totalPlayersExpected + " jogadores conectados. Aguardando " + remaining + " jogadores restantes";
        
        synchronized (connectedClients) {
            for (AcceptClient client : connectedClients) {
                client.sendMessage(statusMessage);
            }
        }
    }
    
    //Apena para efeito visual da consola
    private void startGameCountdown() {
        new Thread(() -> {
          /*  for (int i = 3; i >= 1; i--) {
                String countdownMessage = "Game is starting in " + i;
                System.out.println(countdownMessage);
                
                synchronized (connectedClients) {
                    for (AcceptClient client : connectedClients) {
                        client.sendMessage(countdownMessage);
                    }
                }
                
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    System.err.println("Erro na contagem regressiva: " + e.getMessage());
                }
           }*/
            
            
            System.out.println("\n=== Create GameHandler ===");
            gameHandler = new GameHandler(numberOfQuestions);
            
            // Register all connected players with the GameHandler
            synchronized (connectedClients) {
                Map<Integer, List<Player>> teamsMap = new HashMap<>();

                for (AcceptClient client : connectedClients) {
                    Player p = client.getPlayer();
                    if (p != null) {
                        gameHandler.registerPlayer(p);
                        teamsMap.putIfAbsent(p.getTeamid(), new ArrayList<>());
                        teamsMap.get(p.getTeamid()).add(p);
                        System.out.println("Jogador registado no GameHandler: Team" + p.getTeamid() + "-Player" + p.getPlayerId());
                    }
                }

                for (Map.Entry<Integer, List<Player>> entry : teamsMap.entrySet()) {
                    int teamId = entry.getKey();
                    List<Player> players = entry.getValue();
                    Team team = new Team(teamId, players.toArray(new Player[0]));
                    gameHandler.registerTeam(team);
                    System.out.println("Equipa registada: Team" + teamId + " com " + players.size() + " jogadores");
                }

                // Initialize the start barrier after all teams are registered
                gameHandler.initializeStartBarrier();
                System.out.println("Barreira de inicio inicializada com " + gameHandler.getPlayers().size() + " jogadores");
            }
            
            // Start the GameHandler
            System.out.println("Iniciando GameHandler thread...");
            gameHandler.start();
            
            // Game started message
            String gameStartMessage = "GAME_START";
            System.out.println("\n=== JOGO INICIADO! ===\n");
            synchronized (connectedClients) {
                for (AcceptClient client : connectedClients) {
                    client.sendMessage(gameStartMessage);
                }
            }
            
            // Launch GUI windows for each player
            System.out.println("=== Lançando janelas de jogo ===");
            synchronized (connectedClients) {
                for (AcceptClient client : connectedClients) {
                    Player player = client.getPlayer();
                    if (player != null) {
                        final Player currentPlayer = player;
                        SwingUtilities.invokeLater(() -> {
                            new GameView(gameHandler, currentPlayer);
                            System.out.println("GUI iniciada para Team" + currentPlayer.getTeamid() + "-Player" + currentPlayer.getPlayerId());
                        });
                        
                        // Small delay between window launches
                        try {
                            Thread.sleep(200);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }
            System.out.println("Todas as janelas de jogo foram lançadas.\n");
        }).start();
    }
}
