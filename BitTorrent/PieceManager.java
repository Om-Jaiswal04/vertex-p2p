package BitTorrent;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class PieceManager {
    private final TorrentFile torrentFile;
    private final BitSet havePieces;
    private final File outputFile;
    private final File stateFile;
    private final Queue<Integer> neededPieces = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean isComplete = new AtomicBoolean(false);
    private String originalFilePath; // For seeders

    public PieceManager(TorrentFile torrent) {
        this.torrentFile = torrent;
        this.outputFile = new File("download_" + torrent.getFileName());
        this.stateFile = new File("download_" + torrent.getFileName() + ".state");
        this.havePieces = new BitSet(torrent.getNumPieces());

        loadState();

        if (this.havePieces.cardinality() != torrent.getNumPieces()) {
            isComplete.set(false);
            for (int i = 0; i < torrent.getNumPieces(); i++) {
                if (!havePieces.get(i)) {
                    neededPieces.add(i);
                }
            }
        } else {
            isComplete.set(true);
        }
    }

    public synchronized Integer getPieceToDownload() {
        return neededPieces.poll();
    }

    public synchronized void requeuePiece(int pieceIndex) {
        if (!havePieces.get(pieceIndex)) {
            neededPieces.add(pieceIndex);
        }
    }

    public synchronized void pieceCompleted(int pieceIndex, byte[] data) {
        // 1. Verify the hash
        String expectedHash = torrentFile.getPieceHashes().get(pieceIndex);
        String actualHash = Utils.calculateSHA1(data);

        if (!expectedHash.equals(actualHash)) {
            System.err.println("HASH MISMATCH for piece " + pieceIndex + ". Re-queuing.");
            requeuePiece(pieceIndex);
            return;
        }

        // 2. Save the piece to disk
        try (RandomAccessFile raf = new RandomAccessFile(outputFile, "rw")) {
            raf.seek((long) pieceIndex * torrentFile.getPieceSize());
            raf.write(data);
        } catch (IOException e) {
            System.err.println("Error writing piece " + pieceIndex + " to file. Re-queuing.");
            requeuePiece(pieceIndex);
            return;
        }

        // 3. Update state
        if (!havePieces.get(pieceIndex)) {
            havePieces.set(pieceIndex);
            saveState();
            System.out.printf("Piece %d downloaded and verified. Progress: %.2f%%\n",
                    pieceIndex, (double) havePieces.cardinality() / torrentFile.getNumPieces() * 100);
        }

        if (havePieces.cardinality() == torrentFile.getNumPieces()) {
            isComplete.set(true);
            neededPieces.clear();
        }
    }

    public synchronized byte[] getPieceData(int pieceIndex) {
        if (!havePieces.get(pieceIndex)) {
            return null;
        }

        File sourceFile = (originalFilePath != null) ? new File(originalFilePath) : outputFile;

        try (RandomAccessFile raf = new RandomAccessFile(sourceFile, "r")) {
            raf.seek((long) pieceIndex * torrentFile.getPieceSize());

            long fileSize = torrentFile.getFileSize();
            int pieceSize = torrentFile.getPieceSize();
            int lastPieceSize = (int)(fileSize % pieceSize);
            if (lastPieceSize == 0 && fileSize > 0) lastPieceSize = pieceSize;
            int currentPieceSize = (pieceIndex == torrentFile.getNumPieces() - 1) ? lastPieceSize : pieceSize;

            byte[] data = new byte[currentPieceSize];
            raf.readFully(data);
            return data;
        } catch (IOException e) {
            return null;
        }
    }

    // --- State Management ---
    private void saveState() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(stateFile))) {
            oos.writeObject(havePieces);
        } catch (IOException e) {
            // Error saving state
        }
    }

    private void loadState() {
        if (stateFile.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(stateFile))) {
                BitSet loadedPieces = (BitSet) ois.readObject();
                this.havePieces.or(loadedPieces);
                System.out.println("Resumed download state. " + havePieces.cardinality() + " pieces already downloaded.");
            } catch (Exception e) {
                // Could not load state, start from scratch
            }
        }

        if (!outputFile.exists()) {
            try (RandomAccessFile raf = new RandomAccessFile(outputFile, "rw")) {
                raf.setLength(torrentFile.getFileSize());
            } catch(IOException e) {
                throw new RuntimeException("Could not create output file", e);
            }
        }
    }

    public boolean isComplete() { return isComplete.get(); }
    public boolean havePiece(int index) { return havePieces.get(index); }
    public String getOutputFilePath() { return outputFile.getAbsolutePath(); }
    public void setAsSeeder(String path) {
        this.originalFilePath = path;
        this.havePieces.set(0, torrentFile.getNumPieces());
        this.isComplete.set(true);
        this.neededPieces.clear();
        stateFile.delete(); // No need for state file if we are a seeder
        outputFile.delete(); // Don't need a downloaded copy
    }
}