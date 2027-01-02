package com.renstek.chess;

import java.util.Vector;

/** Oynanmış bir maçın geçmişteki satırı: bitiş zamanı, kaydı, değerlendirmesi. */
final class Past {
    static final int MOST = 200;
    /** Dakika olarak bitiş zamanı. */
    final long when;
    final String game;
    String review;
    final int level, me, winner, why, moves;

    Past(long when, String game, String review) {
        this.when = when;
        this.game = game;
        this.review = review;
        String[] f = game.split("\\|");
        level = Integer.parseInt(f[1]);
        me = Integer.parseInt(f[2]);
        winner = Integer.parseInt(f[7]);
        why = Integer.parseInt(f[8]);
        moves = (f[11].length() + 1) / 5;
    }

    /** Değerlendirildiyse tarafın isabet yüzdesi, yoksa -1. */
    int accuracy(int side) {
        if (review.length() == 0) return -1;
        try {
            return Integer.parseInt(review.split(";", 3)[side]);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** En yenisi başta. */
    static Vector load(String s) {
        Vector v = new Vector();
        String[] l = s.split("\n");
        for (int i = 0; i < l.length; i++) try {
            String[] f = l[i].split("\t", -1);
            if (f.length == 3) v.add(new Past(Long.parseLong(f[0]), f[1], f[2]));
        } catch (RuntimeException e) {
            // Bozuk satır atlanır
        }
        return v;
    }

    static String save(Vector v) {
        StringBuffer s = new StringBuffer();
        for (int i = 0; i < v.size() && i < MOST; i++) {
            Past p = (Past) v.get(i);
            s.append(p.when).append('\t').append(p.game).append('\t').append(p.review).append('\n');
        }
        return s.toString();
    }

    /** Oyuncunun yeni Elo'su: baştan hızlı, sonra yavaş değişir. got: 1 kazandı, .5 berabere, 0 kaybetti; n önceki maç sayısı. */
    static int elo(int mine, int other, double got, int n) {
        int k = n < 10 ? 200 : n < 30 ? 60 : 32;
        return Math.max(0, (int) Math.round(mine + k * (got - 1 / (1 + Math.pow(10, (other - mine) / 400.0)))));
    }
}
