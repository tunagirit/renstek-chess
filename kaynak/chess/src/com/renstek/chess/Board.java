package com.renstek.chess;

/** Satranç kuralları: konum, hamle üretimi, yapma ve geri alma, notasyon. Android'den bağımsız; arama sırasında nesne üretmez. */
final class Board {
    static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;
    static final String START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    private static final String LETTERS = ".PNBRQK..pnbrqk";
    // Hamlenin özel türleri (17. bitten sonra)
    static final int EP = 1 << 17, CASTLE = 2 << 17, DOUBLE = 4 << 17;
    private static final int[][] STEPS = {null, null, {14, 18, 31, 33, -14, -18, -31, -33}, {15, 17, -15, -17}, {1, -1, 16, -16}, {1, -1, 16, -16, 15, 17, -15, -17}, {1, -1, 16, -16, 15, 17, -15, -17}};
    private static final int[] PROMO = {QUEEN, KNIGHT, ROOK, BISHOP};
    private static final long[][] RANDOM = new long[16][128];
    private static final long[] CASTLES = new long[16], EPS = new long[8];
    private static final long BLACK;
    private static final int[] KEEP = new int[128];

    static {
        java.util.Random r = new java.util.Random(20270102);
        for (int i = 0; i < 16; i++) {
            CASTLES[i] = r.nextLong();
            for (int j = 0; j < 128; j++) RANDOM[i][j] = r.nextLong();
        }
        for (int i = 0; i < 8; i++) EPS[i] = r.nextLong();
        BLACK = r.nextLong();
        for (int i = 0; i < 128; i++) KEEP[i] = 15;
        KEEP[0] = 13;
        KEEP[7] = 14;
        KEEP[4] = 12;
        KEEP[0x70] = 7;
        KEEP[0x77] = 11;
        KEEP[0x74] = 3;
    }

    /** 0x88 tahta: kare = sıra * 16 + sütun; a1 0. Taş = tür, siyahta + 8. */
    final int[] sq = new int[128];
    final int[] king = new int[2];
    /** castle: 1 beyaz kısa, 2 beyaz uzun, 4 ve 8 siyah. */
    int turn, castle, ep = -1, half, full = 1;
    long key;
    /** Yapılan hamleler ve geri almak için gerekenler. */
    int n;
    int[] moves = new int[64], gone = new int[64], old = new int[64];
    long[] keys = new long[64];

    Board() {
        this(START);
    }

    Board(String fen) {
        String[] f = fen.split(" ");
        int r = 7, c = 0;
        for (int i = 0; i < f[0].length(); i++) {
            char x = f[0].charAt(i);
            if (x == '/') {
                r--;
                c = 0;
            } else if (x >= '1' && x <= '8') c += x - '0';
            else put(r * 16 + c++, LETTERS.indexOf(x));
        }
        turn = f[1].equals("b") ? 1 : 0;
        for (int i = 0; i < 4; i++) if (f[2].indexOf("KQkq".charAt(i)) >= 0) castle |= 1 << i;
        if (!f[3].equals("-")) passing(square(f[3]));
        half = f.length > 4 ? Integer.parseInt(f[4]) : 0;
        full = f.length > 5 ? Integer.parseInt(f[5]) : 1;
        key ^= CASTLES[castle] ^ (turn == 1 ? BLACK : 0);
    }

    /** Geçmişi de taşıyan kopya; tekrar kuralı arka planda da işler. */
    Board(Board b) {
        System.arraycopy(b.sq, 0, sq, 0, 128);
        king[0] = b.king[0];
        king[1] = b.king[1];
        turn = b.turn;
        castle = b.castle;
        ep = b.ep;
        half = b.half;
        full = b.full;
        key = b.key;
        n = b.n;
        moves = (int[]) b.moves.clone();
        gone = (int[]) b.gone.clone();
        old = (int[]) b.old.clone();
        keys = (long[]) b.keys.clone();
    }

    static int square(String s) {
        return (s.charAt(1) - '1') * 16 + s.charAt(0) - 'a';
    }

    static String name(int s) {
        return "" + (char) ('a' + (s & 7)) + (char) ('1' + (s >> 4));
    }

    static int from(int m) {
        return m & 127;
    }

