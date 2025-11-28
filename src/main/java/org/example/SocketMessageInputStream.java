package org.example;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

public class SocketMessageInputStream extends InputStream{
    private final InputStream inputStream;

    public SocketMessageInputStream(InputStream inputStream) {
        this.inputStream = inputStream;
    }

    @Override
    public int read() throws IOException {
        return inputStream.read();
    }

    public void close() throws IOException {
        inputStream.close();
    }

    public SocketMessage readSocketMessage() throws IOException {
        byte[] lengthBytes = new byte[2];
        int bytesRead = inputStream.read(lengthBytes);
        if (bytesRead == -1) {
            throw new EOFException();
        }
        if (bytesRead < 2) {
            throw new EOFException("Incomplete length bytes: " + bytesRead);
        }
        int messageLength = (lengthBytes[0] & 0xFF) | ((lengthBytes[1] & 0xFF) << 8);
        byte[] dataBytes = new byte[messageLength];
        int totalRead = 0;
        while (totalRead < messageLength) {
            int read = inputStream.read(dataBytes, totalRead, messageLength - totalRead);
            if (read == -1) {
                throw new EOFException("Unexpected end of stream");
            }
            totalRead += read;
        }

        return new SocketMessage(lengthBytes, dataBytes);
    }
}
