package Server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import Client.Player;

public class AcceptClient extends Thread {
    private final Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Player player;
    private final Host host;

    public AcceptClient(Socket socket, Host host) {
        this.socket = socket;
        this.host = host;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void run() {
        System.out.println("Cliente conectado: " + socket.getInetAddress());
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            Object receivedObject = in.readObject();
            if (!(receivedObject instanceof Player)) {
                out.writeObject("ERROR: Expected Player object");
                out.flush();
                socket.close();
                return;
            }
            player = (Player) receivedObject;
            int currentConnected = host.connectedPlayers.incrementAndGet();
            String confirmation = "OK Conectado: Team" + player.getTeamid() + "-Player" + player.getPlayerId();
            out.writeObject(confirmation);
            out.flush();
            synchronized (host.connectedClients) {
                host.connectedClients.add(this);
            }

            host.broadcastStatus();
            host.waitForAllPlayers();

            while (true) {
                Thread.sleep(1000);
            }

        } catch (IOException | ClassNotFoundException | InterruptedException e) {
            System.err.println("Erro ao comunicar com cliente: " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Erro ao fechar socket: " + e.getMessage());
            }
            synchronized (host.connectedClients) {
                host.connectedClients.remove(this);
            }
        }
    }


    // Método para enviar mensagens do Host para o cliente
    public void sendMessage(String message) {
        try {
            synchronized (out) {
                out.writeObject(message);
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Erro ao enviar mensagem: " + e.getMessage());
        }
    }
}