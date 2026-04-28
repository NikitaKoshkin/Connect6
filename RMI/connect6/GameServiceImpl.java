package connect6;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Arrays;

public class GameServiceImpl extends UnicastRemoteObject implements GameService {

    private static final int SIZE = 19;
    private final char[][] board;
    private int playerCount;
    private int currentPlayer;
    private int moveNumber;
    private char winner;

    protected GameServiceImpl() throws RemoteException {
        super();
        board = new char[SIZE][SIZE];
        resetInternalState();
    }
    private synchronized void resetInternalState() {
        for (int i = 0; i < SIZE; i++) {
            Arrays.fill(board[i], '.');
        }
        playerCount = 0;
        currentPlayer = 1; 
        moveNumber = 0;
        winner = ' ';
    }

    @Override
    public synchronized int registerPlayer() throws RemoteException {
        if (playerCount >= 2) {
            return -1; 
        }
        playerCount++;
        System.out.println("Подключился игрок " + playerCount);
        return playerCount;
    }

    @Override
    public synchronized char[][] getBoard() throws RemoteException {
        char[][] copy = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            System.arraycopy(board[i], 0, copy[i], 0, SIZE);
        }
        return copy;
    }

    @Override
    public synchronized int getCurrentPlayer() throws RemoteException {
        return currentPlayer;
    }

    @Override
    public synchronized int getMoveNumber() throws RemoteException {
        return moveNumber;
    }

    @Override
    public synchronized char getWinner() throws RemoteException {
        return winner;
    }

    @Override
    public synchronized boolean makeFirstMove(int playerId, int x, int y) throws RemoteException {
        if (winner != ' ') return false;         
        if (moveNumber != 0) return false;        
        if (playerId != 1) return false;          
        if (!isInside(x, y)) return false;       
        if (board[y][x] != '.') return false;     

        char stone = getStoneForPlayer(playerId);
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

    @Override
    public synchronized boolean makeMove(int playerId, int x1, int y1, int x2, int y2) throws RemoteException {
        if (winner != ' ') return false;         
        if (playerId != currentPlayer) return false; 
        if (moveNumber == 0) return false;        

        char stone = getStoneForPlayer(playerId);

        if (!isInside(x1, y1) || !isInside(x2, y2)) return false;
        if (x1 == x2 && y1 == y2) return false;       
        if (board[y1][x1] != '.' || board[y2][x2] != '.') return false;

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

    @Override
    public synchronized void resetGame() throws RemoteException {
        resetInternalState();
        System.out.println("Игра сброшена.");
    }

    private char getStoneForPlayer(int playerId) {
        return (playerId == 1) ? 'B' : 'W';
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private boolean isBoardFull() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (board[i][j] == '.') {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean checkWinFrom(int x, int y, char stone) {
        int[][] directions = {
                {1, 0},  // вправо-влево
                {0, 1},  // вверх-вниз
                {1, 1},  // диагональ \
                {1, -1}  // диагональ /
        };

        for (int[] dir : directions) {
            int dx = dir[0];
            int dy = dir[1];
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

            if (count >= 6) {
                return true;
            }
        }

        return false;
    }
}