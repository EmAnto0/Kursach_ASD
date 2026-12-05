package checkers.logic;

import checkers.model.Board;
import checkers.model.GameState;
import checkers.model.MoveList;

/**
 * Правила окончания партии и ничьей.
 *
 * Конец игры:
 *   - у стороны нет ни одного хода (проигрыш);
 *   - у стороны не осталось шашек (проигрыш).
 *
 * Ничья (упрощённое правило для курсовой):
 *   - 15 полуходов подряд без взятия и без движения дамки.
 */
public final class Rules {

    public static final int DRAW_QUIET_MOVES = 15;

    private Rules() {}

    public enum Result { NONE, WHITE_WIN, BLACK_WIN, DRAW }

    /** Проверить результат партии в данном состоянии. */
    public static Result checkResult(GameState state) {
        MoveList moves = MoveGenerator.generate(state);
        if (moves.isEmpty()) {
            // Нет ходов — проигрыш того, чей ход
            return state.whiteToMove() ? Result.BLACK_WIN : Result.WHITE_WIN;
        }
        if (!hasPieces(state.board(), true))  return Result.BLACK_WIN;
        if (!hasPieces(state.board(), false)) return Result.WHITE_WIN;
        if (state.quietMoves() >= DRAW_QUIET_MOVES) return Result.DRAW;
        return Result.NONE;
    }

    private static boolean hasPieces(Board b, boolean white) {
        for (int i = 0; i < Board.CELLS; i++) {
            byte p = b.get(i);
            if (p == Board.EMPTY) continue;
            if (white == Board.isWhite(p)) return true;
        }
        return false;
    }
}