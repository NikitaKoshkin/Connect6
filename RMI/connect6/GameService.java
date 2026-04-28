package connect6;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface GameService extends Remote {

    int registerPlayer() throws RemoteException;
    char[][] getBoard() throws RemoteException;
    int getCurrentPlayer() throws RemoteException;
    int getMoveNumber() throws RemoteException;
    char getWinner() throws RemoteException;
    boolean makeFirstMove(int playerId, int x, int y) throws RemoteException;
    boolean makeMove(int playerId, int x1, int y1, int x2, int y2) throws RemoteException;
    void resetGame() throws RemoteException;
}