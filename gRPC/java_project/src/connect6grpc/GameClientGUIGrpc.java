package connect6grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class GameClientGUIGrpc extends JFrame {

    private static final int SIZE = GameLogic.SIZE;

    private final ManagedChannel channel;
    private final Connect6ServiceGrpc.Connect6ServiceBlockingStub stub;

    private final int playerId;
    private final char myStone;

    private final JButton[][] buttons = new JButton[SIZE][SIZE];
    private final JLabel statusLabel = new JLabel();
    private final JLabel playerLabel = new JLabel();
    private final List<Point> selectedCells = new ArrayList<>();
    private final Timer refreshTimer;

    public GameClientGUIGrpc(String host, int port) throws Exception {
        super("Connect6 gRPC Client");

        this.channel = ManagedChannelBuilder
                .forAddress(host, port)
                .usePlaintext()
                .build();

        this.stub = Connect6ServiceGrpc.newBlockingStub(channel);

        RegisterResponse reg = stub.registerPlayer(Empty.newBuilder().build());
        this.playerId = reg.getPlayerId();
        if (playerId == -1) {
            channel.shutdownNow();
            throw new IllegalStateException("В игре уже участвуют два игрока.");
        }
        this.myStone = (playerId == 1) ? 'B' : 'W';

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        playerLabel.setText("Вы игрок " + playerId + " (" + (myStone == 'B' ? "чёрные" : "белые") + ")");
        statusLabel.setText("Подключение к серверу...");
        topPanel.add(playerLabel);
        topPanel.add(statusLabel);
        add(topPanel, BorderLayout.NORTH);

        JPanel boardPanel = new JPanel(new GridLayout(SIZE, SIZE));
        Font cellFont = new Font(Font.MONOSPACED, Font.BOLD, 14);

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                final int fx = x;
                final int fy = y;

                JButton btn = new JButton(" ");
                btn.setFont(cellFont);
                btn.setMargin(new Insets(0, 0, 0, 0));
                btn.setFocusPainted(false);

                btn.addActionListener(e -> handleCellClick(fx, fy));

                buttons[y][x] = btn;
                boardPanel.add(btn);
            }
        }
        add(boardPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton clearSelectionBtn = new JButton("Сбросить выбор");
        clearSelectionBtn.addActionListener(e -> clearSelection());
        bottomPanel.add(clearSelectionBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        refreshTimer = new Timer(1000, e -> updateFromServer());
        refreshTimer.start();
        updateFromServer();
    }

    private void handleCellClick(int x, int y) {
        try {
            GameState state = stub.getGameState(Empty.newBuilder().build());
            String winnerStr = state.getWinner();
            if (!winnerStr.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Игра уже окончена.",
                        "Информация",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int currentPlayer = state.getCurrentPlayer();
            if (currentPlayer != playerId) {
                statusLabel.setText("Сейчас ход противника.");
                return;
            }

            char[][] board = decodeBoard(state.getBoard());
            if (board[y][x] != '.') {
                statusLabel.setText("Клетка уже занята.");
                return;
            }

            int moveNumber = state.getMoveNumber();
            int maxSelect;
            if (moveNumber == 0 && playerId == 1) {
                maxSelect = 1;
            } else {
                maxSelect = 2;
            }

            Point p = new Point(x, y);
            if (selectedCells.contains(p)) {
                selectedCells.remove(p);
                highlightSelection();
                return;
            }

            if (selectedCells.size() >= maxSelect) {
                statusLabel.setText("Уже выбрано " + maxSelect + " клеток. Сбросьте выбор или сделайте ход.");
                return;
            }

            selectedCells.add(p);
            highlightSelection();

            if (selectedCells.size() == maxSelect) {
                MoveResponse resp;
                if (maxSelect == 1) {
                    Point c = selectedCells.get(0);
                    resp = stub.makeFirstMove(
                            FirstMoveRequest.newBuilder()
                                    .setPlayerId(playerId)
                                    .setX(c.x)
                                    .setY(c.y)
                                    .build()
                    );
                } else {
                    Point c1 = selectedCells.get(0);
                    Point c2 = selectedCells.get(1);
                    resp = stub.makeMove(
                            MoveRequest.newBuilder()
                                    .setPlayerId(playerId)
                                    .setX1(c1.x).setY1(c1.y)
                                    .setX2(c2.x).setY2(c2.y)
                                    .build()
                    );
                }

                if (!resp.getSuccess()) {
                    JOptionPane.showMessageDialog(this,
                            "Ход отклонён сервером: " + resp.getErrorMessage(),
                            "Ошибка хода",
                            JOptionPane.WARNING_MESSAGE);
                }

                clearSelection();
                updateFromServer();
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Ошибка связи с сервером: " + ex.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearSelection() {
        selectedCells.clear();
        highlightSelection();
    }

    private void highlightSelection() {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                buttons[y][x].setBackground(null);
            }
        }
        for (Point p : selectedCells) {
            buttons[p.y][p.x].setBackground(new Color(255, 255, 150));
        }
    }

    private void updateFromServer() {
        try {
            GameState state = stub.getGameState(Empty.newBuilder().build());
            char[][] board = decodeBoard(state.getBoard());
            String winnerStr = state.getWinner();
            int currentPlayer = state.getCurrentPlayer();
            int moveNumber = state.getMoveNumber();

            if (!winnerStr.isEmpty()) {
                refreshTimer.stop();
                char w = winnerStr.charAt(0);
                if (w == 'D') {
                    statusLabel.setText("Игра окончена: ничья.");
                } else if (w == myStone) {
                    statusLabel.setText("Игра окончена: вы выиграли!");
                } else {
                    statusLabel.setText("Игра окончена: вы проиграли.");
                }
            } else {
                if (currentPlayer == playerId) {
                    if (moveNumber == 0 && playerId == 1) {
                        statusLabel.setText("Ваш ход: поставьте ОДИН камень.");
                    } else {
                        statusLabel.setText("Ваш ход: выберите ДВА свободных поля.");
                    }
                } else {
                    statusLabel.setText("Сейчас ход противника. Ожидание...");
                }
            }

            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    char c = board[y][x];
                    JButton btn = buttons[y][x];

                    if (c == '.') {
                        btn.setText(" ");
                        btn.setBackground(null);
                        btn.setForeground(Color.BLACK);
                    } else if (c == 'B') {
                        btn.setText("●");
                        btn.setBackground(Color.BLACK);
                        btn.setForeground(Color.WHITE);
                    } else if (c == 'W') {
                        btn.setText("●");
                        btn.setBackground(Color.WHITE);
                        btn.setForeground(Color.BLACK);
                    }
                }
            }

            highlightSelection();

        } catch (Exception ex) {
            ex.printStackTrace();
            statusLabel.setText("Ошибка связи с сервером: " + ex.getMessage());
        }
    }

    private char[][] decodeBoard(BoardState bs) {
        char[][] result = new char[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            String row = bs.getRows(y);
            for (int x = 0; x < SIZE; x++) {
                result[y][x] = row.charAt(x);
            }
        }
        return result;
    }

    public void shutdown() {
        refreshTimer.stop();
        channel.shutdownNow();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                String host = JOptionPane.showInputDialog(
                        null,
                        "Введите адрес сервера (по умолчанию localhost):",
                        "Подключение к серверу gRPC",
                        JOptionPane.QUESTION_MESSAGE
                );
                if (host == null || host.trim().isEmpty()) {
                    host = "localhost";
                }
                host = host.trim();

                String portStr = JOptionPane.showInputDialog(
                        null,
                        "Введите порт сервера (по умолчанию 50051):",
                        "Порт gRPC сервера",
                        JOptionPane.QUESTION_MESSAGE
                );
                int port;
                if (portStr == null || portStr.trim().isEmpty()) {
                    port = 50051;
                } else {
                    port = Integer.parseInt(portStr.trim());
                }

                GameClientGUIGrpc client = new GameClientGUIGrpc(host, port);

                client.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        client.shutdown();
                    }
                });

            } catch (IllegalStateException e) {
                JOptionPane.showMessageDialog(
                        null,
                        e.getMessage(),
                        "Невозможно подключиться",
                        JOptionPane.WARNING_MESSAGE
                );
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(
                        null,
                        "Ошибка запуска клиента: " + e.getMessage(),
                        "Ошибка",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
