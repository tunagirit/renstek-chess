package com.renstek.chess;

import java.util.Random;

/** Bilgisayar rakip: konum puanı ve alfa-beta arama. Seviye, düşünme derinliği ve hata payıdır. */
final class Brain {
    static final int MATE = 30000, LEVELS = 8, NONE = -99999;
    /** Bundan büyük puan zorlama mat demektir. */
    static final int WON = MATE - 200;
    private static final int[] VALUE = {0, 100, 320, 330, 500, 950, 0}, PHASE = {0, 0, 1, 1, 2, 4, 0};
    // Seviye başına: derinlik, en uzun süre (ms), hata payı (yüzde bir piyon)
    private static final int[] DEPTH = {0, 1, 1, 2, 3, 4, 5, 7, 40}, TIME = {0, 500, 500, 700, 900, 1200, 1500, 2000, 3000}, BLUR = {0, 260, 110, 75, 45, 25, 10, 3, 0};
    /** Yaklaşık güç: test/Elo ölçümünden, programın taktik üstünlüğü düşülerek. Derinlik ya da hata payı değişirse yeniden ölçülür. */
    static final int[] ELO = {0, 500, 800, 1100, 1400, 1600, 1800, 2000, 2200};
    private static final int SIZE = 1 << 16;
    private static final int[][] MID = new int[7][128], END = new int[7][128];

