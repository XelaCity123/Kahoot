package Synchronization;

public class ModifiedCountdownLatch {
    private int count;
    private final int bonusFactor;
    private int bonusCount;
    private final int waitPeriod;

    public ModifiedCountdownLatch(int bonusFactor, int bonusCount, int waitPeriod, int count) {
        this.count = count;
        this.bonusFactor = bonusFactor;
        this.bonusCount = bonusCount;
        this.waitPeriod = waitPeriod;
        startTimer();
    }

    //Reduz o contador da latch e devolve o fator de pontuação associado ao jogador fazendo com que estes recebam um bónus

    public synchronized int countdown(){
        if(count <= 0)
            return 1;
        int factor;
        if(bonusCount > 0){
            factor = bonusFactor;
            bonusCount--;
        } else {
            factor = 1;
        }
        count--;
        if(count == 0){
            notifyAll();
        }
        return factor;
    }

//Coloca a thread em espera até que o count acabe.

    public synchronized void await() throws InterruptedException {
        while(count > 0) {
            wait();
        }
    }

    //Inicia um temporizador para libertar automaticamente a latch após um determinado tempo.
    private void startTimer(){
        Thread timer = new Thread(() -> {
            try {
                Thread.sleep(waitPeriod);
                synchronized (this) {
                    if(count > 0) {
                        count = 0;
                        notifyAll();
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        timer.setDaemon(true);
        timer.start();
    }
}
