package com.renstek.chess;

import java.util.Random;

/** Seviyeleri birbirine karşı oynatır: Mac [oyun] [tek seviye: yedi iş parçacığı da onu bir altıyla oynatır] */
public class Mac {
    public static void main(String[] x) throws Exception {
        final int games = Integer.parseInt(x[0]);
        Thread[] t = new Thread[7];
        for (int l = 1; l < 8; l++) {
            final int low = x.length > 1 ? Integer.parseInt(x[1]) - 1 : l, seed = l;
            (t[l - 1] = new Thread() {
                public void run() {
                    Brain a = new Brain(), c = new Brain();
                    Random r = new Random(seed * 31 + low);
                    int w = 0, d = 0, ply = 0;
                    for (int g = 0; g < games; g++) {
                        Board b = new Board();
                        int side = g + (x.length > 1 ? seed : 0) & 1;
                        while (true) {
                            if (b.legal().length == 0) {
                                if (!b.check()) d++;
                                else if (b.turn != side) w++;
                                break;
                            }
                            if (b.half >= 100 || b.repeats() > 1 || b.bare() || b.full > 150) {
                                d++;
                                break;
                            }
                            boolean high = b.turn == side;
                            b.make(high ? a.choose(b, low + 1, r, 6000) : c.choose(b, low, r, 6000));
                            ply++;
                        }
                    }
                    System.out.println((low + 1) + " > " + low + ": " + w + " galibiyet, " + d + " berabere / " + games + " (oyun başına " + ply / games + " yarım hamle)");
                }
            }).start();
        }
        for (int i = 0; i < 7; i++) t[i].join();
    }
}
