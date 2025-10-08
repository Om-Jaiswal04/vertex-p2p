package BitTorrent;

import java.io.Serializable;

public class PeerInfo implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String address;
    private final int port;

    public PeerInfo(String address, int port) {
        this.address = address;
        this.port = port;
    }

    public String getAddress() { return address; }
    public int getPort() { return port; }

    @Override
    public String toString() {
        return address + ":" + port;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PeerInfo peerInfo = (PeerInfo) obj;
        return port == peerInfo.port && address.equals(peerInfo.address);
    }

    @Override
    public int hashCode() {
        return 31 * address.hashCode() + port;
    }
}
