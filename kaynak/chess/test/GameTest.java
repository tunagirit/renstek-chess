package com.renstek.chess;

public class GameTest {
    static long perft(Board b, int d) {
        int[] a = new int[256];
        int n = b.gen(a, 0, false);
        long t = 0;
        for (int i = 0; i < n; i++) {
            long k = b.key;
            b.make(a[i]);
            if (!b.exposed()) {
                if (d == 1) t++;
                else t += perft(b, d - 1);
                if (d == 1 && b.key != new Board(b.fen()).key) throw new AssertionError("anahtar " + b.fen());
            }
            b.undo();
            if (b.key != k) throw new AssertionError("geri alma");
        }
        return t;
    }

    public static void main(String[] x) throws Exception {
        // Bilinen hamle sayıları (chessprogramming.org perft sonuçları)
        Object[][] p = {{Board.START, 4, 197281L}, {"r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", 3, 97862L}, {"8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 5, 674624L},
                {"r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 4, 422333L}, {"rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 3, 62379L}, {"r4rk1/1pp1qppp/p1np1n2/2b1p1B1/2B1P1b1/P1NP1N2/1PP1QPPP/R4RK1 w - - 0 10", 3, 89890L}};
        for (int i = 0; i < p.length; i++) {
            Board b = new Board((String) p[i][0]);
            long n = perft(b, ((Integer) p[i][1]).intValue());
            if (n != ((Long) p[i][2]).longValue()) throw new AssertionError(i + ": " + n);
            if (!b.fen().equals(new Board(b.fen()).fen())) throw new AssertionError("fen");
        }
        // Yazım, berabere kuralları, kayıt ve geri alma
        Game g = new Game(Game.FRIEND, 0, 180, 2, Board.START);
        String[] line = "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5c6 d7c6 e1g1 f7f6".split(" ");
        for (int i = 0; i < line.length; i++) g.play(g.b.parse(line[i]));
        StringBuilder w = new StringBuilder();
        for (int i = 0; i < g.b.n; i++) w.append(g.san[i]).append(' ');
        if (!w.toString().equals("e4 e5 Nf3 Nc6 Bb5 a6 Bxc6 dxc6 O-O f6 ")) throw new AssertionError(w);
        g.tick(5000);
        Game h = Game.load(g.save());
        if (!h.save().equals(g.save()) || !h.b.fen().equals(g.b.fen()) || h.b.key != g.b.key) throw new AssertionError(g.save());
        g.undo();
        if (g.b.n != 9 || !g.at(3).fen().startsWith("rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/")) throw new AssertionError();
        g.tick(1000000);
        if (g.winner != 0 || g.why != Game.TIME) throw new AssertionError("süre");
        g = new Game(Game.FRIEND, 0, 0, 0, Board.START);
        for (int i = 0; i < 2; i++) for (int j = 0; j < 4; j++) g.play(g.b.parse(new String[] {"g1f3", "g8f6", "f3g1", "f6g8"}[j]));
        if (g.winner != 2 || g.why != Game.REPEAT) throw new AssertionError("tekrar");
        Object[][] end = {{"7k/5Q2/8/8/8/8/8/K7 w - - 0 1", "f7f6", 0, -1}, {"7k/8/5QK1/8/8/8/8/8 w - - 0 1", "f6f7", Game.STALE, 2}, {"7k/8/8/8/8/8/1p6/K7 w - - 0 1", "a1b2", Game.MATERIAL, 2}, {"7k/8/8/8/8/8/R7/K7 w - - 99 80", "a2a3", Game.FIFTY, 2}, {"6k1/5ppp/8/8/8/8/8/K2R4 w - - 0 1", "d1d8", Game.MATE, 0}};
        for (int i = 0; i < end.length; i++) {
            g = new Game(Game.FRIEND, 0, 0, 0, (String) end[i][0]);
            g.play(g.b.parse((String) end[i][1]));
            if (g.winner != ((Integer) end[i][3]).intValue() || g.over() && g.why != ((Integer) end[i][2]).intValue()) throw new AssertionError("son " + i + " " + g.winner + " " + g.why);
        }
        g = new Game(3, 1, 0, 0, Board.START);
        g.play(g.b.parse("e2e4"));
        if (g.canUndo() != false && g.b.n == 1 && g.b.turn == 1) throw new AssertionError("ilk hamle geri alınmaz");
        // Bulmacalar: seçim istenen türden ve yakın puandan gelir
        if (x.length > 0) {
            java.io.File f = new java.io.File(x[0]);
            byte[] d = new byte[(int) f.length()];
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.FileInputStream(f));
            in.readFully(d);
            in.close();
            Puzzles z = new Puzzles(d);
            byte[] done = new byte[z.count / 8 + 1];
            java.util.Random r = new java.util.Random(3);
            for (int k = 0; k < 8; k++) for (int i = 0; i < 300; i++) {
                int a = z.near(600 + i * 5, k, done, r);
                if (!z.fits(a, k) || (done[a >> 3] >> (a & 7) & 1) != 0) throw new AssertionError("bulmaca");
                if (k != Puzzles.LONG && Math.abs(z.rating(a) - 600 - i * 5) > 400) throw new AssertionError("puan " + k + " " + i + " " + z.rating(a));
                done[a >> 3] |= 1 << (a & 7);
            }
            for (int i = 0; i < 800; i++) if (z.rating(z.daily(i)) < 1240 || z.rating(z.daily(i)) > 1760) throw new AssertionError("günlük");
            System.out.println(z.count + " bulmaca okundu");
        }
        Brain e = new Brain();
        String[][] mate = {{"6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", "Rd8#"}, {"r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4", "Qxf7#"}};
        for (int i = 0; i < mate.length; i++) {
            Board b = new Board(mate[i][0]);
            String s = b.san(e.best(b, 4, 2000));
            if (!s.equals(mate[i][1])) throw new AssertionError(s);
        }
        Board b = new Board();
        long t = System.currentTimeMillis();
        e.best(b, 40, 2000);
        System.out.println("Satranç: kurallar tamam; 2 sn'de derinlik " + e.reached + ", " + e.nodes / 2000 + " bin konum/sn");
    }
}