    static {
        int[] center = {0, -14, 6, 20, 24, 26, 30, 0}, shelter = {22, 34, 14, -6, 0, -6, 36, 24};
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) continue;
            int f = s & 7, r = s >> 4, e = Math.abs(2 * f - 7) / 2 + Math.abs(2 * r - 7) / 2;
            boolean mid = f == 3 || f == 4;
            MID[1][s] = (mid ? center[r] : 0) - (f < 2 || f > 5 ? (r - 1) * 2 : 0) + (r - 1) * 3;
            END[1][s] = (r - 1) * (r - 1) * 3;
            MID[2][s] = 26 - 11 * e - (r == 0 ? 8 : 0);
            END[2][s] = 18 - 9 * e;
            MID[3][s] = 14 - 5 * e - (r == 0 ? 10 : 0);
            END[3][s] = 8 - 4 * e;
            MID[4][s] = (r == 6 ? 18 : 0) + (mid ? 6 : 0);
            END[4][s] = r == 6 ? 12 : 0;
            MID[5][s] = 4 - 2 * e - (r == 1 || r == 2 ? 0 : 2);
            END[5][s] = 20 - 7 * e;
            // Ortada açıkta kalan şah kötü, oyun sonunda merkezdeki şah iyi
            MID[6][s] = r > 0 ? -22 * Math.min(3, r) : shelter[f];
            END[6][s] = 24 - 11 * e;
            for (int k = 1; k < 6; k++) {
                MID[k][s] += VALUE[k];
                END[k][s] += VALUE[k];
            }
        }
    }

    volatile boolean stop;
    int nodes, score, reached;
    private Board b;
    private long until;
    private boolean halted;
    private final long[] table = new long[SIZE];
    private final int[] best = new int[SIZE], info = new int[SIZE];
    private final int[] list = new int[130 * 110], rank = new int[130 * 110], killer = new int[256], history = new int[16 * 128];
    private final int[][] pawns = new int[2][10];

    // --- konum puanı ---

    /** Sırası gelen açısından puan (piyon = 100). */
    int evaluate() {
        int mid = 0, end = 0, phase = 0, pair = 0;
        int[] sq = b.sq, w = pawns[0], l = pawns[1];
        for (int i = 0; i < 10; i++) w[i] = l[i] = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) {
                s += 7;
                continue;
            }
            int p = sq[s];
            if (p == 0) continue;
            int k = p & 7;
            if (k == 1) pawns[p >> 3][(s & 7) + 1] |= 1 << (s >> 4);
            phase += PHASE[k];
        }
        int pairs = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) {
                s += 7;
                continue;
            }
            int p = sq[s];
            if (p == 0) continue;
            int k = p & 7, c = p >> 3, f = (s & 7) + 1, r = s >> 4, seen = c == 0 ? s : s ^ 0x70;
            int m = MID[k][seen], e = END[k][seen];
            int[] own = pawns[c], other = pawns[1 - c];
            if (k == 1) {
                int ahead = c == 0 ? 0xFE << r & 255 : (1 << r) - 1;
                if (((other[f - 1] | other[f] | other[f + 1]) & ahead) == 0) {
                    int run = (seen >> 4) - 1;
                    m += run * run * 3;
                    e += 12 + run * run * 7;
                }
                if ((own[f - 1] | own[f + 1]) == 0) {
                    m -= 12;
                    e -= 10;
                }
                if ((own[f] & ahead) != 0) {
                    m -= 8;
                    e -= 18;
                }
            } else if (k == 3) pairs += c == 0 ? 1 : 16;
            else if (k == 4 && own[f] == 0) {
                m += other[f] == 0 ? 26 : 14;
                e += 10;
            } else if (k == 6 && phase > 8) {
                // Şahın önündeki piyon kalkanı
                int near = c == 0 ? 6 : 96;
                for (int i = Math.max(1, f - 1); i <= Math.min(8, f + 1); i++) if ((own[i] & near) == 0) m -= 14;
            }
            if (c == 0) {
                mid += m;
                end += e;
            } else {
                mid -= m;
                end -= e;
            }
        }
        if ((pairs & 15) > 1) pair += 32;
        if (pairs >> 4 > 1) pair -= 32;
        phase = Math.min(24, phase);
        int v = ((mid + pair) * phase + (end + pair) * (24 - phase)) / 24;
        // Yalnız kalan şahı kenara ve kendi şahına doğru sür; mat böyle bulunur
        if (phase <= 8 && Math.abs(v) > 350) {
            int win = v > 0 ? 0 : 1, a = b.king[win], z = b.king[1 - win];
            int gap = Math.abs((a & 7) - (z & 7)) + Math.abs((a >> 4) - (z >> 4)), edge = Math.abs(2 * (z & 7) - 7) / 2 + Math.abs(2 * (z >> 4) - 7) / 2;
            v += (edge * 9 + (14 - gap) * 5) * (win == 0 ? 1 : -1);
        }
        return b.turn == 0 ? v + 8 : 8 - v;
    }

    // --- arama ---

    private boolean halt() {
        if ((++nodes & 255) == 0 && (stop || System.currentTimeMillis() >= until)) halted = true;
        return halted;
    }

    /** Umut veren hamleler önce: eldeki en iyi, değerli alışlar, işe yaramış sessizler. */
    private void order(int o, int e, int first, int ply) {
        for (int i = o; i < e; i++) {
            int m = list[i], t = b.sq[m >> 7 & 127], p = b.sq[m & 127], q = m >> 14 & 7;
            rank[i] = m == first ? 1 << 30 : t != 0 || q != 0 ? (1 << 20) + VALUE[t & 7] * 16 + VALUE[q] * 16 - VALUE[p & 7]
                    : killer[ply * 2] == m || killer[ply * 2 + 1] == m ? 1 << 19 : Math.min(1 << 18, history[p * 128 + (m >> 7 & 127)]);
        }
    }

    /** Sıradaki en umutlu hamleyi i yerine getirir. */
    private int next(int i, int e) {
        int k = i;
        for (int j = i + 1; j < e; j++) if (rank[j] > rank[k]) k = j;
        int m = list[k], r = rank[k];
        list[k] = list[i];
        rank[k] = rank[i];
        list[i] = m;
        rank[i] = r;
        return m;
    }

    /** Alışlar bitene dek; yarıda kalan değiş tokuş yanlış puanlanmasın. */
    private int quiet(int alpha, int beta, int ply) {
        if (halt()) return 0;
        boolean check = ply < 60 && b.check();
        int top = check ? ply - MATE : evaluate();
        if (top >= beta || ply > 100) return top;
        int stand = top, o = ply * 130, e = b.gen(list, o, !check);
        if (top > alpha) alpha = top;
        order(o, e, 0, ply);
        for (int i = o; i < e; i++) {
            int m = next(i, e);
            if (!check && stand + VALUE[b.sq[m >> 7 & 127] & 7] + VALUE[m >> 14 & 7] + 180 < alpha && (m & Board.EP) == 0) continue;
            b.make(m);
            if (b.exposed()) {
                b.undo();
                continue;
            }
            int s = -quiet(-beta, -alpha, ply + 1);
            b.undo();
            if (halted) return 0;
            if (s > top) top = s;
            if (s > alpha) alpha = s;
            if (alpha >= beta) break;
        }
        return top;
    }

    private boolean heavy() {
        for (int s = 0; s < 120; s++) if ((s & 0x88) == 0 && b.sq[s] != 0 && b.sq[s] >> 3 == b.turn && (b.sq[s] & 7) != 1 && (b.sq[s] & 7) != 6) return true;
        return false;
    }

    private int search(int alpha, int beta, int depth, int ply, boolean pass) {
        if (b.half >= 100 || b.repeats() > 0) return 0;
        boolean check = b.check();
        if (check) depth++;
        if (depth <= 0 || ply > 60) return quiet(alpha, beta, ply);
        if (halt()) return 0;
        // Daha kısa bir mat zaten bulunduysa
        alpha = Math.max(alpha, ply - MATE);
        beta = Math.min(beta, MATE - ply);
        if (alpha >= beta) return alpha;
        int slot = (int) b.key & SIZE - 1, first = 0;
        if (table[slot] == b.key) {
            first = best[slot];
            int known = info[slot], s = (known >> 16);
            if ((known >> 2 & 63) >= depth) {
                // Mat uzaklığı kökten sayılır
                s = s > WON ? s - ply : s < -WON ? s + ply : s;
                int bound = known & 3;
                if (bound == 1 || bound == 2 && s >= beta || bound == 3 && s <= alpha) return s;
            }
        }
        if (pass && !check && beta - alpha == 1 && depth >= 3 && beta < WON && heavy() && evaluate() >= beta) {
            // Sıramızı versek bile iyiysek bu kadar derin bakmaya gerek yok
            pass();
            int s = -search(-beta, 1 - beta, depth - 3 - depth / 6, ply + 1, false);
            unpass();
            if (halted) return 0;
            if (s >= beta) return s > WON ? beta : s;
        }
        int o = ply * 130, e = b.gen(list, o, false), top = -MATE * 2, pick = 0, tried = 0, start = alpha;
        order(o, e, first, ply);
        for (int i = o; i < e; i++) {
            int m = next(i, e);
            boolean calm = b.sq[m >> 7 & 127] == 0 && m >> 14 == 0;
            int who = b.sq[m & 127];
            b.make(m);
            if (b.exposed()) {
                b.undo();
                continue;
            }
            int s;
            if (tried++ == 0) s = -search(-beta, -alpha, depth - 1, ply + 1, true);
            else {
                int less = calm && !check && depth >= 3 && tried > 3 ? tried > 10 ? 2 : 1 : 0;
                s = -search(-alpha - 1, -alpha, depth - 1 - less, ply + 1, true);
                if (s > alpha && less > 0) s = -search(-alpha - 1, -alpha, depth - 1, ply + 1, true);
                if (s > alpha && s < beta) s = -search(-beta, -alpha, depth - 1, ply + 1, true);
            }
            b.undo();
            if (halted) return 0;
            if (s > top) {
                top = s;
                pick = m;
            }
            if (s > alpha) alpha = s;
            if (alpha >= beta) {
                if (calm) {
                    if (killer[ply * 2] != m) {
                        killer[ply * 2 + 1] = killer[ply * 2];
                        killer[ply * 2] = m;
                    }
                    history[who * 128 + (m >> 7 & 127)] += depth * depth;
                }
                break;
            }
        }
        if (tried == 0) return check ? ply - MATE : 0;
        int keep = top > WON ? top + ply : top < -WON ? top - ply : top;
        table[slot] = b.key;
        best[slot] = pick;
        info[slot] = keep << 16 | Math.min(63, depth) << 2 | (top >= beta ? 2 : top > start ? 1 : 3);
        return top;
    }

    private int passEp;
    private final int[] eps = new int[130];

    /** Sırayı karşıya verir; konumun kendisi değişmez. */
    private void pass() {
        eps[passEp++] = b.skip();
    }

    private void unpass() {
        b.unskip(eps[--passEp]);
    }

    private void ready(Board from, int ms) {
        b = new Board(from);
        halted = false;
        nodes = 0;
        passEp = 0;
        until = System.currentTimeMillis() + ms;
        for (int i = 0; i < 256; i++) killer[i] = 0;
        for (int i = 0; i < history.length; i++) history[i] = 0;
        for (int i = 0; i < SIZE; i++) table[i] = 0;
    }

    /** Süre ya da derinlik bitene kadar en iyi hamle; yoksa 0. Puanı score, derinliği reached içindedir. */
    int best(Board from, int depth, int ms) {
        ready(from, ms);
        int[] moves = b.legal();
        reached = 0;
        score = 0;
        if (moves.length == 0) return 0;
        int found = moves[0];
        for (int d = 1; d <= depth && !halted; d++) {
            int s = sweep(moves, 0, d);
            if (s != NONE) {
                found = moves[0];
                score = s;
            }
            if (halted) break;
            reached = d;
            if (moves.length == 1 || Math.abs(score) > WON && d > MATE - Math.abs(score)) break;
        }
        return found;
    }

    /** moves'un at ve sonrasındakilerin en iyisini at yerine getirir, puanını döndürür; hiçbiri bitmediyse NONE. */
    private int sweep(int[] moves, int at, int d) {
        int alpha = -MATE * 2, pick = 0;
        for (int i = at; i < moves.length; i++) {
            b.make(moves[i]);
            int s = pick == 0 ? alpha + 1 : -search(-alpha - 1, -alpha, d - 1, 1, true);
            if (s > alpha && !halted) s = -search(-MATE * 2, -alpha, d - 1, 1, true);
            b.undo();
            if (halted) break;
            if (s > alpha) {
                alpha = s;
                pick = moves[i];
                // En iyi hamle sonraki derinlikte ilk denenir
                for (int j = i; j > at; j--) moves[j] = moves[j - 1];
                moves[at] = pick;
            }
        }
        return pick == 0 ? NONE : alpha;
    }

    /**
     * Oynanmış hamleyi en iyisiyle aynı derinlikte karşılaştırır: {en iyi hamle, puanı, oynananın puanı, ikinci en iyinin puanı}.
     * İkinciye yalnızca en iyi hamle oynandıysa bakılır, yoksa NONE. Durdurulursa null.
     */
    int[] judge(Board from, int played, int ms) {
        ready(from, ms);
        long end = until;
        int[] moves = b.legal(), r = null;
        for (int d = 1; d <= 14; d++) {
            // Yavaş telefonda da üç derinlik biter
            until = d <= 3 ? Long.MAX_VALUE : end;
            int top = sweep(moves, 0, d), got = top, other = NONE;
            if (halted) break;
            if (moves[0] != played) {
                b.make(played);
                got = -search(-MATE * 2, MATE * 2, d - 1, 1, true);
                b.undo();
            } else if (moves.length > 1) other = sweep(moves, 1, d);
            if (halted) break;
            r = new int[] {moves[0], top, got, other};
            if (moves.length == 1 && d > 3 || Math.abs(top) > WON && d > MATE - Math.abs(top) && Math.abs(got) > WON) break;
        }
        return stop ? null : r;
    }

    /** Seviyeye göre hamle: düşük seviye sığ bakar ve her hamlenin puanını biraz yanlış görür. left: saatinde kalan (ms), yoksa 0. */
    int choose(Board from, int level, Random r, int left) {
        int ms = TIME[level];
        if (left > 0) ms = Math.min(ms, Math.max(60, left / 30));
        // Açılışta her oyun aynı gitmesin
        int blur = Math.max(BLUR[level], from.full < 5 ? 14 : 0);
        if (blur == 0) return best(from, DEPTH[level], ms);
        int depth = DEPTH[level];
        if (level == LEVELS) depth = 6;
        ready(from, ms);
        int[] moves = b.legal(), v = new int[moves.length], last = new int[moves.length];
        if (moves.length == 0) return 0;
        for (int d = 1; d <= depth; d++) {
            for (int i = 0; i < moves.length && !halted; i++) {
                b.make(moves[i]);
                v[i] = -search(-MATE * 2, MATE * 2, d - 1, 1, true);
                b.undo();
            }
            if (halted) break;
            System.arraycopy(v, 0, last, 0, v.length);
        }
        int pick = 0, top = Integer.MIN_VALUE;
        for (int i = 0; i < moves.length; i++) {
            int s = last[i] > WON ? last[i] : last[i] + (int) (r.nextGaussian() * blur);
            if (s > top) {
                top = s;
                pick = moves[i];
                score = last[i];
            }
        }
        return pick;
    }
}
