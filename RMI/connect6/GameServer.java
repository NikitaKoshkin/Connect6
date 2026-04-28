package connect6;

import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;

public class GameServer {

    public static void main(String[] args) {
        try {
            LocateRegistry.createRegistry(1099);
            System.out.println("RMI-registry запущен на порту 1099.");
            GameService service = new GameServiceImpl();
            Naming.rebind("rmi://localhost/Connect6Service", service);
            System.out.println("Сервер Connect6 запущен. Ожидание клиентов...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}