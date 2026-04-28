package connect6grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.stub.StreamObserver;

public class GameServerGrpc {

    public static void main(String[] args) throws Exception {
        GameLogic logic = new GameLogic();

        Server server = ServerBuilder
                .forPort(50051)
                .addService(new Connect6ServiceImpl(logic))
                .build();

        System.out.println("gRPC Connect6 сервер запускается на порту 50051...");
        server.start();
        System.out.println("Сервер запущен. Ожидание клиентов...");

        server.awaitTermination();
    }

    public static class Connect6ServiceImpl extends Connect6ServiceGrpc.Connect6ServiceImplBase {

        private final GameLogic logic;

        public Connect6ServiceImpl(GameLogic logic) {
            this.logic = logic;
        }

        @Override
        public void registerPlayer(Empty request, StreamObserver<RegisterResponse> responseObserver) {
            int id = logic.registerPlayer();

            RegisterResponse resp = RegisterResponse.newBuilder()
                    .setPlayerId(id)
                    .build();

            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        }

        @Override
        public void getGameState(Empty request, StreamObserver<GameState> responseObserver) {
            char[][] board = logic.getBoardCopy();
            int currentPlayer = logic.getCurrentPlayer();
            int moveNumber = logic.getMoveNumber();
            char winner = logic.getWinner();

            BoardState.Builder boardBuilder = BoardState.newBuilder();
            for (int y = 0; y < GameLogic.SIZE; y++) {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x < GameLogic.SIZE; x++) {
                    row.append(board[y][x]);
                }
                boardBuilder.addRows(row.toString());
            }

            GameState resp = GameState.newBuilder()
                    .setBoard(boardBuilder.build())
                    .setCurrentPlayer(currentPlayer)
                    .setMoveNumber(moveNumber)
                    .setWinner(winner == ' ' ? "" : String.valueOf(winner))
                    .build();

            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        }

        @Override
        public void makeFirstMove(FirstMoveRequest request, StreamObserver<MoveResponse> responseObserver) {
            StringBuilder err = new StringBuilder();
            boolean ok = logic.makeFirstMove(
                    request.getPlayerId(),
                    request.getX(),
                    request.getY(),
                    err
            );

            MoveResponse resp = MoveResponse.newBuilder()
                    .setSuccess(ok)
                    .setErrorMessage(err.toString())
                    .build();

            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        }

        @Override
        public void makeMove(MoveRequest request, StreamObserver<MoveResponse> responseObserver) {
            StringBuilder err = new StringBuilder();
            boolean ok = logic.makeMove(
                    request.getPlayerId(),
                    request.getX1(),
                    request.getY1(),
                    request.getX2(),
                    request.getY2(),
                    err
            );

            MoveResponse resp = MoveResponse.newBuilder()
                    .setSuccess(ok)
                    .setErrorMessage(err.toString())
                    .build();

            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        }

        @Override
        public void resetGame(Empty request, StreamObserver<Empty> responseObserver) {
            logic.resetGame();
            responseObserver.onNext(Empty.newBuilder().build());
            responseObserver.onCompleted();
        }
    }
}
