package Synchronization;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


public class ModifiedCyclicBarrier {

    private final int waitingParties;
    private final long timeoutMillis;
    private final Runnable barrierAction;

    private int count = 0;
    private int generation = 0;
    private boolean releasedByTimeout = false;

    private final Lock lock = new ReentrantLock();
    private final Condition condition = lock.newCondition();

    public ModifiedCyclicBarrier(int waitingParties, long timeoutMillis, Runnable barrierAction) {
        if (waitingParties <= 0) {
            throw new IllegalArgumentException("Número de jogadores inválido.");
        }
        this.waitingParties = waitingParties;
        this.timeoutMillis = timeoutMillis;
        this.barrierAction = barrierAction;
    }

    // Coloca a Thread em espera até que todos respondam/haja um timeout
    public void await() throws InterruptedException {
        lock.lock();
        try {
            int currentGeneration = generation;
            // primeira thread inicia temporizador lógico da ronda
            if (count == 0) {
                releasedByTimeout = false;
            }
            count++;
            // Todos chegaram antes do timeout
            if (count == waitingParties) {
                executeBarrierAction();
                nextGeneration();
                return;
            }
            //Converte o timeout de milissegundos para nanossegundos
            long remainingNanos = timeoutMillis * 1_000_000L;
            // Mantém a thread em espera enquanto a ronda acabar
            while (currentGeneration == generation && !releasedByTimeout) {
                if (remainingNanos <= 0L) {
                    // timeout global da ronda
                    releasedByTimeout = true;
                    executeBarrierAction();
                    nextGeneration();
                    return;
                }
                // Coloca a thread em espera e atualiza o tempo
                remainingNanos = condition.awaitNanos(remainingNanos);
            }
        } finally {
            lock.unlock();
        }
    }

    //Executa a ação associada à barreira, caso exista.
    private void executeBarrierAction() {
        if (barrierAction != null) {
            barrierAction.run();
        }
    }

    //Reinicia a barreira para uma nova ronda.
    private void nextGeneration() {
        count = 0;
        generation++;
        condition.signalAll();
    }
}