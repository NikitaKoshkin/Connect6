package connect6grpc;

import java.util.Arrays;

public class GameLogic {

    public static final int SIZE = 19;

    private final char[][] board;
    private int playerCount;
    private int currentPlayer;
    private int moveNumber;
    private char winner; 

    public GameLogic() {
        board = new char[SIZE][SIZE];
        resetInternal();
    }

    private synchronized void resetInternal() {
        for (int i = 0; i < SIZE; i++) {
            Arrays.fill(board[i], '.');
        }
        playerCount = 0;
        currentPlayer = 1;
        moveNumber = 0;
        winner = ' ';
    }

    public synchronized int registerPlayer() {
        if (playerCount >= 2) {
            return -1;
        }
        playerCount++;
        System.out.println("Подключился игрок " + playerCount);
        return playerCount;
    }

    public synchronized char[][] getBoardCopy() {
        char[][] copy = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            System.arraycopy(board[i], 0, copy[i], 0, SIZE);
        }
        return copy;
    }

    public synchronized int getCurrentPlayer() {
        return currentPlayer;
    }

    public synchronized int getMoveNumber() {
        return moveNumber;
    }

    public synchronized char getWinner() {
        return winner;
    }

    public synchronized boolean makeFirstMove(int playerId, int x, int y, StringBuilder errorOut) {
        if (winner != ' ') {
            errorOut.append("Игра уже окончена");
            return false;
        }
        if (moveNumber != 0) {
            errorOut.append("Первый ход уже сделан");
            return false;
        }
        if (playerId != 1) {
            errorOut.append("Первый ход делает только игрок 1 (чёрные)");
            return false;
        }
        if (!isInside(x, y)) {
            errorOut.append("Координаты вне доски");
            return false;
        }
        if (board[y][x] != '.') {
            errorOut.append("Клетка уже занята");
            return false;
        }

        char stone = stoneForPlayer(playerId);
        board[y][x] = stone;
        moveNumber++;

        if (checkWinFrom(x, y, stone)) {
            winner = stone;
        } else {
            currentPlayer = 2;
        }
        System.out.println("Первый ход игрока 1: (" + x + ", " + y + ")");
        return true;
    }

    public synchronized boolean makeMove(int playerId, int x1, int y1, int x2, int y2, StringBuilder errorOut) {
        if (winner != ' ') {
            errorOut.append("Игра уже окончена");
            return false;
        }
        if (playerId != currentPlayer) {
            errorOut.append("Сейчас не ваш ход");
            return false;
        }
        if (moveNumber == 0) {
            errorOut.append("Сначала должен быть сделан первый ход (один камень чёрных)");
            return false;
        }

        char stone = stoneForPlayer(playerId);

        if (!isInside(x1, y1) || !isInside(x2, y2)) {
            errorOut.append("Координаты вне доски");
            return false;
        }
        if (x1 == x2 && y1 == y2) {
            errorOut.append("Нельзя поставить два камня в одну клетку");
            return false;
        }
        if (board[y1][x1] != '.' || board[y2][x2] != '.') {
            errorOut.append("Одна из клеток уже занята");
            return false;
        }

        board[y1][x1] = stone;
        boolean win1 = checkWinFrom(x1, y1, stone);

        board[y2][x2] = stone;
        boolean win2 = checkWinFrom(x2, y2, stone);

        moveNumber++;

        if (win1 || win2) {
            winner = stone;
        } else if (isBoardFull()) {
            winner = 'D';
        } else {
            currentPlayer = (currentPlayer == 1) ? 2 : 1;
        }

        System.out.println("Ход игрока " + playerId +
                ": (" + x1 + ", " + y1 + ") и (" + x2 + ", " + y2 + ")");
        return true;
    }

    public synchronized void resetGame() {
        resetInternal();
        System.out.println("Игра сброшена.");
    }


    private char stoneForPlayer(int playerId) {
        return (playerId == 1) ? 'B' : 'W';
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private boolean isBoardFull() {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (board[y][x] == '.') return false;
            }
        }
        return true;
    }

    private boolean checkWinFrom(int x, int y, char stone) {
        int[][] dirs = {
                {1, 0},
                {0, 1},
                {1, 1},
                {1, -1}
        };
        for (int[] d : dirs) {
            int dx = d[0];
            int dy = d[1];
            int count = 1;

            int cx = x + dx;
            int cy = y + dy;
            while (isInside(cx, cy) && board[cy][cx] == stone) {
                count++;
                cx += dx;
                cy += dy;
            }

            cx = x - dx;
            cy = y - dy;
            while (isInside(cx, cy) && board[cy][cx] == stone) {
                count++;
                cx -= dx;
                cy -= dy;
            }

            if (count >= 6) return true;
        }
        return false;
    }
}
