package checkers.model;

/**
 * Доска 10x10 для международных шашек.
 * Хранится как одномерный массив byte[100] (быстрее и проще копировать/хешировать).
 *
 * Значения клеток:
 *   0  — пусто
 *   1  — белая простая шашка
 *   2  — белая дамка
 *  -1  — чёрная простая шашка
 *  -2  — чёрная дамка
 *
 * Индексация: index = row * SIZE + col, row 0 — верхняя строка, col 0 — левый столбец.
 * Тёмные (игровые) поля — те, где (row + col) нечётное.
 */
public final class Board {

    public static final int SIZE = 10;
    public static final int CELLS = SIZE * SIZE;

    public static final byte EMPTY       = 0;
    public static final byte WHITE_MAN   = 1;
    public static final byte WHITE_KING  = 2;
    public static final byte BLACK_MAN   = -1;
    public static final byte BLACK_KING  = -2;

    /** Массив клеток доски. */
    private final byte[] cells;

    /** Создаёт пустую доску. */
    public Board() {
        this.cells = new byte[CELLS];
    }

    /** Создаёт доску из готового массива (копирует). */
    public Board(byte[] source) {
        if (source.length != CELLS) {
            throw new IllegalArgumentException("Ожидалось " + CELLS + " клеток");
        }
        this.cells = new byte[CELLS];
        System.arraycopy(source, 0, this.cells, 0, CELLS);
    }

    /** Копия доски. */
    public Board copy() {
        return new Board(this.cells);
    }

    /** Индекс клетки по строке и столбцу. */
    public static int index(int row, int col) {
        return row * SIZE + col;
    }

    public static int rowOf(int index) {
        return index / SIZE;
    }

    public static int colOf(int index) {
        return index % SIZE;
    }

    public static boolean inBounds(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    /** Является ли поле игровым (тёмным). */
    public static boolean isPlayable(int row, int col) {
        return ((row + col) & 1) == 1;
    }

    public byte get(int row, int col) {
        return cells[index(row, col)];
    }

    public byte get(int index) {
        return cells[index];
    }

    public void set(int row, int col, byte value) {
        cells[index(row, col)] = value;
    }

    public void set(int index, byte value) {
        cells[index] = value;
    }

    /** Прямой доступ к массиву — только для чтения/копирования. */
    public byte[] raw() {
        return cells;
    }

    /** Стартовая расстановка международных шашек 10x10: по 20 шашек, 4 ряда. */
    public static Board initial() {
        Board b = new Board();
        // Чёрные — сверху (строки 0..3), белые — снизу (строки 6..9).
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < SIZE; col++) {
                if (isPlayable(row, col)) {
                    b.set(row, col, BLACK_MAN);
                }
            }
        }
        for (int row = 6; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                if (isPlayable(row, col)) {
                    b.set(row, col, WHITE_MAN);
                }
            }
        }
        return b;
    }

    public static boolean isWhite(byte piece) {
        return piece > 0;
    }

    public static boolean isBlack(byte piece) {
        return piece < 0;
    }

    public static boolean isKing(byte piece) {
        return piece == WHITE_KING || piece == BLACK_KING;
    }

    /** Печать доски в консоль (для отладки). */
    public void print() {
        System.out.println("   0 1 2 3 4 5 6 7 8 9");
        for (int row = 0; row < SIZE; row++) {
            System.out.printf("%2d ", row);
            for (int col = 0; col < SIZE; col++) {
                byte p = get(row, col);
                char c;
                switch (p) {
                    case WHITE_MAN:  c = 'w'; break;
                    case WHITE_KING: c = 'W'; break;
                    case BLACK_MAN:  c = 'b'; break;
                    case BLACK_KING: c = 'B'; break;
                    default:         c = '.'; break;
                }
                System.out.print(c + " ");
            }
            System.out.println();
        }
    }
}