    static int to(int m) {
        return m >> 7 & 127;
    }

    static int promo(int m) {
        return m >> 14 & 7;
    }

    String fen() {
        StringBuffer s = new StringBuffer();
        for (int r = 7; r >= 0; r--) {
            int gap = 0;
            for (int c = 0; c < 8; c++) {
                int p = sq[r * 16 + c];
                if (p == 0) {
                    gap++;
                    continue;
                }
                if (gap > 0) s.append(gap);
                gap = 0;
                s.append(LETTERS.charAt(p));
            }
            if (gap > 0) s.append(gap);
            if (r > 0) s.append('/');
        }
        s.append(turn == 0 ? " w " : " b ");
        for (int i = 0; i < 4; i++) if ((castle >> i & 1) != 0) s.append("KQkq".charAt(i));
        if (castle == 0) s.append('-');
        return s.append(' ').append(ep < 0 ? "-" : name(ep)).append(' ').append(half).append(' ').append(full).toString();
    }

    private void put(int s, int p) {
        sq[s] = p;
        key ^= RANDOM[p][s];
        if ((p & 7) == KING) king[p >> 3] = s;
    }

    private void take(int s) {
        key ^= RANDOM[sq[s]][s];
        sq[s] = 0;
    }

    /** Geçerken alma karesi yalnızca yanında alabilecek piyon varsa yazılır; yoksa tekrar sayımı yanılır. */
    private void passing(int s) {
        ep = -1;
        int from = s + (s >> 4 == 2 ? 16 : -16), pawn = s >> 4 == 2 ? PAWN + 8 : PAWN;
        if ((from - 1 & 0x88) == 0 && sq[from - 1] == pawn || (from + 1 & 0x88) == 0 && sq[from + 1] == pawn) {
            ep = s;
            key ^= EPS[s & 7];
        }
    }

    void make(int m) {
        if (n == moves.length) {
            int[] a = new int[n * 2], b = new int[n * 2], c = new int[n * 2];
            long[] k = new long[n * 2];
            System.arraycopy(moves, 0, a, 0, n);
            System.arraycopy(gone, 0, b, 0, n);
            System.arraycopy(old, 0, c, 0, n);
            System.arraycopy(keys, 0, k, 0, n);
            moves = a;
            gone = b;
            old = c;
            keys = k;
        }
        int f = m & 127, t = m >> 7 & 127, p = sq[f], x = sq[t];
        moves[n] = m;
        gone[n] = x;
        old[n] = castle | ep + 1 << 4 | half << 12;
        keys[n++] = key;
        if (ep >= 0) key ^= EPS[ep & 7];
        ep = -1;
        half++;
        if (x != 0) {
            take(t);
            half = 0;
        }
        take(f);
        int q = m >> 14 & 7;
        put(t, q != 0 ? q | p & 8 : p);
        if ((p & 7) == PAWN) {
            half = 0;
            if ((m & DOUBLE) != 0) passing((f + t) / 2);
            else if ((m & EP) != 0) take(t + (turn == 0 ? -16 : 16));
        } else if ((m & CASTLE) != 0) {
            int r = t > f ? t + 1 : t - 2;
            put(t > f ? t - 1 : t + 1, sq[r]);
            take(r);
        }
        int c = castle & KEEP[f] & KEEP[t];
        if (c != castle) {
            key ^= CASTLES[castle] ^ CASTLES[c];
            castle = c;
        }
        if (turn == 1) full++;
        turn ^= 1;
        key ^= BLACK;
    }

    void undo() {
        int m = moves[--n], f = m & 127, t = m >> 7 & 127, p = sq[t];
        turn ^= 1;
        if (turn == 1) full--;
        if ((m >> 14 & 7) != 0) p = PAWN | p & 8;
        sq[f] = p;
        sq[t] = gone[n];
        if ((p & 7) == KING) king[turn] = f;
        if ((m & EP) != 0) sq[t + (turn == 0 ? -16 : 16)] = PAWN | (turn ^ 1) << 3;
        else if ((m & CASTLE) != 0) {
            int r = t > f ? t + 1 : t - 2, a = t > f ? t - 1 : t + 1;
            sq[r] = sq[a];
            sq[a] = 0;
        }
        castle = old[n] & 15;
        ep = (old[n] >> 4 & 255) - 1;
        half = old[n] >> 12;
        key = keys[n];
    }

