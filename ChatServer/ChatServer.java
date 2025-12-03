// Save as: ChatServer.java

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer extends JFrame {
    private JTextArea logArea;
    private JButton startBtn, stopBtn;
    private JTextField portField;

    private ServerSocket serverSocket;
    private ExecutorService clientPool;
    private final CopyOnWriteArrayList<PrintWriter> clients = new CopyOnWriteArrayList<>();
    private Thread acceptThread;

    public ChatServer() {
        setTitle("Chat Server");
        setSize(700, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        add(root);

        // Top controls
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.add(new JLabel("Port:"));
        portField = new JTextField("9000", 6);
        top.add(portField);

        startBtn = new JButton("Start Server");
        stopBtn = new JButton("Stop Server");
        stopBtn.setEnabled(false);

        startBtn.addActionListener(e -> startServer());
        stopBtn.addActionListener(e -> stopServer());

        top.add(startBtn);
        top.add(stopBtn);

        root.add(top, BorderLayout.NORTH);

        // Log area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(logArea);
        root.add(scroll, BorderLayout.CENTER);

        // small hint
        JLabel hint = new JLabel("Server will broadcast messages to all connected clients.");
        hint.setBorder(new EmptyBorder(6, 0, 0, 0));
        root.add(hint, BorderLayout.SOUTH);

        // Ensure window visible
        setVisible(true);
    }

    private void appendLog(String s) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(s + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void startServer() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter valid port number");
            return;
        }

        try {
            serverSocket = new ServerSocket(port);
            clientPool = Executors.newCachedThreadPool();
            appendLog("Server started on port " + port);
            startBtn.setEnabled(false);
            stopBtn.setEnabled(true);

            acceptThread = new Thread(() -> {
                while (!serverSocket.isClosed()) {
                    try {
                        Socket client = serverSocket.accept();
                        appendLog("New connection from " + client.getRemoteSocketAddress());
                        handleClient(client);
                    } catch (IOException ex) {
                        if (serverSocket.isClosed()) break;
                        appendLog("Error accepting client: " + ex.getMessage());
                    }
                }
            });
            acceptThread.start();
        } catch (IOException ex) {
            appendLog("Could not start server: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void handleClient(Socket socket) {
        clientPool.submit(() -> {
            try (
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
            ) {
                // add this client's writer to broadcast list
                clients.add(out);

                // first line could be username (optional)
                String name = in.readLine();
                if (name == null) return;
                appendLog(name + " joined.");

                broadcast("** " + name + " has joined the chat **", out);

                String line;
                while ((line = in.readLine()) != null) {
                    String message = name + ": " + line;
                    appendLog(message);
                    broadcast(message, null);
                }
            } catch (IOException ex) {
                appendLog("Client connection error: " + ex.getMessage());
            } finally {
                appendLog("A client disconnected.");
            }
        });
    }

    // broadcast to all clients; skip optional 'exclude' writer if provided
    private void broadcast(String msg, PrintWriter exclude) {
        for (PrintWriter pw : clients) {
            if (pw != exclude) {
                pw.println(msg);
            }
        }
        // remove closed writers
        clients.removeIf(Objects::isNull);
    }

    private void stopServer() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            if (clientPool != null) clientPool.shutdownNow();
            appendLog("Server stopped.");
        } catch (IOException ex) {
            appendLog("Error stopping server: " + ex.getMessage());
        } finally {
            startBtn.setEnabled(true);
            stopBtn.setEnabled(false);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChatServer::new);
    }
}
