package BitTorrent;

import java.util.List;
import java.util.Scanner;
import java.io.*;
import java.net.*;

public class PeerShell {
    private static int peerPort;
    private static Peer peerInstance;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.out.println("Usage: java BitTorrent.PeerShell <listening_port>");
            return;
        }
        peerPort = Integer.parseInt(args[0]);
        System.out.println("Welcome to P2P Client. Your peer is listening on port " + peerPort);
        System.out.println("Commands: share <file_path>, list, download <file_name>, exit");

        // Main command loop
        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("> ");
                String line = scanner.nextLine();
                String[] commandArgs = line.split(" ", 2);
                String command = commandArgs[0].toLowerCase();

                switch (command) {
                    case "share":
                        if (commandArgs.length > 1) {
                            shareFile(commandArgs[1]);
                        } else {
                            System.out.println("Usage: share <file_path>");
                        }
                        break;
                    case "list":
                        listFiles();
                        break;
                    case "download":
                        if (commandArgs.length > 1) {
                            downloadFile(commandArgs[1]);
                        } else {
                            System.out.println("Usage: download <file_name>");
                        }
                        break;
                    case "exit":
                        System.out.println("Exiting...");
                        return;
                    default:
                        System.out.println("Unknown command.");
                }
            }
        }
    }

    private static void shareFile(String filePath) {
        try {
            // This reuses your existing CreateTorrent and Peer logic
            File file = new File(filePath);
            if (!file.exists()) {
                System.out.println("Error: File not found at " + filePath);
                return;
            }

            String torrentFileName = file.getName() + ".torrent";
            // Create a temporary torrent file object in memory
            CreateTorrent.create(filePath, torrentFileName, "localhost:9000");

            // Load the created torrent to get its data
            TorrentFile torrentFile;
            try (FileInputStream fis = new FileInputStream(torrentFileName); ObjectInputStream ois = new ObjectInputStream(fis)) {
                torrentFile = (TorrentFile) ois.readObject();
            }
            new File(torrentFileName).delete(); // Clean up temp file

            // Tell the tracker about this new file
            try (Socket socket = new Socket("localhost", 9000);
                 ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                 ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

                out.writeObject("SHARE");
                out.writeObject(torrentFile);
                out.writeObject(new PeerInfo("127.0.0.1", peerPort));
                System.out.println((String) in.readObject());
            }

            // Start a seeder instance for this file in the background
            new Peer(peerPort, torrentFile, filePath).start(true);

        } catch (Exception e) {
            System.err.println("Error sharing file: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void listFiles() {
        try (Socket socket = new Socket("localhost", 9000);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

            out.writeObject("LIST");
            List<String> fileNames = (List<String>) in.readObject();
            System.out.println("Available files:");
            if (fileNames.isEmpty()) {
                System.out.println("(None)");
            } else {
                for (String name : fileNames) {
                    System.out.println("- " + name);
                }
            }
        } catch (Exception e) {
            System.err.println("Error getting file list: " + e.getMessage());
        }
    }

    private static void downloadFile(String fileName) {
        try (Socket socket = new Socket("localhost", 9000);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

            out.writeObject("DOWNLOAD");
            out.writeObject(fileName);

            Object response = in.readObject();
            if (response instanceof TorrentFile) {
                TorrentFile torrentFile = (TorrentFile) response;
                System.out.println("Torrent data received for '" + fileName + "'. Starting download...");
                // Start a downloader instance for this file in the background
                new Peer(peerPort, torrentFile, null).start(false);
            } else {
                System.out.println("Error: " + (String) response);
            }
        } catch (Exception e) {
            System.err.println("Error downloading file: " + e.getMessage());
        }
    }
}
