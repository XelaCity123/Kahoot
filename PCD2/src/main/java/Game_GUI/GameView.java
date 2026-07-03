package Game_GUI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import Client.Player;
import Client.Team;
import GameState.GameHandler;
import Question.Question;

public class GameView extends JFrame {

    private final JTable table;
    private final DefaultTableModel tableModel;
    private final Player currentPlayer;
    private JLabel timerLabel;


    public GameView(GameHandler gameHandler, Player currentPlayer) {
        this.currentPlayer = currentPlayer;

        setTitle("Kahoot");
        setSize(1100, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tableModel = new DefaultTableModel();
        tableModel.addColumn("Equipa");
        tableModel.addColumn("Jogador");
        tableModel.addColumn("Pontos");
        tableModel.addColumn("Última Ronda");

        table = new JTable(tableModel);

        refreshTable(gameHandler);
        updateUI(gameHandler);
        setVisible(true);
        startQuestionWatcher(gameHandler);
        startTimerView(gameHandler);
    }

    private void updateUI(GameHandler gameHandler) {
        getContentPane().removeAll();
        setLayout(new BorderLayout());

        Question actual = gameHandler.getCurrentQuestion();
        Player displayedPlayer = resolveDisplayedPlayer(gameHandler);

        if (actual == null) {
            showEndGame(gameHandler);
            return;
        }

        JPanel NorthPanel = new JPanel(new GridLayout(3, 1));
        NorthPanel.setBackground(Color.WHITE);

        JLabel lbStatus = new JLabel(
                "Equipa: " + displayedPlayer.getTeamid() + " | Jogador: " + displayedPlayer.getPlayerId() +
                        " | Pergunta " + gameHandler.getCurrentQuestionNumber() + " de " + gameHandler.getNumberOfQuestions(),
                SwingConstants.CENTER);

        JLabel lbQuestion = new JLabel(
                "<html><body style='width: 600px; text-align: center'>" + actual.getQuestion() + "</body></html>",
                SwingConstants.CENTER);

        lbQuestion.setFont(new Font("Arial", Font.BOLD, 22));

        timerLabel = new JLabel(
                "Tempo restante: " + gameHandler.getRemaningTime() + "s",
                SwingConstants.CENTER
        );

        NorthPanel.add(lbStatus);
        NorthPanel.add(timerLabel);
        NorthPanel.add(lbQuestion);
        add(NorthPanel, BorderLayout.NORTH);

        JPanel answerPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        answerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        Color[] colors = {
                new Color(226, 27, 60),
                new Color(19, 104, 206),
                new Color(216, 158, 0),
                new Color(38, 137, 12)
        };

        for (int i = 0; i < actual.getOptions().size(); i++) {
            String textOption = actual.getOptions().get(i);
            int index = i;

            JButton btn = new JButton(textOption);
            btn.setBackground(i < colors.length ? colors[i] : Color.GRAY);
            btn.setForeground(Color.WHITE);
            btn.setFont(new Font("Arial", Font.BOLD, 18));

            btn.addActionListener((@SuppressWarnings("unused") java.awt.event.ActionEvent e) -> {

                int observedIndex =
                        gameHandler.getCurrentQuestionIndex();

                // mostrar logo waiting screen
                showWaitingScreen(textOption, gameHandler);

                // processar resposta noutra thread
                Thread answerThread = new Thread(() -> {

                    if (gameHandler.isTeamQuest()) {

                        gameHandler.teamQuestion(
                                currentPlayer,
                                index
                        );

                    } else {

                        gameHandler.submitAnswerAndMaybeAdvance(
                                currentPlayer,
                                index
                        );
                    }

                    SwingUtilities.invokeLater(() -> {
                        refreshTable(gameHandler);
                    });

                });

                answerThread.setDaemon(true);
                answerThread.start();

            });

            answerPanel.add(btn);
        }

        add(answerPanel, BorderLayout.CENTER);

        // --- Tabela ---
        add(new JScrollPane(table), BorderLayout.EAST);

        revalidate();
        repaint();
    }

    private Player resolveDisplayedPlayer(GameHandler gameHandler) {
        if (currentPlayer != null) {
            Player resolved = gameHandler.resolvePlayer(currentPlayer);
            if (resolved != null) {
                return resolved;
            }
            return currentPlayer;
        }
        return new Player(0, 0);
    }

    private void refreshTable(GameHandler gameHandler) {
        tableModel.setRowCount(0);

        // Prefer showing teams with their players to make multi-team view clear
        List<Team> teams = gameHandler.getTeams();
        if (teams != null && !teams.isEmpty()) {
            for (Team team : teams) {
                Player[] teamPlayers = team.getPlayers();
                if (teamPlayers == null) continue;
                for (Player p : teamPlayers) {
                    tableModel.addRow(new Object[]{team.getId(), p.getPlayerId(), p.getScore(), p.getScoreLastRound()});
                }
            }
            return;
        }

        // Fallback: show registered players or at least the current player
        List<Player> roster = new ArrayList<>(gameHandler.getPlayers());
        if (roster.isEmpty() && currentPlayer != null) {
            roster.add(currentPlayer);
        }

        for (Player player : roster) {
            tableModel.addRow(new Object[]{player.getTeamid(), player.getPlayerId(), player.getScore(), player.getScoreLastRound()});
        }
    }

    private void refreshTableWithTeamTotals(GameHandler gameHandler) {
        tableModel.setRowCount(0);
        
        List<Team> teams = gameHandler.getTeams();
        if (teams != null && !teams.isEmpty()) {
            for (Team team : teams) {
                int teamTotal = 0;
                Player[] teamPlayers = team.getPlayers();
                if (teamPlayers != null) {
                    for (Player p : teamPlayers) {
                        teamTotal += p.getScore();
                    }
                }
                tableModel.addRow(new Object[]{"Team " + team.getId(), "Total", teamTotal, "-"});
            }
        }
    }

    private void showWaitingScreen(String answer, GameHandler gameHandler) {

        getContentPane().removeAll();

        getContentPane().setBackground(
                new Color(19, 104, 206)
        );

        setLayout(new BorderLayout());

        String text;

        // perguntas de equipa
        if (gameHandler.isTeamQuest()) {

            text =
                    "<html><center>" +
                            "Resposta enviada!<br><br>" +

                            "<h2>" + answer + "</h2>" +

                            "A aguardar os restantes jogadores da equipa..." +

                            "</center></html>";
        }

        // perguntas individuais
        else {

            text =
                    "<html><center>" +
                            "Resposta enviada!<br><br>" +

                            "<h2>" + answer + "</h2>" +

                            "A aguardar os restantes jogadores..." +

                            "</center></html>";
        }

        JLabel lbl = new JLabel(text);

        lbl.setForeground(Color.WHITE);

        lbl.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        lbl.setVerticalAlignment(
                SwingConstants.CENTER
        );

        lbl.setFont(
                new Font("Arial", Font.BOLD, 24)
        );

        JPanel panel =
                new JPanel(new BorderLayout());

        panel.setOpaque(false);

        panel.add(lbl, BorderLayout.CENTER);

        add(panel, BorderLayout.CENTER);

        add(new JScrollPane(table), BorderLayout.EAST);

        revalidate();
        repaint();
    }

    private void startQuestionWatcher(GameHandler gameHandler) {
        Thread watcher = new Thread(() -> {
            // Wait at the start barrier for all players to be ready
            try {
                gameHandler.waitAtStartBarrier();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }

            int observed = gameHandler.getCurrentQuestionIndex();

            while (!gameHandler.getGameEnd()) {

                gameHandler.waitForQuestionAdvance(observed);

                observed = gameHandler.getCurrentQuestionIndex();

                SwingUtilities.invokeLater(() -> {
                    refreshTable(gameHandler);
                    updateUI(gameHandler);
                });
            }

        });

        watcher.setDaemon(true);
        watcher.start();
    }



    private void startTimerView(GameHandler gameHandler){

        Thread timer = new Thread(() -> {
           while(!gameHandler.getGameEnd()){

               SwingUtilities.invokeLater(() -> {
                   if(timerLabel!=null){
                       timerLabel.setText("Tempo restante: " + gameHandler.getRemaningTime() + "s");
                   }
               });
               try{
                   Thread.sleep(1000);
               }catch (InterruptedException e){
                   Thread.currentThread().interrupt();
                   break;
               }
           }

        });
        timer.setDaemon(true);
        timer.start();
    }

    private void showEndGame(GameHandler gameHandler) {
        getContentPane().removeAll();
        setLayout(new BorderLayout());

        StringBuilder resultado = new StringBuilder("<html><center><h1>Fim do Jogo!</h1><br>");

        // Mostrar pontuação por equipa
        List<Team> teams = gameHandler.getTeams();

        for (Team team : teams) {
            int totalScore = 0;

            Player[] players = team.getPlayers();

            if (players != null) {
                for (Player p : players) {
                    totalScore += p.getScore();
                }
            }

            resultado.append("Equipa ").append(team.getId()).append(": ").append(totalScore).append(" pontos<br><br>");
        }

        resultado.append("</center></html>");

        JLabel end = new JLabel(resultado.toString(),SwingConstants.CENTER);
        end.setFont(new Font("Arial", Font.BOLD, 30));

        add(end, BorderLayout.CENTER);

        revalidate();
        repaint();
    }
}
