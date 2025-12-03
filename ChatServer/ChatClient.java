// Save as: ChatClient.java

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ChatClient extends JFrame {
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendBtn, connectBtn, disconnectBtn;
    private JTextField hostField, portField, nameField;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread readThread;

    public ChatClient() {
        setTitle("Chat Client - Gradient UI");
        setSize(900, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        // gradient background panel
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        add(root);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.add(new JLabel("Host:"));
        hostField = new JTextField("127.0.0.1", 10);
        top.add(hostField);
        top.add(new JLabel("Port:"));
        portField = new JTextField("9000", 6);
        top.add(portField);
        top.add(new JLabel("Name:"));
        nameField = new JTextField("User", 10);
        top.add(nameField);

        connectBtn = new JButton("Connect");
        disconnectBtn = new JButton("Disconnect");
        disconnectBtn.setEnabled(false);
        top.add(connectBtn);
        top.add(disconnectBtn);

        root.add(top, BorderLayout.NORTH);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(chatArea);
        root.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        inputField = new JTextField();
        inputField.setEnabled(false);
        sendBtn = new JButton("Send");
        sendBtn.setEnabled(false);

        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(sendBtn, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        // actions
        connectBtn.addActionListener(e -> connect());
        disconnectBtn.addActionListener(e -> disconnect());
        sendBtn.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        // small styling (simple gradient via glass panel)
        getContentPane().setBackground(new Color(55, 95, 200));
    }

    private void append(String s) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(s + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void connect() {
        String host = hostField.getText().trim();
        int port;
        String name = nameField.getText().trim();
        if (host.isEmpty() || name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter host and name.");
            return;
        }
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid port");
            return;
        }

        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // send name as first line
            out.println(name);

            append("Connected to server at " + host + ":" + port);
            connectBtn.setEnabled(false);
            disconnectBtn.setEnabled(true);
            inputField.setEnabled(true);
            sendBtn.setEnabled(true);

            // start thread to read messages
            readThread = new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        append(line);
                    }
                } catch (IOException ex) {
                    append("Connection closed.");
                } finally {
                    SwingUtilities.invokeLater(() -> {
                        disconnect();
                    });
                }
            });
            readThread.start();

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not connect: " + ex.getMessage());
        }
    }

    private void sendMessage() {
        String msg = inputField.getText().trim();
        if (msg.isEmpty() || out == null) return;
        out.println(msg);
        inputField.setText("");
    }

    private void disconnect() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) { }
        out = null;
        in = null;
        socket = null;
        inputField.setEnabled(false);
        sendBtn.setEnabled(false);
        connectBtn.setEnabled(true);
        disconnectBtn.setEnabled(false);
        append("Disconnected.");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChatClient::new);
    }
}
