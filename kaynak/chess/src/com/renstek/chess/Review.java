package com.renstek.chess;

/** Bitmiş maçın hamle hamle değerlendirmesi. Android'den bağımsız; step() her çağrıda bir hamleye bakar. */
final class Review {
    static final int BRILLIANT = 0, GREAT = 1, BEST = 2, EXCELLENT = 3, GOOD = 4, BOOK = 5, FORCED = 6, INACCURACY = 7, MISTAKE = 8, MISSED_WIN = 9, MISS = 10, BLUNDER = 11, KINDS = 12;
    private static final int[] WORTH = {0, 1, 3, 3, 5, 9, 99};

    final int count;
    /** Değerlendirilen hamle sayısı. */
    volatile int n;
    final int[] kind;
    /** Hamleden sonra beyaz açısından puan (piyon = 100); cp[0] ilk konum. */
    final int[] cp;
    /** Oynanabilecek en iyi hamle. */
    final int[] best;
    /** Hamlenin kazanma ihtimalinden götürdüğü (0-1). */
    private final double[] loss;
    private final int[] moves;
    private final Board b;
    private boolean opening;

    Review(Game g) {
        count = g.b.n;
        kind = new int[count];
        cp = new int[count + 1];
        best = new int[count];
        loss = new double[count];
        moves = new int[count];
        System.arraycopy(g.b.moves, 0, moves, 0, count);
        b = new Board(g.start);
        opening = g.start.equals(Board.START);
    }

    /** Kazanma ihtimali: puanı bir tahminle 0-1 arasına çevirir (Lichess'in yayınladığı eğri). */
    static double hope(int cp) {
        if (cp > Brain.WON) return 1;
        if (cp < -Brain.WON) return 0;
        return 1 / (1 + Math.exp(-.00368208 * cp));
    }

    /** book: açılışlardaki konumların anahtarları. Yarıda durdurulursa false. */
    boolean step(Brain e, java.util.HashSet book, int ms) {
        int i = n, m = moves[i], side = b.turn;
        int[] r = e.judge(b, m, ms);
        if (r == null) return false;
        int top = Math.max(r[1], r[2]), got = r[2], other = r[3];
        boolean same = r[0] == m || r[2] >= r[1];
        double w = hope(top), a = hope(got), lost = same ? 0 : Math.max(0, w - a);
        int took = WORTH[b.sq[Board.to(m)] & 7], man = WORTH[b.sq[Board.from(m)] & 7];
        boolean back = i > 0 && took > 0 && Board.to(moves[i - 1]) == Board.to(m) && b.gone[i - 1] != 0;
        int choices = b.legal().length;
        if (i == 0) cp[0] = side == 0 ? top : -top;
        b.make(m);
        opening &= book.contains(Long.valueOf(b.key));
        boolean mate = b.check() && b.legal().length == 0;
        // Taşı ya da fazlasını bile bile bırakmak: karşı taraf o karede kazançlı alabiliyor
        boolean gift = man >= 3 && man < 99 && swap(b, Board.to(m)) - took >= 2;
        int k;
        if (choices == 1) k = FORCED;
        else if (opening) k = BOOK;
        else if (mate) k = gift ? BRILLIANT : BEST;
        // Zaten kazanılmış konumda gereksiz feda muhteşem sayılmaz
        else if (lost <= .01 && gift && a >= .5 && (same ? other == Brain.NONE || hope(other) < .95 : w < .95)) k = BRILLIANT;
        else if (same && other != Brain.NONE && !back && a > .4 && w - hope(other) > .15) k = GREAT;
        else if (same) k = BEST;
        else if (lost < .02) k = EXCELLENT;
        else if (lost < .05) k = GOOD;
        else if (w >= .9 && a < .7 && a >= .4) k = MISSED_WIN;
        else if (lost >= .1 && a >= .4 && i > 0 && loss[i - 1] >= .1) k = MISS;
        else k = lost < .1 ? INACCURACY : lost < .2 ? MISTAKE : BLUNDER;
        kind[i] = k;
        loss[i] = k == FORCED || k == BOOK ? 0 : lost;
        best[i] = same ? m : r[0];
        cp[i + 1] = side == 0 ? got : -got;
        n = i + 1;
        return true;
    }

    boolean done() {
        return n >= count;
    }

    /** Sıradaki taraf bu karedeki taşı alırsa değiş tokuşun sonunda ne kazanır. */
    private static int swap(Board b, int square) {
        int[] a = b.legal();
        int pick = 0, low = 1000;
        for (int i = 0; i < a.length; i++) if (Board.to(a[i]) == square) {
            int v = WORTH[b.sq[Board.from(a[i])] & 7];
            if (v < low) {
                low = v;
                pick = a[i];
            }
        }
        if (pick == 0) return 0;
        int gain = WORTH[b.sq[square] & 7];
        b.make(pick);
        gain -= swap(b, square);
        b.undo();
        return Math.max(0, gain);
    }

    int side(int ply) {
        return b.turn + b.n + ply & 1;
    }

    /** İsabet yüzdesi: hamlelerin kaybettirdiği ihtimalden (Lichess'in yayınladığı eğri). */
    int accuracy(int side) {
        double sum = 0, turned = 0;
        int c = 0;
        for (int i = 0; i < n; i++) if (side(i) == side) {
            double v = Math.max(1, Math.min(100, 103.1668 * Math.exp(-4.354 * loss[i]) - 3.1669));
            sum += v;
            turned += 1 / v;
            c++;
        }
        return c == 0 ? 0 : (int) Math.round((sum / c + c / turned) / 2);
    }

    int total(int side, int k) {
        int c = 0;
        for (int i = 0; i < n; i++) if (side(i) == side && kind[i] == k) c++;
        return c;
    }

    String save() {
        StringBuffer s = new StringBuffer().append(accuracy(0)).append(';').append(accuracy(1)).append(';').append(cp[0]);
        for (int i = 0; i < count; i++) s.append(';').append((char) ('a' + kind[i])).append(cp[i + 1]).append(',').append(Math.round(loss[i] * 1000)).append(',').append(best[i] == moves[i] ? "" : Integer.toString(best[i], 36));
        return s.toString();
    }

    /** Bozuk kayıtta null; maç yeniden değerlendirilir. */
    static Review load(Game g, String s) {
        try {
            Review r = new Review(g);
            String[] f = s.split(";");
            if (f.length != r.count + 3) return null;
            r.cp[0] = Integer.parseInt(f[2]);
            for (int i = 0; i < r.count; i++) {
                String[] p = f[i + 3].split(",", -1);
                r.kind[i] = p[0].charAt(0) - 'a';
                if (r.kind[i] < 0 || r.kind[i] >= KINDS) return null;
                r.cp[i + 1] = Integer.parseInt(p[0].substring(1));
                r.loss[i] = Integer.parseInt(p[1]) / 1000.0;
                r.best[i] = p[2].length() == 0 ? r.moves[i] : Integer.parseInt(p[2], 36);
                r.b.make(r.moves[i]);
            }
            r.n = r.count;
            return r;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Açılışlar: her satır peş peşe dört harflik hamleler; geçilen bütün konumlar kitaptandır. */
    static java.util.HashSet book(String lines) {
        java.util.HashSet h = new java.util.HashSet();
        String[] l = lines.split("\n");
        for (int i = 0; i < l.length; i++) {
            Board b = new Board(Board.START);
            for (int j = 0; j + 4 <= l[i].length(); j += 4) {
                b.make(b.parse(l[i].substring(j, j + 4)));
                h.add(Long.valueOf(b.key));
            }
        }
        return h;
    }
}
