\# Vertex P2P 🌐



A multithreaded peer-to-peer (P2P) file sharing application built in Java, inspired by the BitTorrent protocol. This project features a central tracker for peer discovery and an interactive command-line shell for a simplified user experience.







---



\## Key Features ✨



\* \*\*Hybrid P2P Architecture:\*\* Uses a central tracker for peer discovery and direct peer-to-peer connections for efficient, decentralized file transfers.

\* \*\*Multithreaded Performance:\*\* Leverages Java's `ExecutorService` to handle parallel piece downloads from multiple peers and concurrent uploads to others, maximizing network usage.

\* \*\*Data Integrity:\*\* Guarantees 100% file accuracy by splitting files into 256KB pieces and verifying each piece against its SHA-1 hash. Corrupted pieces are automatically discarded and re-queued.

\* \*\*Interactive Shell:\*\* A user-friendly command-line interface with simple commands like `share`, `list`, and `download` to manage files on the network.

\* \*\*Download Resumption:\*\* The client saves its download state, allowing users to stop and resume large downloads without losing progress.



---



\## How It Works



The system consists of two main components: a \*\*Tracker\*\* and multiple \*\*Peers\*\*.



\* \*\*Tracker:\*\* A central server that acts as a registry. It maintains a list of shared files and the peers that have them. It \*\*does not\*\* handle any file data itself.

\* \*\*Peer:\*\* An interactive client application that can both download files from other peers and upload files to them simultaneously.







The typical workflow is:

1\.  A peer uses the `share` command to register a file with the tracker.

2\.  Another peer uses the `download` command. It first asks the tracker for the file's metadata and a list of peers who have the file.

3\.  The peer then connects directly to those other peers to download file pieces in parallel.



---



\## Usage Guide 🚀



This guide provides a step-by-step example of how to set up the network and transfer a file between two peers.



\#### Prerequisites



\* Java Development Kit (JDK) 11 or higher

\* Git



---



\#### Step 1: Setup



First, clone the repository and compile the Java source code.



1\.  \*\*Clone the repository:\*\*

&nbsp;   ```bash

&nbsp;   git clone \[https://github.com/Om-Jaiswal04/vertex-p2p.git](https://github.com/Om-Jaiswal04/vertex-p2p.git)

&nbsp;   cd vertex-p2p

&nbsp;   ```

2\.  \*\*Compile the project:\*\*

&nbsp;   ```bash

&nbsp;   javac BitTorrent/\*.java

&nbsp;   ```



---



\#### Step 2: Running the P2P Network



You will need to open \*\*three separate terminal windows\*\* for this demonstration.



1\.  \*\*Start the Tracker (Terminal 1):\*\*

&nbsp;   The tracker is the central coordinator. All peers must be able to connect to it.

&nbsp;   ```bash

&nbsp;   java BitTorrent.Tracker

&nbsp;   ```



2\.  \*\*Start Peer 1 - The Sharer (Terminal 2):\*\*

&nbsp;   This peer will introduce a file to the network.

&nbsp;   ```bash

&nbsp;   # Start the peer shell, listening on port 8001

&nbsp;   java BitTorrent.PeerShell 8001

&nbsp;   ```

&nbsp;   Once the `>` prompt appears, use the `share` command with the \*\*full, absolute path\*\* to the file you want to share.

&nbsp;   ```

&nbsp;   > share "C:\\Users\\YourUser\\Documents\\my\_video.mkv"

&nbsp;   ```

&nbsp;   This peer is now seeding the file.



3\.  \*\*Start Peer 2 - The Downloader (Terminal 3):\*\*

&nbsp;   To simulate a different user, this peer must run from a \*\*separate directory\*\*.



&nbsp;   First, create a new, empty folder on your computer (e.g., `downloads\_folder`). Then, run the following commands in your third terminal:

&nbsp;   ```bash

&nbsp;   # Navigate to your new, empty downloads folder

&nbsp;   cd path/to/your/downloads\_folder



&nbsp;   # Start the peer shell on port 8002, using the -cp flag to point to the compiled code

&nbsp;   java -cp "path/to/your/vertex-p2p/project" BitTorrent.PeerShell 8002

&nbsp;   ```

&nbsp;   At the `>` prompt, you can now discover and download the file:

&nbsp;   ```

&nbsp;   # Ask the tracker for a list of available files

&nbsp;   > list



&nbsp;   # Download the file by its name

&nbsp;   > download my\_video.mkv

&nbsp;   ```

&nbsp;   The download will begin, and the completed file will be saved in your `downloads\_folder`.



---



\#### Peer Shell Commands



Once a peer is running, you can use the following commands:



\* `share <file\_path>`: Registers a new file with the tracker and begins seeding it.

\* `list`: Shows all available files on the network.

\* `download <file\_name>`: Downloads a file from the network.

\* `exit`: Shuts down the peer shell.



---



\## Technologies Used



\* \*\*Java:\*\* Core programming language.

\* \*\*Java Sockets:\*\* For all TCP-based network communication.

\* \*\*Java Concurrency API:\*\* For multithreading and `ExecutorService` management.

\* \*\*Git \& GitHub:\*\* For version control.

