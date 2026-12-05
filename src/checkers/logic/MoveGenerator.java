package checkers.logic;

import checkers.model.Board;
import checkers.model.GameState;
import checkers.model.Move;
import checkers.model.MoveList;

/**
 * Генератор ходов для международных шашек 10x10.
 *
 * Поддерживает:
 *   - простые ходы простых шашек и дамок;
 *   - обязательный бой;
 *   - цепочки взятий (в т.ч. смену направления);
 *   - дамки бьют по всей диагонали;
 *   - "турецкий удар" (нельзя дважды перепрыгнуть одну шашку);
 *   - превращение в дамку, в т.ч. в середине цепочки.
 *
 * Все коллекции — свои (MoveList), без java.util.
 */
public final class MoveGenerator {

    /** 4 диагональных направления: (dr, dc). */
    private static final int[] DR = { -1, -1,  1,  1 };
    private static final int[] DC = { -1,  1, -1,  1 };

    private MoveGenerator() {}

    /**
     * Сгенерировать все допустимые ходы для стороны, которая ходит.
     * Если есть взятия — возвращаются только они (обязательный бой).
     */
    public static MoveList generate(GameState state) {
        Board b = state.board();
        boolean white = state.whiteToMove();

        MoveList captures = new MoveList();
        collectCaptures(b, white, captures);
        if (!captures.isEmpty()) return captures;

        MoveList quiet = new MoveList();
        collectQuiet(b, white, quiet);
        return quiet;
    }

    // ------------------------------------------------------------------
    //  Тихие (простые) ходы
    // ------------------------------------------------------------------

    private static void collectQuiet(Board b, boolean white, MoveList out) {
        for (int idx = 0; idx < Board.CELLS; idx++) {
            byte p = b.get(idx);
            if (p == Board.EMPTY) continue;
            if (white != Board.isWhite(p)) continue;

            if (Board.isKing(p)) {
                collectKingQuiet(b, idx, out);
            } else {
                collectManQuiet(b, idx, white, out);
            }
        }
    }

    private static void collectManQuiet(Board b, int from, boolean white, MoveList out) {
        int r = Board.rowOf(from);
        int c = Board.colOf(from);
        // Простая шашка ходит только вперёд (белые — вверх, чёрные — вниз).
        int dr = white ? -1 : 1;
        for (int dc = -1; dc <= 1; dc += 2) {
            int nr = r + dr;
            int nc = c + dc;
            if (!Board.inBounds(nr, nc)) continue;
            if (b.get(nr, nc) != Board.EMPTY) continue;
            int to = Board.index(nr, nc);
            boolean promo = isPromotionRow(nr, white);
            out.add(Move.simple(from, to, promo));
        }
    }

