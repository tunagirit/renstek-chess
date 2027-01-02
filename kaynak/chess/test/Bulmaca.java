package com.renstek.chess;

import java.io.*;
import java.util.*;

/** Paketi üretir: Bulmaca <seçilen.csv> <bulmaca.bin> <gunluk.bin>; kaynak Lichess bulmaca arşivi (CC0). */
public class Bulmaca {
    static int sq(int s) {
        return (s >> 4) * 8 + (s & 7);
    }

    public static void main(String[] x) throws Exception {
        BufferedReader in = new BufferedReader(new FileReader(x[0]));
        // Tür başına sayı; her tür zorluk dilimlerine eşit yayılır
        int[] want = {0, 2200, 3000, 2000, 700, 4600, 2500};
        List<List<String[]>> all = new ArrayList<List<String[]>>();
        for (int i = 0; i < 7; i++) all.add(new ArrayList<String[]>());
        Set<String> seen = new HashSet<String>();
        for (String l; (l = in.readLine()) != null; ) {
            String[] f = l.split(",");
            if (seen.add(f[0].split(" ")[0])) all.get(Integer.parseInt(f[3])).add(f);
        }
        List<String[]> pick = new ArrayList<String[]>();
        Random r = new Random(1);
        for (int k = 1; k < 7; k++) {
            List<String[]> a = all.get(k);
            Collections.shuffle(a, r);
            Map<Integer, List<String[]>> bands = new TreeMap<Integer, List<String[]>>();
            for (String[] f : a) {
                int b = Math.max(4, Math.min(27, Integer.parseInt(f[2]) / 100));
                if (!bands.containsKey(b)) bands.put(b, new ArrayList<String[]>());
                bands.get(b).add(f);
            }
            int n = 0;
            for (int round = 0; n < want[k]; round++) {
                boolean any = false;
                for (List<String[]> b : bands.values()) if (round < b.size() && n < want[k]) {
                    pick.add(b.get(round));
                    any = true;
                    n++;
                }
                if (!any) break;
            }
            System.out.println("tür " + k + ": " + a.size() + " aday, " + n + " seçildi");
        }
        Collections.sort(pick, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                return Integer.parseInt(a[2]) - Integer.parseInt(b[2]);
            }
        });
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        final List<String> ends = Collections.synchronizedList(new ArrayList<String>());
        int count = 0;
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        final List<String> late = new ArrayList<String>();
        for (String[] f : pick) {
            Board b = new Board(f[0]);
            if (b.ep >= 0) continue;
            String[] m = f[1].split(" ");
            int[] bits = new int[8];
            List<Integer> men = new ArrayList<Integer>();
            for (int rr = 7; rr >= 0; rr--) for (int c = 0; c < 8; c++) if (b.sq[rr * 16 + c] != 0) {
                bits[rr] |= 1 << c;
                men.add(b.sq[rr * 16 + c]);
            }
            int flags = b.turn | b.castle << 1;
            int[] mv = new int[m.length];
            boolean ok = true;
            for (int i = 0; i < m.length && ok; i++) {
                int v = b.parse(m[i]);
                ok = v != 0;
                mv[i] = v;
                if (ok) b.make(v);
            }
            boolean mate = b.legal().length == 0 && b.check();
            int kind = Integer.parseInt(f[3]);
            if (!ok || kind < 5 && !mate) throw new AssertionError(Arrays.toString(f));
            int rating = Integer.parseInt(f[2]);
            body.write(rating >> 8);
            body.write(rating);
            body.write(m.length << 4 | kind);
            body.write(flags);
            for (int i = 0; i < 8; i++) body.write(bits[i]);
            for (int i = 0; i < men.size(); i += 2) body.write(men.get(i) << 4 | (i + 1 < men.size() ? men.get(i + 1) : 0));
            for (int i = 0; i < mv.length; i++) {
                int w = sq(Board.from(mv[i])) | sq(Board.to(mv[i])) << 6 | Board.promo(mv[i]) << 12;
                body.write(w >> 8);
                body.write(w);
            }
            count++;
            if (!mate && men.size() >= 10 && rating > 1200 && late.size() < 2600) late.add(b.fen());
        }
        o.write(count >> 8);
        o.write(count);
        body.writeTo(o);
        byte[] d = o.toByteArray();
        // Okuyucu aynı konumları ve çözümleri geri veriyor mu?
        Puzzles p = new Puzzles(d);
        if (p.count != count) throw new AssertionError();
        for (int i = 0; i < count; i++) {
            Board b = p.board(i);
            int[] m = p.moves(i);
            for (int j = 0; j < m.length; j++) {
                int v = 0;
                for (int q : b.legal()) if ((q & 0x1FFFF) == m[j]) v = q;
                if (v == 0) throw new AssertionError(i + " " + b.fen());
                b.make(v);
            }
            if (p.kind(i) <= 4 && !(b.legal().length == 0 && b.check())) throw new AssertionError("mat " + i);
            if (i > 0 && p.rating(i) < p.rating(i - 1)) throw new AssertionError("sıra");
        }
        FileOutputStream w = new FileOutputStream(x[1]);
        w.write(d);
        w.close();
        System.out.println(count + " bulmaca, " + d.length / 1024 + " KB, puan " + p.rating(0) + "-" + p.rating(count - 1));
        // Günün oyunu: çözümden sonra kalan, kazanılan ama hemen bitmeyen konumlar
        Collections.shuffle(late, r);
        final int[] next = {0};
        Thread[] t = new Thread[Math.max(2, Runtime.getRuntime().availableProcessors() * 2 / 3)];
        final long until = System.currentTimeMillis() + 60000;
        for (int i = 0; i < t.length; i++) (t[i] = new Thread() {
            public void run() {
                Brain e = new Brain();
                while (ends.size() < 372 && System.currentTimeMillis() < until) {
                    String s;
                    synchronized (next) {
                        if (next[0] >= late.size()) return;
                        s = late.get(next[0]++);
                    }
                    Board b = new Board(s);
                    if (b.legal().length < 3) continue;
                    int m = e.best(b, 30, 500), v = -e.score;
                    if (m == 0 || v < 250 || v > 650) continue;
                    // Rakip oynadıktan sonra sıra oyuncudadır
                    b.make(m);
                    if (b.check() || b.legal().length < 8) continue;
                    String[] f = b.fen().split(" ");
                    ends.add(f[0] + " " + f[1] + " " + f[2] + " " + f[3] + " 0 1|" + v);
                }
            }
        }).start();
        for (int i = 0; i < t.length; i++) t[i].join();
        PrintWriter g = new PrintWriter(x[2], "UTF-8");
        for (int i = 0; i < Math.min(372, ends.size()); i++) g.print(ends.get(i).split("\\|")[0] + "\n");
        g.close();
        System.out.println("günün oyunu: " + ends.size());
    }
}
