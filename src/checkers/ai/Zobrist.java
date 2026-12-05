package checkers.ai;

import checkers.model.Board;
import checkers.model.GameState;

import java.util.Random;

/**
 * Zobrist-хеширование позиции — быстрое 64-битное представление доски
 * для кэша рассмотренных позиций (transposition table).
 *
 * Каждая комбинация (клетка, фишка) даёт случайное число; хеш позиции —
 * XOR этих чисел по всем клеткам. Плюс отдельный ключ для "чей ход".
 */
public final class Zobrist {

    // [клетка 0..99][код фишки 0..4]
    // 0 — пусто, 1 — WM, 2 — WK, 3 — BM, 4 — BK
    private static final long[][] KEYS = new long[Board.CELLS][5];
    private static final long WHITE_TO_MOVE;

    static {
        Random rnd = new Random(0x5EEDL); // фиксированный seed — чтобы ключи были стабильны
        for (int i = 0; i < Board.CELLS; i++) {
            for (int k = 0; k < 5; k++) {
                KEYS[i][k] = rnd.nextLong();
            }
        }
        WHITE_TO_MOVE = rnd.nextLong();
    }

    private Zobrist() {}

    private static int code(byte piece) {
        switch (piece) {
            case Board.WHITE_MAN:  return 1;
            case Board.WHITE_KING: return 2;
            case Board.BLACK_MAN:  return 3;
            case Board.BLACK_KING: return 4;
            default:               return 0;
        }
    }

    public static long hash(GameState state) {
        Board b = state.board();
        long h = 0;
        for (int i = 0; i < Board.CELLS; i++) {
            int c = code(b.get(i));
            if (c != 0) h ^= KEYS[i][c];
        }
        if (state.whiteToMove()) h ^= WHITE_TO_MOVE;
        return h;
    }
}