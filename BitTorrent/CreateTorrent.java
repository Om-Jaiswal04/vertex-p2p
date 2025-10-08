package BitTorrent;

import java.io.*;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class CreateTorrent {
    public static final int PIECE_SIZE = 256 * 1024; // 256 KB

    public static void create(String filePath, String torrentPath, String trackerUrl) throws Exception {
        File fileToShare = new File(filePath);
        List<String> pieceHashes = new ArrayList<>();

        System.out.println("Creating torrent for: " + fileToShare.getName());

        try (InputStream in = new FileInputStream(fileToShare)) {
            byte[] buffer = new byte[PIECE_SIZE];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                byte[] actualData = new byte[bytesRead];
                System.arraycopy(buffer, 0, actualData, 0, bytesRead);
                pieceHashes.add(Utils.calculateSHA1(actualData));
            }
        }

        TorrentFile torrentFile = new TorrentFile(trackerUrl, fileToShare.getName(), fileToShare.length(), PIECE_SIZE, pieceHashes);

        try (FileOutputStream fos = new FileOutputStream(torrentPath);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(torrentFile);
        }

        System.out.println("Torrent file created successfully at: " + torrentPath);
    }
}