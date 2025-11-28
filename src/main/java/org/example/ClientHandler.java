package org.example;

import lombok.Getter;

import java.io.*;
import java.net.Socket;

@Getter
public class ClientHandler implements Runnable{
    private static final int MESSAGE_MAX_LENGTH = 200;

    private Socket clientSocket;
    private Server server;
    private SocketMessageOutputStream outputStream;
    private SocketMessageInputStream inputStream;
    private String clientUsername;
    private volatile boolean shouldExit;

    public ClientHandler(Socket clientSocket, Server server) {
        this.shouldExit = false;
        this.clientSocket = clientSocket;
        this.server = server;
        try {
            this.inputStream = new SocketMessageInputStream(clientSocket.getInputStream());
            this.outputStream = new SocketMessageOutputStream(clientSocket.getOutputStream());
            this.clientUsername = inputStream.readSocketMessage().getStringData();
            broadcastMessageToAllUsers("Участник %s присоединился к чату".formatted(clientUsername));
        } catch (IOException e) {
            closeEverything();
        }
    }

    @Override
    public void run() {
        String messageFromClient;
        try {
            while (clientSocket.isConnected() && !clientSocket.isClosed() && !shouldExit){
                messageFromClient = inputStream.readSocketMessage().getStringData();
                if (messageFromClient.length() > MESSAGE_MAX_LENGTH){
                    broadcastMessage("Сообщение слишком длинное.Макимальная длина сообщения - %d символов".formatted(MESSAGE_MAX_LENGTH));
                    continue;
                }
                if (messageFromClient.equals("close")){
                    leaveChat();
                    break;
                }
                if (messageFromClient == null) {
                    closeEverything();
                    break;
                }
                broadcastMessageToAllUsers(messageFromClient);
            }
        } catch (IOException e ) {

        } finally {
            closeEverything();
        }
    }

    public void broadcastMessageToAllUsers(String message){
        server.broadcastMessageToAllUsers(message);
    }

    public void broadcastMessage(String message){
        try {
            if (clientSocket.isConnected() && !shouldExit && !clientSocket.isClosed()){
                outputStream.writeSocketMessage(new SocketMessage(message));
            }
        } catch (IOException e) {
            closeEverything();
        }
    }

    public void leaveChat(){
        server.removeClient(this);
        closeEverything();
        broadcastMessageToAllUsers("Участник %s покинул чат".formatted(clientUsername));
    }

    public void shutDownByServer(){
        try {
            broadcastMessage("Сервер разорвал соединение((");
        } finally {
            closeEverything();
        }
    }

    public void closeEverything(){
        try {
            shouldExit = true;
            if (outputStream != null){
                outputStream.close();
            }
            if (inputStream != null){
                inputStream.close();
            }
            if (clientSocket != null){
                clientSocket.close();
            }
            if (System.in != null) {
                System.in.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
