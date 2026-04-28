package connect6;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.rmi.Naming;
import java.util.ArrayList;
import java.util.List;


public class GameClientGUI extends JFrame {

    private static final int SIZE = 19;
    private final GameService service;
    private final int playerId;
    private final char myStone;
    private final JButton[][] buttons = new JButton[SIZE][SIZE];
    private final JLabel statusLabel = new JLabel();
    private final JLabel playerLabel = new JLabel();
    private final List<Point> selectedCells = new ArrayList<>();
    private final Timer refreshTimer;

    public GameClientGUI(GameService service) throws Exception {
        super("Connect6 RMI Client");

        this.service = service;

        int id = service.registerPlayer();
        if (id == -1) {
            throw new IllegalStateException("В игре уже участвуют два игрока.");
        }
        this.playerId = id;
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
            char winner = service.getWinner();
            if (winner != ' ') {
                JOptionPane.showMessageDialog(this,
                        "Игра уже окончена.",
                        "Информация",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int currentPlayer = service.getCurrentPlayer();
            if (currentPlayer != playerId) {
                statusLabel.setText("Сейчас ход противника.");
                return;
            }

            int moveNumber = service.getMoveNumber();
            char[][] board = service.getBoard();

            if (board[y][x] != '.') {
                statusLabel.setText("Клетка уже занята.");
                return;
            }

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
                boolean ok;
                if (maxSelect == 1) {

                    Point c = selectedCells.get(0);
                    ok = service.makeFirstMove(playerId, c.x, c.y);
                } else {

                    Point c1 = selectedCells.get(0);
                    Point c2 = selectedCells.get(1);
                    ok = service.makeMove(playerId, c1.x, c1.y, c2.x, c2.y);
                }

                if (!ok) {
                    JOptionPane.showMessageDialog(this,
                            "Ход отклонён сервером (неправильные координаты, не ваша очередь или другое ограничение).",
                            "Ошибка хода",
                            JOptionPane.WARNING_MESSAGE);
                }

                clearSelection();
                updateFromServer();
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Ошибка при обращении к серверу: " + ex.getMessage(),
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
                JButton btn = buttons[y][x];
                btn.setBackground(null); 
            }
        }
        for (Point p : selectedCells) {
            buttons[p.y][p.x].setBackground(new Color(255, 255, 150)); 
        }
    }

    private void updateFromServer() {
        try {
            char[][] board = service.getBoard();
            char winner = service.getWinner();
            int currentPlayer = service.getCurrentPlayer();
            int moveNumber = service.getMoveNumber();

            if (winner != ' ') {
                refreshTimer.stop(); 

                if (winner == 'D') {
                    statusLabel.setText("Игра окончена: ничья.");
                } else if (winner == myStone) {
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
                    String text;
                    if (c == '.') {
                        text = " ";
                    } else if (c == 'B') {
                        text = "●"; 
                    } else if (c == 'W') {
                        text = "○"; 
                    } else {
                        text = String.valueOf(c);
                    }
                    buttons[y][x].setText(text);
                }
            }

            highlightSelection();

        } catch (Exception ex) {
            ex.printStackTrace();
            statusLabel.setText("Ошибка связи с сервером: " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {

                String host = JOptionPane.showInputDialog(
                        null,
                        "Введите адрес сервера (по умолчанию localhost):",
                        "Подключение к серверу",
                        JOptionPane.QUESTION_MESSAGE
                );
                if (host == null || host.trim().isEmpty()) {
                    host = "localhost";
                }
                host = host.trim();

                GameService service = (GameService) Naming.lookup("rmi://" + host + "/Connect6Service");

                new GameClientGUI(service);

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
                        "Не удалось подключиться к серверу: " + e.getMessage(),
                        "Ошибка",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}