    /** Sırayı karşıya verir (yalnızca arama); eski durum unskip için döner. */
    int skip() {
        int e = ep;
        if (ep >= 0) key ^= EPS[ep & 7];
        ep = -1;
        turn ^= 1;
        key ^= BLACK;
        // Tekrar sayımı sıra verilen yerin öncesine bakmasın
        int h = half;
        half = 0;
        return e + 1 | h << 8;
    }

    void unskip(int was) {
        turn ^= 1;
        key ^= BLACK;
        ep = (was & 255) - 1;
        half = was >> 8;
        if (ep >= 0) key ^= EPS[ep & 7];
    }

    boolean attacked(int s, int by) {
        int b = by << 3, d = by == 0 ? -16 : 16, a = s + d - 1;
        if ((a & 0x88) == 0 && sq[a] == (PAWN | b)) return true;
        a += 2;
        if ((a & 0x88) == 0 && sq[a] == (PAWN | b)) return true;
        for (int i = 0; i < 8; i++) {
            a = s + STEPS[KNIGHT][i];
            if ((a & 0x88) == 0 && sq[a] == (KNIGHT | b)) return true;
            int step = STEPS[KING][i];
            a = s + step;
            if ((a & 0x88) == 0 && sq[a] == (KING | b)) return true;
            while ((a & 0x88) == 0 && sq[a] == 0) a += step;
            if ((a & 0x88) == 0 && (sq[a] == (QUEEN | b) || sq[a] == ((i < 4 ? ROOK : BISHOP) | b))) return true;
        }
        return false;
    }

    boolean check() {
        return attacked(king[turn], turn ^ 1);
    }

    /** Son hamleyi yapan kendi şahını açıkta bıraktı mı? */
    boolean exposed() {
        return attacked(king[turn ^ 1], turn);
    }

