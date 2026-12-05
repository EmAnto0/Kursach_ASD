package checkers.ai;

import checkers.logic.MoveGenerator;
import checkers.logic.Rules;
import checkers.model.GameState;
import checkers.model.Move;
import checkers.model.MoveList;

/**
 * MiniMax с альфа-бета отсечением и кэшем позиций (transposition table).
 * Оценка ведётся с точки зрения белых.
 *
 * Корневой метод возвращает лучший ход для стороны, которая ходит.
 */
public final class MiniMax {

    private static final int INF = 1_000_000;

    private final TranspositionTable tt;

    public MiniMax(TranspositionTable tt) {
        this.tt = tt;
    }

    /** Найти лучший ход для стороны, которая ходит. */
    public Move findBestMove(GameState state, int depth) {
        MoveList moves = MoveGenerator.generate(state);
        if (moves.isEmpty()) return null;

        boolean maximize = state.whiteToMove();
        Move best = moves.get(0);
        int bestScore = maximize ? -INF : INF;

        // Сортируем ходы: сначала взятия — для лучшего отсечения
        MoveList ordered = orderMoves(moves);

        for (int i = 0; i < ordered.size(); i++) {
            Move m = ordered.get(i);
            GameState next = state.apply(m);
            int score;
            if (maximize) {
                score = alphaBeta(next, depth - 1, bestScore, INF, false);
                if (score > bestScore) {
                    bestScore = score;
                    best = m;
                }
            } else {
                score = alphaBeta(next, depth - 1, -INF, bestScore, true);
                if (score < bestScore) {
                    bestScore = score;
                    best = m;
                }
            }
        }
        return best;
    }

    /**
     * @param maximize true — ищем максимум (ход белых)
     */
    private int alphaBeta(GameState state, int depth, int alpha, int beta, boolean maximize) {
        long key = Zobrist.hash(state);
        TranspositionTable.Entry e = tt.lookup(key);
        if (e != null && e.depth >= depth) {
            if (e.flag == TranspositionTable.EXACT) return e.value;
            if (e.flag == TranspositionTable.LOWER && e.value > alpha) alpha = e.value;
            if (e.flag == TranspositionTable.UPPER && e.value < beta)  beta  = e.value;
            if (alpha >= beta) return e.value;
        }

        Rules.Result result = Rules.checkResult(state);
        if (result != Rules.Result.NONE) {
            return terminalScore(result, depth);
        }
        if (depth <= 0) {
            return Evaluator.evaluate(state);
        }

        MoveList moves = MoveGenerator.generate(state);
        MoveList ordered = orderMoves(moves);

        int best;
        byte flag;

        if (maximize) {
            best = -INF;
            for (int i = 0; i < ordered.size(); i++) {
                int score = alphaBeta(state.apply(ordered.get(i)), depth - 1, alpha, beta, false);
                if (score > best) best = score;
                if (best > alpha) alpha = best;
                if (alpha >= beta) break;
            }
            flag = (best <= alpha) ? TranspositionTable.UPPER
                 : (best >= beta)  ? TranspositionTable.LOWER
                 : TranspositionTable.EXACT;
        } else {
            best = INF;
            for (int i = 0; i < ordered.size(); i++) {
                int score = alphaBeta(state.apply(ordered.get(i)), depth - 1, alpha, beta, true);
                if (score < best) best = score;
                if (best < beta) beta = best;
                if (alpha >= beta) break;
            }
            flag = (best <= alpha) ? TranspositionTable.UPPER
                 : (best >= beta)  ? TranspositionTable.LOWER
                 : TranspositionTable.EXACT;
        }

        tt.store(key, depth, best, flag);
        return best;
    }

    private int terminalScore(Rules.Result result, int depth) {
        // Чем быстрее победа, тем выше счёт; чем позже поражение, тем меньше штраф.
        switch (result) {
            case WHITE_WIN: return  INF - (10 - depth);
            case BLACK_WIN: return -INF + (10 - depth);
            case DRAW:      return 0;
            default:        return 0;
        }
    }

    /** Взятия — вперёд (улучшает отсечение). */
    private MoveList orderMoves(MoveList src) {
        MoveList captures = new MoveList();
        MoveList quiet = new MoveList();
        for (int i = 0; i < src.size(); i++) {
            Move m = src.get(i);
            if (m.isCapture()) captures.add(m);
            else quiet.add(m);
        }
        MoveList res = new MoveList(src.size());
        for (int i = 0; i < captures.size(); i++) res.add(captures.get(i));
        for (int i = 0; i < quiet.size(); i++)    res.add(quiet.get(i));
        return res;
    }

    public void clearTableIfNeeded() {
        tt.clear();
    }
}