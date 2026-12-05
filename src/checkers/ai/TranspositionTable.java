package checkers.ai;

/**
 * Своя хеш-таблица для кэша позиций (transposition table).
 * Без java.util.HashMap: массив + цепочки (chaining).
 *
 * Хранит: ключ Zobrist, глубину, значение, тип узла (точное / нижняя / верхняя оценка).
 */
public final class TranspositionTable {

    public static final byte EXACT  = 0;
    public static final byte LOWER  = 1; // alpha-cutoff
    public static final byte UPPER  = 2; // beta-cutoff

    public static final class Entry {
        public long key;
        public int  depth;
        public int  value;
        public byte flag;
        public Entry next;
    }

    private final Entry[] buckets;
    private final int mask;

    public TranspositionTable(int capacityPow2) {
        int cap = 1;
        while (cap < capacityPow2) cap <<= 1;
        buckets = new Entry[cap];
        mask = cap - 1;
    }

    public TranspositionTable() {
        this(1 << 16); // ~65k корзин
    }

    public void store(long key, int depth, int value, byte flag) {
        int idx = (int) (key & mask);
        Entry e = buckets[idx];
        // ищем, нет ли уже такой же позиции — обновим
        while (e != null) {
            if (e.key == key) {
                if (depth >= e.depth) {
                    e.depth = depth;
                    e.value = value;
                    e.flag = flag;
                }
                return;
            }
            e = e.next;
        }
        Entry ne = new Entry();
        ne.key = key;
        ne.depth = depth;
        ne.value = value;
        ne.flag = flag;
        ne.next = buckets[idx];
        buckets[idx] = ne;
    }

    /** Вернуть запись или null. */
    public Entry lookup(long key) {
        int idx = (int) (key & mask);
        Entry e = buckets[idx];
        while (e != null) {
            if (e.key == key) return e;
            e = e.next;
        }
        return null;
    }

    public void clear() {
        for (int i = 0; i < buckets.length; i++) buckets[i] = null;
    }
}