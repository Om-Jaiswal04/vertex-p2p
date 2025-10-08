package BitTorrent;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class Peer {

    private final String peerId;
    private final int serverPort;
    private final TorrentFile torrentFile;
    private final PieceManager pieceManager;
    private final String originalFilePath; // For seeding

    /**
     * New constructor that accepts a TorrentFile object directly.
     * This allows the PeerShell to create Peer instances on the fly.
     */
    public Peer(int port, TorrentFile torrentFile, String sharedFilePath) throws Exception {
        this.peerId = "Peer" + port;
        this.serverPort = port;
        this.originalFilePath = sharedFilePath;
        this.torrentFile = torrentFile; // Directly use the provided object
        this.pieceManager = new PieceManager(this.torrentFile);
    }

    public void start(boolean isSeeder) {
        if (isSeeder) {
            pieceManager.setAsSeeder(originalFilePath);
            System.out.println("Background task started: Seeding '" + torrentFile.getFileName() + "'");
        } else {
            System.out.println("Background task started: Downloading '" + torrentFile.getFileName() + "'");
        }

        // Start the server thread to handle uploads
        new Thread(new PeerServer()).start();

        // A seeder must also contact the tracker to register itself.
        // A leecher runs the full client to download.
        if (isSeeder) {
            new Thread(() -> getPeersFromTracker()).start();
        } else if (!pieceManager.isComplete()) {
            new Thread(new PeerClient()).start();
        }
    }

    @SuppressWarnings("unchecked")
    private List<PeerInfo> getPeersFromTracker() {
        // This method now prints to the shell, so we remove the initial print statement
        // to avoid clutter.
        try {
            String[] trackerAddress = torrentFile.getTrackerUrl().split(":");
            try (Socket socket = new Socket(trackerAddress[0], Integer.parseInt(trackerAddress[1]));
                 ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                 ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

                out.writeObject("REGISTER"); // Use REGISTER for peer updates
                out.writeObject(torrentFile.getInfoHash());
                out.writeObject(new PeerInfo("127.0.0.1", this.serverPort));

                return (List<PeerInfo>) in.readObject();
            }
        } catch (Exception e) {
            System.err.println("Cannot connect to tracker: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    // The main method has been removed, as PeerShell.java is the new entry point.

    // --- INNER CLASSES FOR NETWORKING ---

    private class PeerClient implements Runnable {
        @Override
        public void run() {
            Random random = new Random();
            while (!pieceManager.isComplete()) {
                List<PeerInfo> allPeers = getPeersFromTracker();
                PeerInfo myInfo = new PeerInfo("127.0.0.1", serverPort);
                List<PeerInfo> peers = allPeers.stream()
                        .filter(p -> !p.equals(myInfo))
                        .collect(Collectors.toList());

                if (peers.isEmpty()) {
                    System.out.println("No other peers found for '" + torrentFile.getFileName() + "'. Retrying...");
                    try { Thread.sleep(30000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    continue;
                }

                System.out.println("Found " + peers.size() + " other peers. Starting downloads for '" + torrentFile.getFileName() + "'.");
                ExecutorService executor = Executors.newFixedThreadPool(10);
                Integer pieceIndex;
                while ((pieceIndex = pieceManager.getPieceToDownload()) != null) {
                    final int index = pieceIndex;
                    PeerInfo targetPeer = peers.get(random.nextInt(peers.size()));
                    executor.submit(() -> downloadPiece(targetPeer, index));
                }

                executor.shutdown();
                try {
                    executor.awaitTermination(5, TimeUnit.MINUTES);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (pieceManager.isComplete()) {
                System.out.println("\nDownload complete for '" + torrentFile.getFileName() + "'! File saved as: " + pieceManager.getOutputFilePath());
                System.out.print("> "); // Reprint the prompt
            }
        }

        private void downloadPiece(PeerInfo peer, int pieceIndex) {
            if (pieceManager.havePiece(pieceIndex)) return;
            try (Socket socket = new Socket(peer.getAddress(), peer.getPort());
                 DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                 DataInputStream in = new DataInputStream(socket.getInputStream())) {
                socket.setSoTimeout(10000);
                out.writeInt(pieceIndex);
                int pieceSize = torrentFile.getPieceSize();
                long fileSize = torrentFile.getFileSize();
                int lastPieceSize = (int)(fileSize % pieceSize);
                if (lastPieceSize == 0 && fileSize > 0) lastPieceSize = pieceSize;
                int currentPieceSize = (pieceIndex == torrentFile.getNumPieces() - 1) ? lastPieceSize : pieceSize;
                byte[] pieceData = new byte[currentPieceSize];
                in.readFully(pieceData);
                pieceManager.pieceCompleted(pieceIndex, pieceData);
            } catch (IOException e) {
                System.err.println("Failed to download piece " + pieceIndex + " from " + peer + ". Re-queuing.");
                pieceManager.requeuePiece(pieceIndex);
            }
        }
    }

    private class PeerServer implements Runnable {
        @Override
        public void run() {
            try (ServerSocket serverSocket = new ServerSocket(serverPort)) {
                // We make the initial listening message silent to keep the shell clean.
                // System.out.println(peerId + " listening on port " + serverPort + " for uploads.");
                while (true) {
                    new Thread(new Uploader(serverSocket.accept())).start();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private class Uploader implements Runnable {
        private final Socket clientSocket;
        Uploader(Socket socket) { this.clientSocket = socket; }
        @Override
        public void run() {
            try (DataInputStream in = new DataInputStream(clientSocket.getInputStream());
                 DataOutputStream out = new DataOutputStream(clientSocket.getOutputStream())) {
                int pieceIndex = in.readInt();
                byte[] pieceData = pieceManager.getPieceData(pieceIndex);
                if (pieceData != null) {
                    out.write(pieceData);
                    System.out.println("\nUploaded piece " + pieceIndex + " of '" + torrentFile.getFileName() + "' to peer " + clientSocket.getRemoteSocketAddress());
                    System.out.print("> "); // Reprint the prompt after an upload
                }
            } catch (IOException e) { /* Ignore */ }
        }
    }
}