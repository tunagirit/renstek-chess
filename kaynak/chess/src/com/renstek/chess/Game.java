package com.renstek.chess;

/** Bir oyunun durumu: konum, yazım, saatler, sonuç ve kayıt. Android'den bağımsız. */
final class Game {
    static final int FRIEND = 0;
    static final int MATE = 0, STALE = 1, REPEAT = 2, FIFTY = 3, MATERIAL = 4, TIME = 5, RESIGN = 6;

    final Board b;
    final String start;
    /** 0 iki kişi, 1-8 bilgisayarın seviyesi; me bilgisayara karşı oyuncunun rengi. */
    final int level, me;
    /** Süre (sn, 0 süresiz) ve hamle başına ek; left kalan (ms). */
    final int base, inc;
    final long[] left = new long[2];
    /** -1 sürüyor, 0 beyaz, 1 siyah, 2 berabere. */
    int winner = -1, why;
    /** Günün oyunuysa tarihi. */
    String day = "";
    /** İpucu ya da geri alma kullanıldı; böyle oyun Elo kazandırmaz. */
    boolean helped;
    /** Yapılan hamlelerin kısa yazımı. */
    String[] san = new String[64];

    Game(int level, int me, int base, int inc, String start) {
        this.level = level;
        this.me = me;
        this.base = base;
        this.inc = inc;
        this.start = start;
        b = new Board(start);
        left[0] = left[1] = base * 1000L;
    }

    boolean over() {
        return winner >= 0;
    }

    boolean human(int side) {
        return level == FRIEND || side == me;
    }

    void play(int m) {
        write(m);
        if (base > 0 && b.n > 1) left[b.turn ^ 1] += inc * 1000L;
        judge();
    }

    private void write(int m) {
        if (b.n == san.length) {
            String[] s = new String[b.n * 2];
            System.arraycopy(san, 0, s, 0, b.n);
            san = s;
        }
        String s = b.san(m);
        san[b.n] = s;
        b.make(m);
    }

    private void judge() {
        if (b.legal().length == 0) end(b.check() ? b.turn ^ 1 : 2, b.check() ? MATE : STALE);
        else if (b.bare()) end(2, MATERIAL);
        else if (b.repeats() >= 2) end(2, REPEAT);
        else if (b.half >= 100) end(2, FIFTY);
    }

    void end(int winner, int why) {
        this.winner = winner;
        this.why = why;
    }

    /** Sırası gelenin süresinden düşer; süre bittiyse oyun biter. */
    void tick(long ms) {
        if (base == 0 || over() || b.n == 0) return;
        int s = b.turn;
        left[s] = Math.max(0, left[s] - ms);
        // Rakibin mat edecek taşı yoksa süre bitse de berabere
        if (left[s] == 0) end(b.weak(s ^ 1) ? 2 : s ^ 1, TIME);
    }

    boolean canUndo() {
        return b.n > (level == FRIEND || b.turn == me ? level == FRIEND ? 0 : 1 : 0);
    }

    /** Bilgisayara karşı sıra yeniden oyuncuya gelene dek geri alır. */
    void undo() {
        if (!canUndo()) return;
        do b.undo();
        while (level != FRIEND && b.turn != me && b.n > 0);
        winner = -1;
    }

    /** İlk ply hamleden sonraki konum. */
    Board at(int ply) {
        Board r = new Board(start);
        for (int i = 0; i < ply; i++) r.make(b.moves[i]);
        return r;
    }

    /** Alınan taşların değeri: side'ın öndeliği. */
    static int ahead(Board b, int side) {
        int[] v = {0, 1, 3, 3, 5, 9, 0};
        int t = 0;
        for (int s = 0; s < 120; s++) if ((s & 0x88) == 0 && b.sq[s] != 0) t += b.sq[s] >> 3 == side ? v[b.sq[s] & 7] : -v[b.sq[s] & 7];
        return t;
    }

    String save() {
        StringBuffer s = new StringBuffer("1|");
        s.append(level).append('|').append(me).append('|').append(base).append('|').append(inc).append('|').append(left[0]).append('|').append(left[1]).append('|').append(winner).append('|').append(why).append('|').append(day).append('|').append(start).append('|');
        for (int i = 0; i < b.n; i++) s.append(i > 0 ? "," : "").append(Board.code(b.moves[i]));
        return s.append(helped ? "|h" : "|.").toString();
    }

    /** Bozuk ya da boş kayıtta null. */
    static Game load(String s) {
        try {
            String[] f = s.split("\\|");
            if (f.length < 13 || !f[0].equals("1")) return null;
            Game g = new Game(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]), f[10]);
            if (f[11].length() > 0) {
                String[] m = f[11].split(",");
                for (int i = 0; i < m.length; i++) {
                    int v = g.b.parse(m[i]);
                    if (v == 0) return null;
                    g.write(v);
                }
            }
            g.left[0] = Long.parseLong(f[5]);
            g.left[1] = Long.parseLong(f[6]);
            g.winner = Integer.parseInt(f[7]);
            g.why = Integer.parseInt(f[8]);
            g.day = f[9];
            g.helped = f[12].equals("h");
            return g;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
