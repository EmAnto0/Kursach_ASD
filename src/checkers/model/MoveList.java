package checkers.model;

/**
 * Свой динамический массив ходов (вместо запрещённого ArrayList).
 * Реализация — обычный массив с ручным удвоением ёмкости.
 */
public final class MoveList {

    private Move[] data;
    private int size;

    public MoveList() {
        this(16);
    }

    public MoveList(int initialCapacity) {
        this.data = new Move[Math.max(4, initialCapacity)];
        this.size = 0;
    }

    public void add(Move m) {
        if (size == data.length) {
            Move[] bigger = new Move[data.length * 2];
            System.arraycopy(data, 0, bigger, 0, size);
            data = bigger;
        }
        data[size++] = m;
    }

    public Move get(int i) {
        if (i < 0 || i >= size) throw new IndexOutOfBoundsException("i=" + i + ", size=" + size);
        return data[i];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) data[i] = null;
        size = 0;
    }

    /** Копия списка (для рекурсии в дереве поиска). */
    public MoveList copy() {
        MoveList c = new MoveList(size == 0 ? 4 : size);
        System.arraycopy(data, 0, c.data, 0, size);
        c.size = size;
        return c;
    }
}