    /** Hamleleri o'dan başlayarak yazar, sonunu döndürür; şahı açıkta bırakanlar ayıklanmamıştır. loud: yalnızca alış ve terfi. */
    int gen(int[] out, int o, boolean loud) {
        int us = turn << 3;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) {
                s += 7;
                continue;
            }
            int p = sq[s];
            if (p == 0 || (p & 8) != us) continue;
            int k = p & 7;
            if (k == PAWN) {
                int d = turn == 0 ? 16 : -16, t = s + d, last = turn == 0 ? 7 : 0;
                for (int i = -1; i < 2; i += 2) {
                    int a = t + i;
                    if ((a & 0x88) != 0) continue;
                    if (sq[a] != 0 && (sq[a] & 8) != us) o = pawn(out, o, s, a, last);
                    else if (a == ep) out[o++] = s | a << 7 | EP;
                }
                if (sq[t] == 0) {
                    if (t >> 4 == last) o = pawn(out, o, s, t, last);
                    else if (!loud) {
                        out[o++] = s | t << 7;
                        if (s >> 4 == (turn == 0 ? 1 : 6) && sq[t + d] == 0) out[o++] = s | t + d << 7 | DOUBLE;
                    }
                }
                continue;
            }
            int[] st = STEPS[k];
            boolean slide = k >= BISHOP && k <= QUEEN;
            for (int i = 0; i < st.length; i++) {
                for (int t = s + st[i]; (t & 0x88) == 0; t += st[i]) {
                    int x = sq[t];
                    if (x != 0) {
                        if ((x & 8) != us) out[o++] = s | t << 7;
                        break;
                    }
                    if (!loud) out[o++] = s | t << 7;
                    if (!slide) break;
                }
            }
            if (k == KING && !loud && castle >> turn * 2 != 0) {
                int home = turn * 0x70 + 4, by = turn ^ 1;
                if (s != home || (castle >> turn * 2 & 3) == 0 || attacked(s, by)) continue;
                if ((castle >> turn * 2 & 1) != 0 && sq[s + 1] == 0 && sq[s + 2] == 0 && !attacked(s + 1, by)) out[o++] = s | s + 2 << 7 | CASTLE;
                if ((castle >> turn * 2 & 2) != 0 && sq[s - 1] == 0 && sq[s - 2] == 0 && sq[s - 3] == 0 && !attacked(s - 1, by)) out[o++] = s | s - 2 << 7 | CASTLE;
            }
        }
        return o;
    }

    private static int pawn(int[] out, int o, int s, int t, int last) {
        if (t >> 4 != last) out[o++] = s | t << 7;
        else for (int i = 0; i < 4; i++) out[o++] = s | t << 7 | PROMO[i] << 14;
        return o;
    }

    int[] legal() {
        int[] a = new int[256];
        int c = gen(a, 0, false), k = 0;
        for (int i = 0; i < c; i++) {
            make(a[i]);
            if (!exposed()) a[k++] = a[i];
            undo();
        }
        int[] r = new int[k];
        System.arraycopy(a, 0, r, 0, k);
        return r;
    }

    /** "e2e4" ya da "e7e8q"; geçersizse 0. */
    int parse(String s) {
        int f = square(s), t = square(s.substring(2)), q = s.length() > 4 ? LETTERS.indexOf(s.charAt(4)) - 8 : 0;
        int[] a = legal();
        for (int i = 0; i < a.length; i++) if (from(a[i]) == f && to(a[i]) == t && promo(a[i]) == q) return a[i];
        return 0;
    }

    static String code(int m) {
        return name(from(m)) + name(to(m)) + (promo(m) > 0 ? "" + LETTERS.charAt(promo(m) + 8) : "");
    }

    /** Kısa yazım (Nf3, exd5, O-O, e8=Q+). Hamle henüz yapılmamış olmalı. */
    String san(int m) {
        int f = from(m), t = to(m), k = sq[f] & 7;
        StringBuffer s = new StringBuffer();
        if ((m & CASTLE) != 0) s.append(t > f ? "O-O" : "O-O-O");
        else {
            boolean x = sq[t] != 0 || (m & EP) != 0;
            if (k == PAWN) {
                if (x) s.append((char) ('a' + (f & 7)));
            } else {
                s.append(LETTERS.charAt(k));
                boolean twin = false, file = false, rank = false;
                int[] a = legal();
                for (int i = 0; i < a.length; i++) {
                    int g = from(a[i]);
                    if (g == f || to(a[i]) != t || sq[g] != sq[f]) continue;
                    twin = true;
                    if ((g & 7) == (f & 7)) file = true;
                    if (g >> 4 == f >> 4) rank = true;
                }
                if (twin && (!file || rank)) s.append((char) ('a' + (f & 7)));
                if (file) s.append((char) ('1' + (f >> 4)));
            }
            if (x) s.append('x');
            s.append(name(t));
            if (promo(m) > 0) s.append('=').append(LETTERS.charAt(promo(m)));
        }
        make(m);
        if (check()) s.append(legal().length == 0 ? '#' : '+');
        undo();
        return s.toString();
    }

    /** Bu konum daha önce kaç kez oluştu? */
    int repeats() {
        int c = 0;
        for (int i = n - 2; i >= 0 && i >= n - half; i -= 2) if (keys[i] == key) c++;
        return c;
    }

    /** İki tarafta da mat edecek taş yok mu? */
    boolean bare() {
        return weak(0) && weak(1) && !(minors() > 1 && !sameBishops());
    }

    private int minors() {
        int c = 0;
        for (int s = 0; s < 120; s++) if ((s & 0x88) == 0 && ((sq[s] & 7) == KNIGHT || (sq[s] & 7) == BISHOP)) c++;
        return c;
    }

    private boolean sameBishops() {
        int seen = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) continue;
            int k = sq[s] & 7;
            if (k == KNIGHT) return false;
            if (k == BISHOP) seen |= 1 << ((s >> 4) + s & 1);
        }
        return seen < 3;
    }

    /** Tek başına mat edemez: en çok bir hafif taşı ya da aynı renkte filleri var. */
    boolean weak(int side) {
        int knights = 0, colors = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0 || sq[s] == 0 || sq[s] >> 3 != side) continue;
            int k = sq[s] & 7;
            if (k == PAWN || k == ROOK || k == QUEEN) return false;
            if (k == KNIGHT) knights++;
            if (k == BISHOP) colors |= 1 << ((s >> 4) + s & 1);
        }
        return knights == 0 && colors < 3 || knights == 1 && colors == 0;
    }
}
