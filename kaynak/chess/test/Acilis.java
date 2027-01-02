package com.renstek.chess;

import java.nio.file.*;

/** Bilinen açılış dizilerini değerlendirmenin okuduğu dosyaya çevirir: Acilis <acilis.bin> */
public class Acilis {
    static final String[] LINES = {
        // Açık oyunlar
        "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 d6 c3 O-O h3 Na5 Bc2 c5 d4 Qc7", "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 O-O c3 d5 exd5 Nxd5 Nxe5 Nxe5 Rxe5 c6", "e4 e5 Nf3 Nc6 Bb5 a6 Bxc6 dxc6 O-O f6 d4 exd4 Nxd4 c5",
        "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Nxe4 d4 b5 Bb3 d5 dxe5 Be6", "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Nxe4 d4 Nd6 Bxc6 dxc6 dxe5 Nf5 Qxd8 Kxd8", "e4 e5 Nf3 Nc6 Bb5 Nf6 d3 Bc5 c3 O-O O-O d6", "e4 e5 Nf3 Nc6 Bb5 d6 d4 Bd7 Nc3 Nf6", "e4 e5 Nf3 Nc6 Bb5 f5 Nc3 fxe4 Nxe4 d5", "e4 e5 Nf3 Nc6 Bb5 Nd4 Nxd4 exd4 O-O", "e4 e5 Nf3 Nc6 Bb5 Bc5 c3 Nf6 d4",
        "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d3 d6 O-O O-O Re1 a6", "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d4 exd4 cxd4 Bb4+ Bd2 Bxd2+ Nbxd2 d5 exd5 Nxd5", "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d4 exd4 cxd4 Bb4+ Nc3 Nxe4", "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Ba5 d4 exd4 O-O", "e4 e5 Nf3 Nc6 Bc4 Bc5 d3 Nf6 Nc3 d6", "e4 e5 Nf3 Nc6 Bc4 Bc5 O-O Nf6 d3 d6",
        "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4", "e4 e5 Nf3 Nc6 Bc4 Nf6 d3 Be7 O-O O-O Re1 d6", "e4 e5 Nf3 Nc6 Bc4 Nf6 d4 exd4 O-O Nxe4 Re1 d5 Bxd5 Qxd5 Nc3", "e4 e5 Nf3 Nc6 Bc4 Nf6 d4 exd4 e5 d5 Bb5 Ne4", "e4 e5 Nf3 Nc6 Bc4 Be7 d4 d6",
        "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Nf6 Nxc6 bxc6 e5 Qe7 Qe2 Nd5 c4", "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Nf6 Nc3 Bb4 Nxc6 bxc6 Bd3 d5 exd5 cxd5", "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Bc5 Be3 Qf6 c3 Nge7 Bc4", "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Bc5 Nb3 Bb6", "e4 e5 Nf3 Nc6 d4 exd4 Bc4 Nf6", "e4 e5 Nf3 Nc6 d4 exd4 c3 dxc3 Nxc3 Bb4",
        "e4 e5 Nf3 Nc6 Nc3 Nf6 Bb5 Bb4 O-O O-O d3 d6", "e4 e5 Nf3 Nc6 Nc3 Nf6 d4 exd4 Nxd4 Bb4", "e4 e5 Nf3 Nc6 Nc3 Nf6 Bb5 Nd4", "e4 e5 Nf3 Nc6 c3 Nf6 d4 Nxe4 d5 Ne7", "e4 e5 Nf3 Nf6 Nxe5 d6 Nf3 Nxe4 d4 d5 Bd3 Nc6 O-O Be7", "e4 e5 Nf3 Nf6 Nxe5 d6 Nf3 Nxe4 Nc3 Nxc3 dxc3 Be7", "e4 e5 Nf3 Nf6 d4 Nxe4 Bd3 d5 Nxe5 Nd7", "e4 e5 Nf3 d6 d4 exd4 Nxd4 Nf6 Nc3 Be7", "e4 e5 Nf3 d6 d4 Nf6 Nc3 Nbd7 Bc4 Be7", "e4 e5 Nf3 d6 Bc4 Be7", "e4 e5 Nf3 f5 Nxe5 Qf6",
        "e4 e5 Bc4 Nf6 d3 c6 Nf3 d5 Bb3 Bd6", "e4 e5 Bc4 Nc6 Nc3 Nf6", "e4 e5 Bc4 Bc5 Nf3", "e4 e5 Nc3 Nf6 f4 d5 fxe5 Nxe4 Nf3 Be7", "e4 e5 Nc3 Nf6 Bc4 Nxe4 Qh5 Nd6", "e4 e5 Nc3 Nc6 Bc4 Nf6 d3", "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6", "e4 e5 f4 exf4 Nf3 d5 exd5 Nf6", "e4 e5 f4 exf4 Bc4 Nf6", "e4 e5 f4 Bc5 Nf3 d6", "e4 e5 f4 d5 exd5 e4", "e4 e5 d4 exd4 Qxd4 Nc6 Qe3 Nf6", "e4 e5 d4 exd4 c3 dxc3 Bc4",
        // Sicilya
        "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Be3 e5 Nb3 Be6 f3 Be7 Qd2 O-O O-O-O Nbd7", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Bg5 e6 f4 Be7 Qf3 Qc7 O-O-O Nbd7", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Bg5 e6 f4 Qb6 Qd2 Qxb2", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Be2 e5 Nb3 Be7 O-O O-O", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Bc4 e6 Bb3 b5", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 g6 Be3 Bg7 f3 O-O Qd2 Nc6 Bc4 Bd7 O-O-O Rc8", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 Nc6 Bg5 e6 Qd2 a6 O-O-O Bd7", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 e6 Be2 Be7 O-O O-O",
        "e4 c5 Nf3 d6 Bb5+ Bd7 Bxd7+ Qxd7 c4 Nc6", "e4 c5 Nf3 d6 Bb5+ Nd7 d4", "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 Nf6 Nc3 e5 Ndb5 d6 Bg5 a6 Na3 b5 Nd5 Be7", "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 g6 c4 Bg7 Be3 Nf6 Nc3 O-O", "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 g6 Nc3 Bg7 Be3 Nf6 Bc4", "e4 c5 Nf3 Nc6 Bb5 g6 O-O Bg7 Re1 e5", "e4 c5 Nf3 Nc6 Bb5 e6 O-O Nge7", "e4 c5 Nf3 e6 d4 cxd4 Nxd4 a6 Bd3 Nf6 O-O Qc7", "e4 c5 Nf3 e6 d4 cxd4 Nxd4 Nc6 Nc3 Qc7 Be3 a6", "e4 c5 Nf3 e6 d4 cxd4 Nxd4 Nf6 Nc3 d6", "e4 c5 c3 Nf6 e5 Nd5 d4 cxd4 Nf3 Nc6", "e4 c5 c3 d5 exd5 Qxd5 d4 Nf6", "e4 c5 Nc3 Nc6 g3 g6 Bg2 Bg7 d3 d6", "e4 c5 Nc3 Nc6 f4 g6 Nf3 Bg7", "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6", "e4 c5 Bc4 e6", "e4 c5 f4 d5",
        // Fransız, Caro-Kann, öteki yarı açıklar
        "e4 e6 d4 d5 Nc3 Bb4 e5 c5 a3 Bxc3+ bxc3 Ne7 Qg4", "e4 e6 d4 d5 Nc3 Nf6 Bg5 Be7 e5 Nfd7 Bxe7 Qxe7 f4", "e4 e6 d4 d5 Nc3 Nf6 e5 Nfd7 f4 c5 Nf3 Nc6 Be3", "e4 e6 d4 d5 Nc3 dxe4 Nxe4 Nd7 Nf3 Ngf6", "e4 e6 d4 d5 Nd2 Nf6 e5 Nfd7 Bd3 c5 c3 Nc6 Ne2 cxd4 cxd4 f6", "e4 e6 d4 d5 Nd2 c5 exd5 exd5 Ngf3 Nc6", "e4 e6 d4 d5 e5 c5 c3 Nc6 Nf3 Qb6 a3", "e4 e6 d4 d5 exd5 exd5 Nf3 Nf6 Bd3 Bd6 O-O O-O",
        "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Bf5 Ng3 Bg6 h4 h6 Nf3 Nd7 h5 Bh7 Bd3 Bxd3 Qxd3", "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nd7 Nf3 Ngf6", "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Nxf6+ exf6", "e4 c6 d4 d5 e5 Bf5 Nf3 e6 Be2 c5 Be3", "e4 c6 d4 d5 exd5 cxd5 c4 Nf6 Nc3 e6 Nf3 Be7", "e4 c6 d4 d5 exd5 cxd5 Bd3 Nc6 c3 Nf6", "e4 c6 Nc3 d5 Nf3 Bg4 h3 Bxf3 Qxf3",
        "e4 d5 exd5 Qxd5 Nc3 Qa5 d4 Nf6 Nf3 Bf5 Bc4 e6", "e4 d5 exd5 Qxd5 Nc3 Qd6 d4 Nf6", "e4 d5 exd5 Nf6 d4 Nxd5 Nf3 g6", "e4 d6 d4 Nf6 Nc3 g6 f4 Bg7 Nf3 O-O", "e4 d6 d4 Nf6 Nc3 g6 Nf3 Bg7 Be2 O-O O-O", "e4 g6 d4 Bg7 Nc3 d6 Be3 a6", "e4 Nf6 e5 Nd5 d4 d6 Nf3 Bg4 Be2 e6", "e4 Nf6 e5 Nd5 d4 d6 c4 Nb6 exd6 cxd6", "e4 Nc6 d4 d5 e5 Bf5", "e4 b6 d4 Bb7",
        // Kapalı oyunlar
        "d4 d5 c4 e6 Nc3 Nf6 Bg5 Be7 e3 O-O Nf3 h6 Bh4 b6", "d4 d5 c4 e6 Nc3 Nf6 cxd5 exd5 Bg5 Be7 e3 c6 Bd3 Nbd7 Qc2 O-O", "d4 d5 c4 e6 Nc3 Nf6 Nf3 Be7 Bf4 O-O e3 c5 dxc5 Bxc5", "d4 d5 c4 e6 Nc3 c5 cxd5 exd5 Nf3 Nc6 g3 Nf6 Bg2 Be7 O-O O-O", "d4 d5 c4 e6 Nf3 Nf6 g3 Be7 Bg2 O-O O-O dxc4 Qc2 a6", "d4 d5 c4 e6 Nc3 c6 Nf3 Nf6 e3 Nbd7 Bd3 dxc4 Bxc4 b5 Bd3", "d4 d5 c4 e6 Nc3 c6 e4 dxe4 Nxe4 Bb4+",
        "d4 d5 c4 c6 Nf3 Nf6 Nc3 dxc4 a4 Bf5 e3 e6 Bxc4 Bb4 O-O O-O", "d4 d5 c4 c6 Nf3 Nf6 Nc3 e6 Bg5 h6 Bxf6 Qxf6", "d4 d5 c4 c6 Nf3 Nf6 e3 Bf5 Nc3 e6 Nh4", "d4 d5 c4 c6 cxd5 cxd5 Nc3 Nf6 Bf4 Nc6", "d4 d5 c4 dxc4 Nf3 Nf6 e3 e6 Bxc4 c5 O-O a6", "d4 d5 c4 dxc4 e4 e5 Nf3 exd4", "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6", "d4 d5 Nf3 Nf6 Bf4 c5 e3 Nc6 c3 Qb6", "d4 d5 Bf4 Nf6 e3 c5 c3 Nc6 Nd2 e6 Ngf3 Bd6 Bg3", "d4 d5 Nf3 Nf6 e3 e6 Bd3 c5 c3 Nc6 Nbd2", "d4 d5 Nc3 Nf6 Bf4 a6", "d4 d5 Bg5 h6 Bh4", "d4 d5 e4 dxe4 Nc3 Nf6 f3",
        "d4 Nf6 c4 e6 Nc3 Bb4 e3 O-O Bd3 d5 Nf3 c5 O-O Nc6 a3 Bxc3 bxc3 dxc4 Bxc4", "d4 Nf6 c4 e6 Nc3 Bb4 Qc2 O-O a3 Bxc3+ Qxc3 b6 Bg5 Bb7", "d4 Nf6 c4 e6 Nf3 b6 g3 Ba6 b3 Bb4+ Bd2 Be7", "d4 Nf6 c4 e6 Nf3 b6 g3 Bb7 Bg2 Be7 O-O O-O", "d4 Nf6 c4 e6 Nf3 Bb4+ Bd2 Qe7 g3 Nc6", "d4 Nf6 c4 e6 g3 d5 Bg2 Be7 Nf3 O-O O-O dxc4", "d4 Nf6 c4 e6 Nf3 d5 Nc3 Be7 Bg5",
        "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6 Nf3 O-O Be2 e5 O-O Nc6 d5 Ne7 Ne1 Nd7", "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6 f3 O-O Be3 e5 d5 Nh5", "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6 f4 O-O Nf3 c5", "d4 Nf6 c4 g6 Nc3 d5 cxd5 Nxd5 e4 Nxc3 bxc3 Bg7 Nf3 c5 Rb1 O-O Be2", "d4 Nf6 c4 g6 Nc3 d5 cxd5 Nxd5 e4 Nxc3 bxc3 Bg7 Bc4 c5 Ne2 Nc6 Be3 O-O", "d4 Nf6 c4 g6 Nc3 d5 Nf3 Bg7 Qb3 dxc4 Qxc4 O-O e4", "d4 Nf6 c4 g6 g3 Bg7 Bg2 O-O Nf3 d6 O-O",
        "d4 Nf6 c4 c5 d5 e6 Nc3 exd5 cxd5 d6 e4 g6 Nf3 Bg7 Be2 O-O O-O", "d4 Nf6 c4 c5 d5 b5 cxb5 a6 bxa6 Bxa6 Nc3 d6", "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6", "d4 Nf6 c4 d6 Nc3 e5", "d4 Nf6 Nf3 g6 Bf4 Bg7 e3 d6 h3 O-O", "d4 Nf6 Nf3 e6 Bg5 c5 e3", "d4 Nf6 Bg5 Ne4 Bf4 c5", "d4 Nf6 Bg5 e6 e4 h6 Bxf6 Qxf6", "d4 Nf6 Bf4 e6 e3 c5 c3", "d4 Nf6 Bf4 g6 Nc3 d5 e3 Bg7", "d4 f5 g3 Nf6 Bg2 g6 Nf3 Bg7 O-O O-O c4 d6", "d4 f5 g3 Nf6 Bg2 e6 Nf3 Be7 O-O O-O c4 d6", "d4 f5 c4 Nf6 Nc3 e6", "d4 e6 c4 f5", "d4 d6 e4 Nf6", "d4 c5 d5 e5", "d4 g6 c4 Bg7",
        "c4 e5 Nc3 Nf6 Nf3 Nc6 g3 d5 cxd5 Nxd5 Bg2 Nb6", "c4 e5 Nc3 Nc6 g3 g6 Bg2 Bg7 d3 d6", "c4 e5 g3 Nf6 Bg2 d5 cxd5 Nxd5", "c4 c5 Nf3 Nf6 Nc3 Nc6 g3 g6 Bg2 Bg7 O-O O-O", "c4 c5 Nc3 Nc6 g3 g6 Bg2 Bg7", "c4 Nf6 Nc3 e6 e4 d5 e5", "c4 Nf6 Nc3 e5 Nf3 Nc6", "c4 e6 Nf3 d5 g3 Nf6 Bg2 Be7 O-O O-O", "c4 c6 e4 d5", "c4 g6 Nc3 Bg7",
        "Nf3 d5 g3 Nf6 Bg2 c6 O-O Bg4 d3", "Nf3 d5 c4 d4 e3 Nc6", "Nf3 d5 c4 e6 g3 Nf6", "Nf3 Nf6 g3 g6 Bg2 Bg7 O-O O-O", "Nf3 Nf6 c4 g6 Nc3 Bg7", "Nf3 c5 c4 Nc6", "b3 e5 Bb2 Nc6 e3 Nf6 Bb5 Bd6", "b3 d5 Bb2 Nf6", "f4 d5 Nf3 Nf6 e3 g6", "f4 e5 fxe5 d6 exd6 Bxd6", "b4 e5 Bb2 Bxb4 Bxe5 Nf6", "g3 d5 Bg2 Nf6", "Nc3 d5 e4 d4"
    };

    public static void main(String[] x) throws Exception {
        StringBuilder o = new StringBuilder();
        for (String l : LINES) {
            Board b = new Board(Board.START);
            for (String s : l.split(" ")) {
                int found = 0;
                for (int m : b.legal()) if (b.san(m).replaceAll("[+#]", "").equals(s.replace("+", ""))) found = m;
                if (found == 0) throw new AssertionError(s + " yok: " + l);
                o.append(Board.code(found));
                b.make(found);
            }
            o.append('\n');
        }
        Files.write(Paths.get(x[0]), o.toString().getBytes("UTF-8"));
        System.out.println(LINES.length + " açılış, " + Review.book(o.toString()).size() + " konum");
    }
}
