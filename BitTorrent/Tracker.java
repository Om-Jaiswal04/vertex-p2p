package BitTorrent;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class Tracker {
    // Maps a file identifier (file name) to its TorrentFile object
    private final Map<String, TorrentFile> fileRegistry = new ConcurrentHashMap<>();
    // Maps a file identifier (info hash) to the list of peers
    private final Map<String, List<PeerInfo>> filePeers = new ConcurrentHashMap<>();

    public void start(int port) {
        System.out.println("Tracker starting on port " + port);
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                new Thread(new PeerHandler(serverSocket.accept())).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Inside Tracker.java
    private class PeerHandler implements Runnable {
        private final Socket clientSocket;
        PeerHandler(Socket socket) { this.clientSocket = socket; }

        @Override
        public void run() {
            try (ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
                 ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream())) {

                String command = (String) in.readObject();

                // We'll keep this print statement silent for now to reduce clutter,
                // but you can re-enable it for deep debugging.
                // System.out.println("[Tracker] Received command: " + command);

                switch (command) {
                    case "SHARE": {
                        TorrentFile torrentFile = (TorrentFile) in.readObject();
                        PeerInfo peerInfo = (PeerInfo) in.readObject();

                        // --- THIS IS THE FIX ---
                        // Add the confirmation message back
                        System.out.println("[Tracker] Peer " + peerInfo + " is now sharing '" + torrentFile.getFileName() + "'");

                        fileRegistry.put(torrentFile.getFileName(), torrentFile);
                        filePeers.computeIfAbsent(torrentFile.getInfoHash(), k -> new CopyOnWriteArrayList<>()).add(peerInfo);
                        out.writeObject("File '" + torrentFile.getFileName() + "' shared successfully.");
                        break;
                    }
                    case "LIST": {
                        out.writeObject(new ArrayList<>(fileRegistry.keySet()));
                        break;
                    }
                    case "DOWNLOAD": {
                        String fileName = (String) in.readObject();
                        if (fileRegistry.containsKey(fileName)) {
                            out.writeObject(fileRegistry.get(fileName));
                        } else {
                            out.writeObject("File not found on tracker.");
                        }
                        break;
                    }
                    case "REGISTER": {
                        String fileId = (String) in.readObject();
                        PeerInfo peerInfo = (PeerInfo) in.readObject();

                        // --- THIS IS THE FIX ---
                        // Also add the confirmation for peers updating their status
                        System.out.println("[Tracker] Peer " + peerInfo + " registered for file ID " + fileId);

                        filePeers.computeIfAbsent(fileId, k -> new CopyOnWriteArrayList<>()).remove(peerInfo);
                        filePeers.get(fileId).add(peerInfo);
                        out.writeObject(new ArrayList<>(filePeers.get(fileId)));
                        break;
                    }
                }
            } catch (Exception e) {
                System.err.println("Error handling peer: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        new Tracker().start(9000);
    }
}