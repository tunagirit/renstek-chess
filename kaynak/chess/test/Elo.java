package com.renstek.chess;

import java.nio.file.*;
import java.util.Random;

/** Seviyelerin gücünü tahmin eder: Elo bulmaca.bin [saniye]. Bulmaca puanı ile komşu seviyelerin maç farkını yazar. */
public class Elo {
    public static void main(String[] x) throws Exception {
        final Puzzles p = new Puzzles(Files.readAllBytes(Paths.get(x[0])));
        final long end = System.currentTimeMillis() + Long.parseLong(x[1]) * 1000;
        final boolean match = x.length > 2;
        Thread[] t = new Thread[match ? 7 : 8];
        for (int k = 0; k < t.length; k++) {
            final int level = k + 1;
            (t[k] = new Thread() {
                public void run() {
                    if (match) match(level, end);
                    else solve(p, level, end);
                }
            }).start();
        }
        for (Thread a : t) a.join();
    }

    private static void solve(Puzzles p, int level, long end) {
        Brain a = new Brain();
        Random r = new Random(level);
        int n = 0, won = 0;
        int[] rate = new int[100000];
        boolean[] ok = new boolean[rate.length];
        while (n < 3000 && System.currentTimeMillis() < end) {
            int i = r.nextInt(p.count);
            Board b = p.board(i);
            int[] m = p.moves(i);
            b.make(m[0]);
            boolean good = true;
            for (int j = 1; j < m.length && good; j += 2) {
                int c = a.choose(b, level, r, 0);
                b.make(c);
                // Başka bir mat da doğru sayılır
                if (b.legal().length == 0 && b.check()) break;
                if (!Board.code(c).equals(Board.code(m[j]))) good = false;
                else if (j + 1 < m.length) b.make(m[j + 1]);
            }
            rate[n] = p.rating(i);
            ok[n++] = good;
            if (good) won++;
        }
        double lo = 0, hi = 4000;
        while (hi - lo > 1) {
            double e = (lo + hi) / 2, s = 0;
            for (int i = 0; i < n; i++) s += 1 / (1 + Math.pow(10, (rate[i] - e) / 400));
            if (s < won) lo = e;
            else hi = e;
        }
        System.out.println("seviye " + level + ": bulmaca puanı " + (int) lo + " (" + won + "/" + n + ")");
    }

    private static void match(int low, long end) {
        Brain a = new Brain(), c = new Brain();
        Random r = new Random(low);
        int w = 0, d = 0, g = 0;
        for (; g < 200; g++) {
            Board b = new Board();
            int side = g & 1;
            double got = 0;
            while (true) {
                if (System.currentTimeMillis() > end) break;
                if (b.legal().length == 0) {
                    got = !b.check() ? .5 : b.turn != side ? 1 : 0;
                    break;
                }
                if (b.half >= 100 || b.repeats() > 1 || b.bare() || b.full > 150) {
                    got = .5;
                    break;
                }
                b.make(b.turn == side ? a.choose(b, low + 1, r, 0) : c.choose(b, low, r, 0));
            }
            if (System.currentTimeMillis() > end) break;
            if (got == 1) w++;
            else if (got > 0) d++;
        }
        double s = (w + d * .5 + .5) / (g + 1);
        System.out.println((low + 1) + " > " + low + ": " + w + " galibiyet, " + d + " berabere / " + g + ", fark " + Math.round(400 * Math.log10(s / (1 - s))));
    }
}
