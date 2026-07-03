package GameState;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import Client.Player;
import Client.Team;
import Question.FileReader;
import Question.Question;
import Synchronization.ModifiedCountdownLatch;
import Synchronization.ModifiedCyclicBarrier;

public class GameHandler extends Thread implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int teamId;
    private final FileReader reader;
    private final List<Integer> questionOrder;
    private final List<Player> players;
    private final List<Team> teams;
    private final Map<String, Player> playerIndex;
    private Player player;
    private int numberOfQuestions;
    private int currentQuestionIndex;
    private final java.util.Set<String> answeredPlayers = new java.util.HashSet<>();
    private int time = 30;
    private final int questionTime = 25;
    private final int firstQuestionTime = 50;
    private ModifiedCountdownLatch latch;
    private final Map<Integer, Boolean> teamAnswered = new HashMap<>();
    private final Map<Integer, List<TeamAnswer>> teamAnsw = new HashMap<>();
    private final Map<Integer, ModifiedCyclicBarrier> teamBarriers = new HashMap<>();
    private ModifiedCyclicBarrier startBarrier;

    public GameHandler(int teamId, int playerId, int numberOfQuestions) {
        this(teamId, playerId, numberOfQuestions, true);
    }

    public GameHandler(int numberOfQuestions) {
        this(-1, -1, numberOfQuestions, false);
    }

    private GameHandler(int teamId, int playerId, int numberOfQuestions, boolean createPrimaryPlayer) {
        this.teamId = teamId;
        this.reader = new FileReader();
        this.reader.readFile();
        validateQuestionCount(numberOfQuestions);
        this.numberOfQuestions = numberOfQuestions;
        this.currentQuestionIndex = 0;
        this.questionOrder = buildQuestionOrder(numberOfQuestions);
        this.players = new ArrayList<>();
        this.teams = new ArrayList<>();
        this.playerIndex = new HashMap<>();

        if (createPrimaryPlayer) {
            this.player = new Player(teamId, playerId);
            registerPlayer(this.player);
        }
    }

    // Ajuda para armazenar a resposta de um jogador numa pergunta de equipa

    private static class TeamAnswer {
        Player player;
        boolean answer;

        public TeamAnswer(Player player, boolean answer) {
            this.player = player;
            this.answer = answer;
        }
    }

    //Valida se o número de perguntas pedido é válido e verifica se existem perguntas carregadas e se a quantidade

    private void validateQuestionCount(int requestedQuestions) {
        int availableQuestions = reader.getAllQuestions().size();

        if (availableQuestions == 0) {
            throw new IllegalArgumentException("Nao foi possivel iniciar o jogo: nao existem perguntas carregadas no ficheiro.");
        }

        if (requestedQuestions < 1) {
            throw new IllegalArgumentException("Nao foi possivel iniciar o jogo: o numero de perguntas tem de ser pelo menos 1.");
        }

        if (requestedQuestions > availableQuestions) {
            throw new IllegalArgumentException("Nao foi possivel iniciar o jogo: pediste " + requestedQuestions +
                    " perguntas, mas apenas existem " + availableQuestions + " no ficheiro.");
        }
    }

    //Gera uma lista com a ordem das perguntas aleatória

    private List<Integer> buildQuestionOrder(int requestedQuestions) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < reader.getAllQuestions().size(); i++) {
            order.add(i);
        }
        Collections.shuffle(order);
        return new ArrayList<>(order.subList(0, requestedQuestions));
    }

    //Regista um jogador no jogo

    public synchronized void registerPlayer(Player player) {
        if (player == null) {
            return;
        }
        String key = keyFor(player);
        if (!playerIndex.containsKey(key)) {
            players.add(player);
        }
        playerIndex.put(key, player);
    }

    //Regista uma equipa e adiciona os devidos jogadores

    public synchronized void registerTeam(Team team) {
        if (team == null) {
            return;
        }
        if (!teams.contains(team)) {
            teams.add(team);
        }
        Player[] teamPlayers = team.getPlayers();
        if (teamPlayers != null) {
            for (Player teamPlayer : teamPlayers) {
                registerPlayer(teamPlayer);
            }
        }
    }

    public synchronized void initializeStartBarrier() {
        if (startBarrier == null && players.size() > 0) {
            startBarrier = new ModifiedCyclicBarrier(players.size(), 60000, () -> {
                System.out.println("[START BARRIER] Todos os jogadores prontos! Iniciando o jogo...");
            });
        }
    }

    public void waitAtStartBarrier() throws InterruptedException {
        if (startBarrier != null) {
            System.out.println("[START BARRIER] Jogador aguardando na barreira de início...");
            startBarrier.await();
            System.out.println("[START BARRIER] Jogador passou na barreira de início!");
        }
    }

    public synchronized List<Player> getPlayers() {
        return new ArrayList<>(players);
    }

    public synchronized List<Team> getTeams() {
        return new ArrayList<>(teams);
    }

    public Player getPlayer() {
        return player;
    }

    public int getTeamId() {
        return teamId;
    }

    public int getNumberOfQuestions() {
        return numberOfQuestions;
    }

    public FileReader getReader() {
        return reader;
    }

    public synchronized int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public synchronized int getCurrentQuestionNumber() {
        return currentQuestionIndex + 1;
    }

    public synchronized int getRemaningTime() {
        return time;
    }

    public synchronized boolean getGameEnd() {
        return !hasMoreQuestions();
    }

    public boolean isTeamQuest() {
        return currentQuestionIndex % 2 == 1;
    }

    private int getPlayerPerTeam(int teamId) {
        for (Team team : teams) {
            if (team.getId() == teamId)
                return team.getPlayers().length;
        }
        return 0;
    }

    public synchronized boolean hasMoreQuestions() {
        return currentQuestionIndex < questionOrder.size();
    }

    public synchronized Question getCurrentQuestion() {
        if (!hasMoreQuestions())
            return null;

        int questionIndex = questionOrder.get(currentQuestionIndex);
        return reader.getAllQuestions().get(questionIndex);
    }

    public synchronized void incrementQuestionIndex() {
        if (currentQuestionIndex < numberOfQuestions)
            currentQuestionIndex++;
        notifyAll();
    }

    public synchronized boolean submitAnswerAndMaybeAdvance(Player activePlayer, int answerIndex) {
        return submitAnswerAndMaybeAdvance(activePlayer, answerIndex, currentQuestionIndex);
    }

    //Processa uma resposta submetida por um jogador e impede respostas repetidas

    public boolean submitAnswerAndMaybeAdvance(Player activePlayer, int answerIndex, int questionIndex) {
        String key;
        Question question;
        Player trackedPlayer;

        synchronized (this) {
            if (!hasMoreQuestions() || activePlayer == null) return false;
            if (questionIndex != currentQuestionIndex) return false;
            key = keyFor(activePlayer);

            // jogador já respondeu
            if (answeredPlayers.contains(key))
                return false;

            question = getCurrentQuestion();
            if (question == null)
                return false;
            trackedPlayer = resolvePlayer(activePlayer);

            if (trackedPlayer == null)
                trackedPlayer = activePlayer;

        }

        if (isTeamQuest()) {
            teamQuestion(activePlayer, answerIndex);
        } else {
            IndividualQuestions(activePlayer, trackedPlayer, question, answerIndex);
        }
        synchronized (this) {
            answeredPlayers.add(key);
        }
        return true;
    }

    // Resposta Individual de um jogador countdown

    private void IndividualQuestions(Player activePlayer, Player trackedPlayer, Question question, int answerIndex) {
        int factor = latch.countdown();
        if (answerIndex == question.getAnswer()) {
            int p = question.getScore() * factor;
            trackedPlayer.setScoreLastRound(p);
            trackedPlayer.setScore(trackedPlayer.getScore() + p);
        }
    }

    // Resposta de equipa com barreira

    public void teamQuestion(Player player, int answerIndex) {
        Question question = getCurrentQuestion();
        if (question == null || player == null) {
            return;
        }

        int teamId = player.getTeamid();
        boolean correct = answerIndex == question.getAnswer();
        // guardar resposta
        synchronized (teamAnsw) {
            teamAnsw.putIfAbsent(teamId, new ArrayList<>());
            teamAnsw.get(teamId).add(new TeamAnswer(player, correct));
        }
        // criar barreira da equipa
        synchronized (teamBarriers) {
            if (!teamBarriers.containsKey(teamId)) {
                int playersPerTeam = getPlayerPerTeam(teamId);

                ModifiedCyclicBarrier barrier = new ModifiedCyclicBarrier(playersPerTeam,time * 1000, () -> {
                                    calculateTeamScore(teamId, question);
                                    synchronized (teamAnswered) {
                                        teamAnswered.put(teamId, true);
                                    }
                                }
                );
                teamBarriers.put(teamId, barrier);
            }
        }

        // esperar equipa inteira
        try {
            teamBarriers.get(teamId).await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Gera uma chave unica para cada jogador

    private String keyFor(Player p) {
        if (p == null) return "";
        return p.getTeamid() + "#" + p.getPlayerId();
    }

    //Devolve a referência do jogador registado

    public synchronized Player resolvePlayer(Player template) {
        if (template == null)
            return null;

        Player tracked = playerIndex.get(keyFor(template));
        return tracked != null ? tracked : template;
    }


    //Coloca as Threads em espera até que o jogo acabe ou a pergunta seja alterada

    public synchronized void waitForQuestionAdvance(int observedIndex) {
        while (currentQuestionIndex == observedIndex && hasMoreQuestions()) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    //valida a resposta e atualiza os pontos

    public synchronized void validateQuestion(int index, Question question) {
        if (player == null || question == null)
            return;

        if (index == question.getAnswer()) {
            player.setScoreLastRound(question.getScore());
            player.setScore(player.getScore() + question.getScore());
        } else {
            player.setScoreLastRound(0);
        }
    }

    //Gere o ciclo de perguntas, o timer, a sincronização e o avanço das rondas

    @Override
    public void run() {

        // esperar até existirem jogadores registados
        while (players.size() < 2) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        while (hasMoreQuestions()) {
            int atual;
            synchronized (this) {
                atual = currentQuestionIndex;
                if (currentQuestionIndex == 0) {
                    time = firstQuestionTime;
                } else {
                    time = questionTime;
                }

// RESET TOTAL DA NOVA PERGUNTA
                answeredPlayers.clear();
                teamAnsw.clear();
                teamAnswered.clear();
                teamBarriers.clear();
// criar novo latch
                latch = new ModifiedCountdownLatch(2, 2, time * 1000, players.size());
                notifyAll();
            }
            // ciclo do temporizador
            while (time > 0 && atual == currentQuestionIndex) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                synchronized (this) {
                    // pergunta mudou entretanto
                    if (atual != currentQuestionIndex) {
                        break;
                    }
                    time--;
                    notifyAll();
                    // todos responderam antes do tempo
                    if (isTeamQuest()) {
                        boolean allTeamsEnd = true;

                        for (Team team : teams) {
                            Boolean done = teamAnswered.get(team.getId());
                            if (done == null || !done) {
                                allTeamsEnd = false;
                                break;
                            }
                        }
                        if (allTeamsEnd)
                            break;

                    } else {
                        if (!players.isEmpty() && answeredPlayers.size() >= players.size())
                            break;
                    }
                }
            }
            synchronized (this) {

                // TIMEOUT:
                // jogadores que não responderam ficam com 0 pontos nesta ronda
                for (Player p : players) {
                    String key = keyFor(p);
                    if (!answeredPlayers.contains(key))
                        p.setScoreLastRound(0);
                }
                if (currentQuestionIndex == atual && hasMoreQuestions())
                    incrementQuestionIndex();
            }
        }
    }

    //Calcula os pontos finais de uma equipa

    private void calculateTeamScore(int teamId, Question question) {
        List<TeamAnswer> answers;

        synchronized (teamAnsw) {
            answers = teamAnsw.get(teamId);
            if (answers == null || answers.isEmpty())
                return;

            // cópia para evitar concorrência
            answers = new ArrayList<>(answers);
        }
        // verificar se todos acertaram
        boolean allCorrect = true;
        for (TeamAnswer answer : answers) {
            if (!answer.answer) {
                allCorrect = false;
                break;
            }
        }
        // atribuir pontos
        for (TeamAnswer answer : answers) {
            Player tracked = resolvePlayer(answer.player);
            int points = 0;
            // só recebe pontos se acertar
            if (answer.answer) {
                points = question.getScore() * (allCorrect ? 2 : 1);
            }
            tracked.setScoreLastRound(points);
            tracked.setScore(tracked.getScore() + points);
        }
        // limpar respostas da equipa
        synchronized (teamAnsw) {
            teamAnsw.remove(teamId);
        }
    }
}
