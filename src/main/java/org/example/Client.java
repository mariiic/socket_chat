package org.example;

import lombok.Setter;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import java.util.Properties;
import java.util.Scanner;

public class Client {
    private Socket clientSocket;
    private SocketMessageOutputStream outputStream;
    private SocketMessageInputStream inputStream;
    private String username;
    @Setter
    private volatile boolean shouldExit;
    private Properties properties;

    public Client(Socket clientSocket, String username) {
        this.shouldExit = false;
        this.clientSocket = clientSocket;
        this.username = username;
        try {
            this.outputStream = new SocketMessageOutputStream(clientSocket.getOutputStream());
            this.inputStream = new SocketMessageInputStream(clientSocket.getInputStream());
        } catch (IOException e) {
            closeEverything();
        }
        properties = new Properties();
        try (InputStream inputStream = getClass().getResourceAsStream("/application.properties")) {
            if (inputStream != null) {
                properties.load(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void startMessageSender() {
        new Thread(() -> {
            Scanner scanner = new Scanner(System.in);
            String message;
            try {
                while (clientSocket.isConnected() && !clientSocket.isClosed()) {
                    message = scanner.nextLine();

                    if (clientSocket.isClosed()) break;

                    if (message.equals("close")){
                        outputStream.writeSocketMessage(new SocketMessage(message));
                        break;
                    }
                    outputStream.writeSocketMessage(new SocketMessage("[%s]: %s".formatted(username, message)));
                }
            } catch (IOException e) {
                System.out.println("[DEBUG]: IOException в потоке отправки: " + e.getMessage());
            } catch (NoSuchElementException e) {
            } finally {
                closeEverything();
                scanner.close();
            }
        }).start();
    }

    public void listenForMessage(){
        new Thread(new Runnable() {
            @Override
            public void run() {
                String messageFromChat;
                while (!shouldExit && clientSocket.isConnected() && !clientSocket.isClosed()){
                    try {
                        messageFromChat = inputStream.readSocketMessage().getStringData();
                        if (messageFromChat == null) {
                            break;
                        }
                        if (messageFromChat.equals(properties.getProperty("server.closeMessage"))) {
                            System.out.println(messageFromChat);
                            closeEverything();
                            break;
                        }
                        System.out.println(messageFromChat);
                    } catch (IOException e) {
                        break;
                    }
                }
                closeEverything();
            }
        }).start();
    }

    public void closeEverything(){
        shouldExit = true;
        try {
            if (inputStream != null){
                inputStream.close();
            }
            if (outputStream != null){
                outputStream.close();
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

    public void sendUsername(String username) {
        try {
            outputStream.writeSocketMessage(new SocketMessage(username));
        } catch (IOException e) {
            closeEverything();
        }
    }

    public static void main(String[] args) throws IOException {
        Socket socket = createSocket();
        Scanner scanner = new Scanner(System.in);
        System.out.println("enter username");
        String username = scanner.nextLine();
        Client client = new Client(socket, username);
        System.out.println("Введите команду close, чтобы выйти из чата");
        client.listenForMessage();
        client.sendUsername(username);
        client.startMessageSender();
    }

    private static Socket createSocket(){
        Socket socket;
        Scanner scanner = new Scanner(System.in);
        while (true){
            System.out.println("Введите адрес сервера, к которому хотите подключиться");
            String host = scanner.nextLine();
            System.out.println("Введите номер порта, по которому расположен сервер");
            int port = scanner.nextInt();
            scanner.nextLine();
            try {
                socket = new Socket(host, port);
                break;
            } catch (UnknownHostException e) {
                System.out.println("Невозможно подключиться к этому хосту. Попробуйте еще раз");
            } catch (IOException e) {
                System.out.println("Невозможно подключиться, так как нет доступного сервера на этом порту. Попробуйте еще раз");
            }
        }
        return socket;
    }

}

