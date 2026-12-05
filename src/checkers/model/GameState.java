package checkers.model;

/**
 * Состояние партии: доска + чей ход + счётчик полуходов.
 * Используется и в игре, и в дереве поиска ИИ.
 */
public final class GameState {

    public static final boolean WHITE = true;
    public static final boolean BLACK = false;

    private final Board board;
    /** true — ход белых, false — чёрных. */
    private final boolean whiteToMove;
    /** Счётчик полуходов без взятия и без движения дамки — для правила ничьей. */
    private final int quietMoves;

    public GameState(Board board, boolean whiteToMove, int quietMoves) {
        this.board = board;
        this.whiteToMove = whiteToMove;
        this.quietMoves = quietMoves;
    }

    public static GameState initial() {
        return new GameState(Board.initial(), WHITE, 0);
    }

    public Board board() {
        return board;
    }

    public boolean whiteToMove() {
        return whiteToMove;
    }

    public int quietMoves() {
        return quietMoves;
    }

    /** Применить ход, вернуть новое состояние (текущее не меняется). */
    public GameState apply(Move m) {
        Board nb = board.copy();

        byte piece = nb.get(m.from);
        nb.set(m.from, Board.EMPTY);

        // Снять пойманные шашки
        for (int i = 0; i < m.capturedCount; i++) {
            nb.set(m.captured[i], Board.EMPTY);
        }

        // Поставить шашку (с учётом превращения в дамку)
        byte placed = piece;
        if (m.promotion) {
            placed = (piece == Board.WHITE_MAN) ? Board.WHITE_KING : Board.BLACK_KING;
        }
        nb.set(m.to, placed);

        // Счётчик «тихих» полуходов: сбрасывается при бое или движении дамки
        boolean resetQuiet = m.isCapture() || Board.isKing(piece);
        int newQuiet = resetQuiet ? 0 : (quietMoves + 1);

        return new GameState(nb, !whiteToMove, newQuiet);
    }

    @Override
    public String toString() {
        return (whiteToMove ? "White" : "Black") + " to move, quiet=" + quietMoves;
    }
}