package checkers.ai;

import checkers.model.Board;
import checkers.model.GameState;

/**
 * Оценочная функция позиции с точки зрения БЕЛЫХ (положительно — хорошо белым).
 *
 * Простая эвристика:
 *   + 100 за простую шашку
 *   + 300 за дамку
 *   + бонус за продвижение простых к превращению
 *   + бонус за центральные поля
 */
public final class Evaluator {

    public static final int MAN_VALUE  = 100;
    public static final int KING_VALUE = 300;

    private Evaluator() {}

    public static int evaluate(GameState state) {
        Board b = state.board();
        int score = 0;

        for (int i = 0; i < Board.CELLS; i++) {
            byte p = b.get(i);
            if (p == Board.EMPTY) continue;

            int r = Board.rowOf(i);
            int c = Board.colOf(i);

            // Бонус за центр (0..4, чем ближе к центру — тем больше)
            int centerDist = Math.abs(r - 4) + Math.abs(c - 4);
            int centerBonus = Math.max(0, 4 - centerDist);

            if (p == Board.WHITE_MAN) {
                score += MAN_VALUE;
                // Белые идут вверх: чем меньше row, тем ближе к превращению
                score += (9 - r) * 2;
                score += centerBonus;
            } else if (p == Board.WHITE_KING) {
                score += KING_VALUE;
                score += centerBonus;
            } else if (p == Board.BLACK_MAN) {
                score -= MAN_VALUE;
                // Чёрные идут вниз: чем больше row, тем ближе к превращению
                score -= r * 2;
                score -= centerBonus;
            } else if (p == Board.BLACK_KING) {
                score -= KING_VALUE;
                score -= centerBonus;
            }
        }
        return score;
    }
}