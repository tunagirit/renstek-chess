package com.renstek.chess;

/** Bulmaca paketi: zorluk puanına göre sıralı; her bulmacada konum, rakibin son hamlesi ve çözüm. */
final class Puzzles {
    static final int MIX = 0, MATE1 = 1, MATE2 = 2, MATE3 = 3, LONG = 4, TACTIC = 5, ENDING = 6, MATES = 7;
    private final byte[] d;
    private final int[] at;
    final int count;

    Puzzles(byte[] d) {
        this.d = d;
        count = word(0);
        at = new int[count];
        int p = 2;
        for (int i = 0; i < count; i++) {
            at[i] = p;
            int pieces = 0;
            for (int j = 0; j < 8; j++) for (int v = d[p + 4 + j] & 255; v != 0; v &= v - 1) pieces++;
            p += 12 + (pieces + 1) / 2 + 2 * (d[p + 2] >> 4 & 15);
        }
    }

    private int word(int p) {
        return (d[p] & 255) << 8 | d[p + 1] & 255;
    }

    int rating(int i) {
        return word(at[i]);
    }

    int kind(int i) {
        return d[at[i] + 2] & 15;
    }

    boolean fits(int i, int kind) {
        int k = kind(i);
        return kind == MIX || k == kind || kind == MATES && k <= LONG;
    }

    Board board(int i) {
        int p = at[i], flags = d[p + 3] & 255, q = p + 12, half = 0;
        StringBuffer s = new StringBuffer();
        for (int r = 7; r >= 0; r--) {
            for (int c = 0; c < 8; c++) {
                if ((d[p + 4 + r] >> c & 1) == 0) s.append('1');
                else {
                    s.append(".PNBRQK..pnbrqk".charAt(d[q + half / 2] >> (half % 2 == 0 ? 4 : 0) & 15));
                    half++;
                }
            }
            if (r > 0) s.append('/');
        }
        s.append((flags & 1) == 0 ? " w " : " b ");
        for (int j = 0; j < 4; j++) if ((flags >> j + 1 & 1) != 0) s.append("KQkq".charAt(j));
        if ((flags >> 1 & 15) == 0) s.append('-');
        return new Board(s.append(" - 0 1").toString());
    }

    /** İlki rakibin hamlesi, gerisi çözüm: from | to << 7 | terfi << 14. */
    int[] moves(int i) {
        int p = at[i], n = d[p + 2] >> 4 & 15, pieces = 0;
        for (int j = 0; j < 8; j++) for (int v = d[p + 4 + j] & 255; v != 0; v &= v - 1) pieces++;
        int q = p + 12 + (pieces + 1) / 2;
        int[] m = new int[n];
        for (int j = 0; j < n; j++) {
            int w = word(q + 2 * j), f = w & 63, t = w >> 6 & 63;
            m[j] = (f >> 3) * 16 + (f & 7) | (t >> 3) * 16 + (t & 7) << 7 | (w >> 12 & 7) << 14;
        }
        return m;
    }

    /** Puana en yakın, daha önce sorulmamış bulmaca; hepsi bittiyse -1. */
    int near(int rating, int kind, byte[] done, java.util.Random r) {
        int lo = 0, hi = count;
        while (lo < hi) {
            int m = lo + hi >> 1;
            if (rating(m) < rating) lo = m + 1;
            else hi = m;
        }
        int[] found = new int[40];
        int n = 0;
        for (int a = lo - 1, b = lo; n < 40 && (a >= 0 || b < count); ) {
            int i = b >= count || a >= 0 && rating - rating(a) <= rating(b) - rating ? a-- : b++;
            if ((done[i >> 3] >> (i & 7) & 1) == 0 && fits(i, kind)) found[n++] = i;
        }
        return n == 0 ? -1 : found[r.nextInt(n)];
    }

    /** Günün bulmacası: orta zorlukta, her gün başka. */
    int daily(int day) {
        int a = first(1250), b = first(1750);
        return a + (int) ((day * 2654435761L & 0xFFFFFFFFL) % (b - a));
    }

    private int first(int rating) {
        int i = 0;
        while (i < count - 1 && rating(i) < rating) i++;
        return i;
    }
}
