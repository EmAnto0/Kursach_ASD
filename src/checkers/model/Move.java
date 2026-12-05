package checkers.model;

/**
 * Один ход в международных шашках.
 *
 * Поля:
 *   from        — индекс клетки, откуда идёт шашка
 *   to          — индекс клетки, куда приходит
 *   captured    — индексы снятых шашек (свой массив, без коллекций)
 *   capturedCount — сколько снято
 *   promotion   — стала ли шашка дамкой в результате хода
 *
 * Ход с несколькими взятиями (цепочка) хранится как ОДИН Move:
 * from — начальная клетка, to — конечная, captured — все снятые шашки.
 */
public final class Move {

    public final int from;
    public final int to;
    public final int[] captured;
    public final int capturedCount;
    public final boolean promotion;

    public Move(int from, int to, int[] captured, int capturedCount, boolean promotion) {
        this.from = from;
        this.to = to;
        this.captured = captured;
        this.capturedCount = capturedCount;
        this.promotion = promotion;
    }

    /** Простой ход без взятия. */
    public static Move simple(int from, int to, boolean promotion) {
        return new Move(from, to, new int[0], 0, promotion);
    }

    /** Ход со взятием одной или нескольких шашек. */
    public static Move capture(int from, int to, int[] captured, int count, boolean promotion) {
        return new Move(from, to, captured, count, promotion);
    }

    public boolean isCapture() {
        return capturedCount > 0;
    }

    @Override
    public String toString() {
        String s = "(" + Board.rowOf(from) + "," + Board.colOf(from) + ")->("
                 + Board.rowOf(to) + "," + Board.colOf(to) + ")";
        if (capturedCount > 0) s += " x" + capturedCount;
        if (promotion) s += " =K";
        return s;
    }
}