    private static void collectKingQuiet(Board b, int from, MoveList out) {
        int r = Board.rowOf(from);
        int c = Board.colOf(from);
        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            while (Board.inBounds(nr, nc) && b.get(nr, nc) == Board.EMPTY) {
                out.add(Move.simple(from, Board.index(nr, nc), false));
                nr += DR[d];
                nc += DC[d];
            }
        }
    }

    // ------------------------------------------------------------------
    //  Взятия
    // ------------------------------------------------------------------

    private static void collectCaptures(Board b, boolean white, MoveList out) {
        for (int idx = 0; idx < Board.CELLS; idx++) {
            byte p = b.get(idx);
            if (p == Board.EMPTY) continue;
            if (white != Board.isWhite(p)) continue;

            // Для каждой шашки запускаем поиск цепочек.
            // captured — буфер снятых в текущей цепочке (максимум 20 шашек),
            // usedMask — отметка "через какую шашку уже прыгали" (турецкий удар).
            int[] captured = new int[Board.CELLS];
            boolean[] usedAsJumped = new boolean[Board.CELLS];

            // Временная доска, из которой удаляются пойманные по ходу цепочки.
            Board work = b.copy();
            captureDfs(work, idx, idx, white, Board.isKing(p),
                       captured, 0, usedAsJumped, out);
        }
    }

    /**
     * Рекурсивный поиск цепочек взятия.
     *
     * @param b            рабочая доска (пойманные по ходу цепочки уже удалены)
     * @param startFrom    начальная клетка исходного хода (для Move.from)
     * @param pos          текущее положение бьющей шашки
     * @param white        чей это цвет
     * @param isKing       является ли бьющая шашка дамкой СЕЙЧАС
     * @param captured     накопленный массив индексов снятых шашек
     * @param capCount     сколько уже снято
     * @param usedAsJumped отметки "через эту шашку уже прыгали"
     * @param out          результирующий список ходов
     */
    private static void captureDfs(Board b, int startFrom, int pos, boolean white,
                                   boolean isKing, int[] captured, int capCount,
                                   boolean[] usedAsJumped, MoveList out) {

        boolean foundAny = false;

        if (isKing) {
            // Дамка бьёт по всей диагонали
            int r = Board.rowOf(pos);
            int c = Board.colOf(pos);
            for (int d = 0; d < 4; d++) {
                int nr = r + DR[d];
                int nc = c + DC[d];
                // идём по пустым клеткам до первой фигуры
                while (Board.inBounds(nr, nc) && b.get(nr, nc) == Board.EMPTY) {
                    nr += DR[d];
                    nc += DC[d];
                }
                if (!Board.inBounds(nr, nc)) continue;
                int victim = Board.index(nr, nc);
                byte vp = b.get(victim);
                if (vp == Board.EMPTY) continue;
                if (white == Board.isWhite(vp)) continue;   // своя — нельзя
                if (usedAsJumped[victim]) continue;         // турецкий удар

                // Клетки приземления за жертвой — все свободные подряд
                int lr = nr + DR[d];
                int lc = nc + DC[d];
                while (Board.inBounds(lr, lc) && b.get(lr, lc) == Board.EMPTY) {
                    int land = Board.index(lr, lc);

                    // Симулируем: убираем жертву, ставим дамку на land
                    b.set(victim, Board.EMPTY);
                    b.set(pos, Board.EMPTY);
                    b.set(land, Board.WHITE_KING); // временно, чтобы isWhite работал
                    if (!white) b.set(land, Board.BLACK_KING);

                    int[] newCap = appendCapture(captured, capCount, victim);
                    usedAsJumped[victim] = true;

                    boolean nextFound = false;
                    // Проверяем, есть ли ещё взятия с land
                    nextFound = hasAnyKingCaptureFrom(b, land, white, usedAsJumped);

                    if (nextFound) {
                        captureDfs(b, startFrom, land, white, true,
                                   newCap, capCount + 1, usedAsJumped, out);
                    } else {
                        // Цепочка закончилась — фиксируем ход
                        boolean promo = false; // дамка уже дамка
                        out.add(Move.capture(startFrom, land, trim(newCap, capCount + 1),
                                             capCount + 1, promo));
                    }

                    // откат
                    usedAsJumped[victim] = false;
                    b.set(land, Board.EMPTY);
                    b.set(pos, (byte) (white ? Board.WHITE_KING : Board.BLACK_KING));
                    b.set(victim, vp);

                    lr += DR[d];
                    lc += DC[d];
                }
                foundAny |= true;
            }
        } else {
            // Простая шашка бьёт в любом из 4 направлений
            int r = Board.rowOf(pos);
            int c = Board.colOf(pos);
            for (int d = 0; d < 4; d++) {
                int vr = r + DR[d];
                int vc = c + DC[d];
                int lr = r + 2 * DR[d];
                int lc = c + 2 * DC[d];
                if (!Board.inBounds(lr, lc)) continue;
                if (b.get(lr, lc) != Board.EMPTY) continue;

                byte vp = b.get(vr, vc);
                if (vp == Board.EMPTY) continue;
                if (white == Board.isWhite(vp)) continue;

                int victim = Board.index(vr, vc);
                if (usedAsJumped[victim]) continue;

                int land = Board.index(lr, lc);

                // Симуляция хода
                b.set(victim, Board.EMPTY);
                b.set(pos, Board.EMPTY);

                // Превращение в дамку, если достигли последней горизонтали
                boolean becameKing = isPromotionRow(lr, white);
                byte placed = becameKing
                        ? (white ? Board.WHITE_KING : Board.BLACK_KING)
                        : (white ? Board.WHITE_MAN   : Board.BLACK_MAN);
                b.set(land, placed);

                int[] newCap = appendCapture(captured, capCount, victim);
                usedAsJumped[victim] = true;

                boolean nextFound = becameKing
                        ? hasAnyKingCaptureFrom(b, land, white, usedAsJumped)
                        : hasAnyManCaptureFrom(b, land, white, usedAsJumped);

                if (nextFound) {
                    captureDfs(b, startFrom, land, white, becameKing,
                               newCap, capCount + 1, usedAsJumped, out);
                } else {
                    out.add(Move.capture(startFrom, land, trim(newCap, capCount + 1),
                                         capCount + 1, becameKing));
                }

                // откат
                usedAsJumped[victim] = false;
                b.set(land, Board.EMPTY);
                b.set(pos, (byte) (white ? Board.WHITE_MAN : Board.BLACK_MAN));
                b.set(victim, vp);

                foundAny |= true;
            }
        }
        // foundAny здесь не нужен для рекурсии: проверка наличия хода
        // делается через hasAny*CaptureFrom; оставил для ясности.
    }

    // ------------------------------------------------------------------
    //  Вспомогательные
    // ------------------------------------------------------------------

    /** Есть ли у простой шашки на pos хотя бы одно взятие. */
    private static boolean hasAnyManCaptureFrom(Board b, int pos, boolean white,
                                                boolean[] usedAsJumped) {
        int r = Board.rowOf(pos);
        int c = Board.colOf(pos);
        for (int d = 0; d < 4; d++) {
            int vr = r + DR[d];
            int vc = c + DC[d];
            int lr = r + 2 * DR[d];
            int lc = c + 2 * DC[d];
            if (!Board.inBounds(lr, lc)) continue;
            if (b.get(lr, lc) != Board.EMPTY) continue;
            byte vp = b.get(vr, vc);
            if (vp == Board.EMPTY) continue;
            if (white == Board.isWhite(vp)) continue;
            if (usedAsJumped[Board.index(vr, vc)]) continue;
            return true;
        }
        return false;
    }

    /** Есть ли у дамки на pos хотя бы одно взятие. */
    private static boolean hasAnyKingCaptureFrom(Board b, int pos, boolean white,
                                                 boolean[] usedAsJumped) {
        int r = Board.rowOf(pos);
        int c = Board.colOf(pos);
        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            while (Board.inBounds(nr, nc) && b.get(nr, nc) == Board.EMPTY) {
                nr += DR[d];
                nc += DC[d];
            }
            if (!Board.inBounds(nr, nc)) continue;
            int victim = Board.index(nr, nc);
            byte vp = b.get(victim);
            if (vp == Board.EMPTY) continue;
            if (white == Board.isWhite(vp)) continue;
            if (usedAsJumped[victim]) continue;
            int lr = nr + DR[d];
            int lc = nc + DC[d];
            if (!Board.inBounds(lr, lc)) continue;
            if (b.get(lr, lc) != Board.EMPTY) continue;
            return true;
        }
        return false;
    }

    private static boolean isPromotionRow(int row, boolean white) {
        return white ? row == 0 : row == Board.SIZE - 1;
    }

    private static int[] appendCapture(int[] src, int count, int victim) {
        int[] dst = new int[count + 1];
        System.arraycopy(src, 0, dst, 0, count);
        dst[count] = victim;
        return dst;
    }

    private static int[] trim(int[] src, int count) {
        int[] dst = new int[count];
        System.arraycopy(src, 0, dst, 0, count);
        return dst;
    }
}