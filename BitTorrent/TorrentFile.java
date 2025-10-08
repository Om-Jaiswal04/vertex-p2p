package BitTorrent;

import java.io.Serializable;
import java.util.List;

public class TorrentFile implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String trackerUrl;
    private final String fileName;
    private final long fileSize;
    private final int pieceSize;
    private final List<String> pieceHashes;

    public TorrentFile(String trackerUrl, String fileName, long fileSize, int pieceSize, List<String> pieceHashes) {
        this.trackerUrl = trackerUrl;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.pieceSize = pieceSize;
        this.pieceHashes = pieceHashes;
    }

    public String getTrackerUrl() { return trackerUrl; }
    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public int getPieceSize() { return pieceSize; }
    public List<String> getPieceHashes() { return pieceHashes; }
    public int getNumPieces() { return pieceHashes.size(); }
    public String getInfoHash() { return pieceHashes.get(0); } // Simple file identifier
}