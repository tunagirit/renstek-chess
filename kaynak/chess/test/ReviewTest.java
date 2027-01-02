package com.renstek.chess;

import java.nio.file.*;
import java.util.*;

/** Değerlendirmeyi bilinen maçlarda ve bilgisayarın kendi maçlarında dener: ReviewTest <acilis.bin> [yaz] */
public class ReviewTest {
    static HashSet book;

    static Game game(String line) {
        Game g = new Game(Game.FRIEND, 0, 0, 0, Board.START);
        for (String s : line.split(" ")) {
            int f = 0;
            for (int m : g.b.legal()) if (g.b.san(m).equals(s)) f = m;
            if (f == 0) throw new AssertionError(s);
            g.play(f);
        }
        return g;
    }

    static Review judge(Game g, int ms) {
        Review r = new Review(g);
        Brain e = new Brain();
        while (!r.done()) if (!r.step(e, book, ms)) throw new AssertionError();
        Review s = Review.load(g, r.save());
        if (s == null || !s.save().equals(r.save())) throw new AssertionError("kayıt");
        return r;
    }

    static void print(String name, Game g, Review r) {
        StringBuilder o = new StringBuilder(name + " " + r.accuracy(0) + "% " + r.accuracy(1) + "%\n");
        for (int i = 0; i < r.n; i++) o.append(g.san[i]).append(new String[] {"!!", "!", "*", "+", ".", "k", "z", "?!", "?", "(kaçan galibiyet)", "(fırsat)", "??"}[r.kind[i]]).append(' ');
        System.out.println(o);
    }

    public static void main(String[] x) throws Exception {
        book = Review.book(new String(Files.readAllBytes(Paths.get(x[0])), "UTF-8"));
        final boolean show = x.length > 1;
        Game o = game("e4 e5 Nf3 d6 d4 Bg4 dxe5 Bxf3 Qxf3 dxe5 Bc4 Nf6 Qb3 Qe7 Nc3 c6 Bg5 b5 Nxb5 cxb5 Bxb5+ Nbd7 O-O-O Rd8 Rxd7 Rxd7 Rd1 Qe6 Bxd7+ Nxd7 Qb8+ Nxb8 Rd8#");
        Review r = judge(o, 250);
        if (show) print("Opera", o, r);
        if (r.kind[0] != Review.BOOK || r.kind[30] != Review.BRILLIANT || r.accuracy(0) <= r.accuracy(1)) throw new AssertionError("opera");
        Game s = game("e4 e5 Bc4 Nc6 Qh5 Nf6 Qxf7#");
        r = judge(s, 250);
        if (show) print("Çoban", s, r);
        if (r.kind[5] != Review.BLUNDER || r.kind[6] != Review.BEST) throw new AssertionError("çoban matı");
        // Kazanılmış konumda atı boşa vermek muhteşem değildir
        Game w = new Game(Game.FRIEND, 0, 0, 0, "3rk3/8/8/3N4/8/8/8/QQ2K3 w - - 0 1");
        w.play(w.b.parse("d5e7"));
        r = judge(w, 250);
        if (r.kind[0] == Review.BRILLIANT) throw new AssertionError("gereksiz feda " + r.save());
        // Kaçan mat: beyaz bir hamlede mat edebilirken başka oynar
        Game m = new Game(Game.FRIEND, 0, 0, 0, "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1");
        m.play(m.b.parse("d1d2"));
        r = judge(m, 250);
        if (r.cp[0] < Brain.WON || r.kind[0] == Review.BEST || Board.to(r.best[0]) != 0x73) throw new AssertionError("kaçan mat " + r.save());
        // Elo: kazanan çıkar, kaybeden iner, sıfırın altına inmez
        if (Past.elo(0, 500, 0, 0) != 0 || Past.elo(0, 500, 1, 0) < 150 || Past.elo(1400, 1400, 1, 40) != 1416 || Past.elo(1400, 1400, .5, 40) != 1400) throw new AssertionError("elo");
        if (show) {
            final int[][] acc = new int[9][2];
            Thread[] t = new Thread[8];
            for (int k = 0; k < 8; k++) {
                final int l = k + 1;
                (t[k] = new Thread() {
                    public void run() {
                        Brain e = new Brain();
                        Random q = new Random(l);
                        int[] total = new int[12];
                        long end = System.currentTimeMillis() + 50000;
                        while (System.currentTimeMillis() < end) {
                            Game g = new Game(Game.FRIEND, 0, 0, 0, Board.START);
                            while (!g.over() && g.b.n < 80) g.play(e.choose(g.b, l, q, 9000));
                            Review r = judge(g, 120);
                            acc[l][0] += r.accuracy(0) + r.accuracy(1);
                            acc[l][1] += 2;
                            for (int i = 0; i < r.n; i++) total[r.kind[i]]++;
                        }
                        System.out.println("seviye " + l + ": isabet " + acc[l][0] / acc[l][1] + " " + Arrays.toString(total));
                    }
                }).start();
            }
            for (Thread a : t) a.join();
        }
        System.out.println("değerlendirme tamam");
    }
}
