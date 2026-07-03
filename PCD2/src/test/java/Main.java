import java.util.Scanner;

import javax.swing.SwingUtilities;

import Client.Player;
import Client.Team;
import GameState.GameHandler;
import Game_GUI.GameView;

public class Main {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            runAdvancedScenarioMode(scanner, args);
        }
    }

    private static void runAdvancedScenarioMode(Scanner scanner, String[] args) {
        int numberOfTeams = args.length > 1 ? parseInt(args[1], "numero de equipas") : readInt(scanner, "Digite o numero de equipas: ");
        int playersPerTeam = args.length > 2 ? parseInt(args[2], "numero de jogadores por equipa") : readInt(scanner, "Digite o numero de jogadores por equipa: ");
        int numberOfQuestions = args.length > 3 ? parseInt(args[3], "numero de perguntas") : readInt(scanner, "Digite o numero de perguntas para o jogo: ");

        if (numberOfTeams <= 0 || playersPerTeam <= 0 || numberOfQuestions <= 0) {
            System.out.println("Valores inválidos: equipas, jogadores e perguntas devem ser maiores que 0.");
            return;
        }

        System.out.println("\nCriando " + numberOfTeams + " equipa(s) com " + playersPerTeam + " jogador(es) cada...");
        System.out.println("Total de janelas de jogo: " + (numberOfTeams * playersPerTeam) + "\n");

        GameHandler sharedGameHandler;
        try {
            sharedGameHandler = new GameHandler(1, 1, numberOfQuestions);
            sharedGameHandler.start();
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return;
        }

        for (int teamId = 1; teamId <= numberOfTeams; teamId++) {
            Player[] players = new Player[playersPerTeam];

            for (int playerId = 1; playerId <= playersPerTeam; playerId++) {
                players[playerId - 1] = new Player(teamId, playerId);
            }

            Team team = new Team(teamId, players);
            sharedGameHandler.registerTeam(team);

            for (Player player : players) {
                final Player currentPlayer = player;
                final int finalTeamId = teamId;
                final int finalPlayerId = player.getPlayerId();

                SwingUtilities.invokeLater(() -> {
                    new GameView(sharedGameHandler, currentPlayer);
                    System.out.println("GUI iniciada para Equipa " + finalTeamId + " - Jogador " + finalPlayerId);
                });

                sleep(200); // Small delay between window launches
            }
        }

        System.out.println("Todas as janelas de jogo foram lançadas.");
    }



    private static int readInt(Scanner scanner, String prompt) {
        System.out.print(prompt);
        while (!scanner.hasNextInt()) {
            System.out.print("Valor inválido. Tenta novamente: ");
            scanner.next();
        }
        int value = scanner.nextInt();
        scanner.nextLine();
        return value;
    }

    private static int parseInt(String value, String fieldName) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            System.out.println("Valor inválido para " + fieldName + ": " + value);
            return 0;
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

}
