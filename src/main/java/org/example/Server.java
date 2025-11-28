package org.example;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;

public class Server {
    private ServerSocket serverSocket;
    private List<ClientHandler> clientHandlers;
    private static final int MAX_USERS_QUANTITY = 10;
    private Properties properties;


    public Server(ServerSocket serverSocket) {
        this.serverSocket = serverSocket;
        this.clientHandlers = new ArrayList<>();
        properties = new Properties();
        try (InputStream inputStream = getClass().getResourceAsStream("/application.properties")) {
            if (inputStream != null) {
                properties.load(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void startServer(){
        try {
            while (!serverSocket.isClosed()){
                Socket socket = serverSocket.accept();
                if (clientHandlers.size() >= MAX_USERS_QUANTITY) {
                    System.out.println("SERVER: Connection attempt blocked. Max clients reached.");
                    sendLimitExceededMessage(socket);
                    continue;
                }
                ClientHandler clientHandler = new ClientHandler(socket, this);
                clientHandlers.add(clientHandler);
                Thread thread = new Thread(clientHandler);
                thread.start();
            }
        } catch (IOException e) {
            closeServer();
        }
    }

    public void listenForCommand(){
        new Thread(new Runnable() {
            @Override
            public void run() {
                String command;
                Scanner scanner = new Scanner(System.in);
                while (!serverSocket.isClosed()){
                    if (scanner.hasNext()){
                        command = scanner.nextLine();
                        if (command.equals("close")){
                            closeServer();
                            break;
                        }
                    }
                }
            }
        }).start();
    }

    public synchronized void removeClient(ClientHandler clientHandler) {
        clientHandlers.remove(clientHandler);
        System.out.println("SERVER: " + clientHandler.getClientUsername() + " disconnected");
    }

    public void sendLimitExceededMessage(Socket socket) throws IOException{
        try (BufferedWriter bufferedWriter =
                     new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))) {
            bufferedWriter.write(properties.getProperty("server.limitMessage"));
            bufferedWriter.newLine();
            bufferedWriter.flush();
        } finally {
            socket.close();
        }
    }

    public void broadcastMessageToAllUsers(String message){
        for (ClientHandler clientHandler: clientHandlers){
            clientHandler.broadcastMessage(message);
        }
    }

    public void closeServer(){
        try {
            if (serverSocket != null){
                broadcastMessageToAllUsers(properties.getProperty("server.closeMessage"));
                for (ClientHandler clientHandler: clientHandlers){
                    clientHandler.closeEverything();
                }
                serverSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws IOException {
        ServerSocket socket = createServerSocket();
        Server server = new Server(socket);
        server.listenForCommand();
        server.startServer();
    }

    private static ServerSocket createServerSocket(){
        ServerSocket serverSocket;
        Scanner scanner = new Scanner(System.in);
        while (true){
            System.out.println("Введите номер порта, на котором будет запущен чат");
            try {
                int port = scanner.nextInt();
                scanner.nextLine();
                serverSocket = new ServerSocket(port);
                break;
            } catch (Exception e){
                System.out.println("Этот порт уже занят. Пожалуйста, введите другой");
                continue;
            }
        }
        return serverSocket;
    }
}
