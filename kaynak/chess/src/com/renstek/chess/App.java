package com.renstek.chess;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Vector;
import renstek.core.Feel;
import renstek.core.Shell;

/** Satrancın ekranları (Karo tasarımı). Kuralları Board, akışı Game, rakibi Brain, bulmacaları Puzzles bilir. */
final class App extends Shell {
    static final String VERSION = "0.1.4";
    private static final int NEW = 10, DAILY = 11, PUZZLES = 12, REPORT = 13;
    /** Kendi ekranları: oynanan maçlar ve bir maçın tekrarı. */
    private static final int PAST = 10, REPLAY = 11;
    private static final int LEVEL = 100, SIDE = 101, PACE = 102, START = 103, RESUME = 104, DAY = 105, QUIZ = 106, UNDO = 107, PREV = 108, NEXT = 109, HINT = 110, FLIP = 111, RESIGN = 112, AGAIN = 113, LOOK = 114, POINT = 115, PROMOTE = 116, MORE = 117, SOLVE = 118, MOVE = 119, OPEN = 120, JUDGE = 121, JUMP = 122;
    private static final String SLOT = "oyun.txt", DAYSLOT = "gunluk.txt", DONE = "cozulen.txt", PASTS = "gecmis.txt";
    private static final int LIT = 5, COORDS = 6, TURN = 7, BLIND = 8;
    private static final String[] SETTING = {"mode", "dark", "language", "sound", "haptic", "lit", "coords", "turn", "blind"};
    private static final int BOARD = 0, MAN = 1, COLOR = 2;
    private static final String[] GOODS = {"board", "piece", "accent"};
    private static final int[] DEAR = {0, 300, 300, 400, 400, 500, 500, 600, 600, 800, 1000, 1500};
    private static final int[][] PRICE = {DEAR, DEAR, DEAR};
    /** Süre seçenekleri: saniye ve hamle başına ek. */
    private static final int[] BASE = {0, 60, 180, 300, 600, 900, 1800}, INC = {0, 0, 2, 0, 0, 10, 0};
    private static final int[] REWARD = {0, 10, 10, 15, 20, 25, 35, 45, 60};
    private static final int BADGES = 10, DAYLEVEL = 5;
    private static final int[] KINDS = {Puzzles.MATES, Puzzles.TACTIC, Puzzles.MATE1, Puzzles.MATE2, Puzzles.MATE3, Puzzles.ENDING};
    private static final int SHORT = 20000;
    private static final int SEEN = 0xFFF2C230, RED = 0xFFD3303A, GREEN = 0xFF3C9A5F;

    private final Path plank = path("M 4 4 L 20 4 L 20 20 L 4 20 Z M 12 4 L 12 20 M 4 12 L 20 12"),
            pawn = path("O 12 7 3.500 M 10 10.500 C 10 14 8.500 15.500 7 17 L 17 17 C 15.500 15.500 14 14 14 10.500 M 5.500 20.500 L 18.500 20.500"),
            ahead = path("M 9 5 L 16 12 L 9 19"), endless = path("M 12 12 C 9 7 3 7 3 12 C 3 17 9 17 12 12 C 15 7 21 7 21 12 C 21 17 15 17 12 12 Z");

    /** Hamle kalitelerinin renkleri ve simgeleri; simgesi olmayanların işareti yazıdır. */
    private static final int[] TONE = {0xFF12A594, 0xFF4F86C6, 0xFF3C9A5F, 0xFF5BA84A, 0xFF7C9A5C, 0xFFB08A5E, 0xFF7D8A96, 0xFFE3AE27, 0xFFE8853A, 0xFFB98A12, 0xFFD9655A, 0xFFC42B33};
    private static final String[] SIGN = {"!!", "!", null, null, null, null, null, "?!", "?", null, null, "??"};
    private final Path[] glyph = {null, null, path("M 12 3.500 L 14.600 9.200 L 20.800 9.900 L 16.200 14 L 17.500 20.200 L 12 17 L 6.500 20.200 L 7.800 14 L 3.200 9.900 L 9.400 9.200 Z"), path("M 5 11 L 5 20 M 9 20 L 9 11 L 12 4 C 15 4 14.500 7 14 10 L 20 10 L 18 20 Z"), check,
            path("M 12 7 C 9 5 6 5 3.500 5.500 L 3.500 18.500 C 6 18 9 18 12 20 C 15 18 18 18 20.500 18.500 L 20.500 5.500 C 18 5 15 5 12 7 Z M 12 7 L 12 20"), path("M 4 12 L 19 12 M 13 6 L 19 12 L 13 18"), null, null, path("M 5 12 L 19 12"), cross, null};
    private final Path before = path("M 16.500 5 L 7 12 L 16.500 19 Z"), after = path("M 7.500 5 L 17 12 L 7.500 19 Z"), turnIcon = path("M 8 20 L 8 4 M 4 8 L 8 4 L 12 8 M 16 4 L 16 20 M 12 16 L 16 20 L 20 16");

    private final Look look = new Look();
    private final Random random = new Random();
    private Brain brain;
    private Puzzles puzzles;
    private String[] scenes;

    private Game game, saved, daily;
    private int level, sidePick, pace;
    private int wonCoins, wonBadges;
    private boolean told;

    // Bulmaca: 0 oynanıyor, 1 çözüldü, 2 çözüm gösterildi
    private boolean quiz, quizDaily, missed, solving;
    private int quizKind, quizId, quizAt, quizState, gain;
    private int[] steps;
    private byte[] done;
    /** Karedeki doğru ve yanlış işareti. */
    private int markAt = -1;
    private boolean markGood;

    // Tahtanın bu karedeki yeri; u kare eni
    private float bl, bt, u, panel;
    private boolean wide, flip;
    private Bitmap field;
    private String fieldKey = "";

    /** Gösterilen konum kaç hamle sonrası; canlı oyunda hamle sayısına eşit. */
    private int view, pastPly = -1;
    private Board past;
    private final int[] first = new int[16];

    private int sel = -1;
    private int[] legal = new int[0];
    private int hint, hintLevel;
    private int askFrom = -1, askTo;

    private boolean holding, dragging, again, rolling;
    private float downX, downY, atX, atY, lastX;

    // Kayan taş
    private int slideMove, slideGone;
    private boolean slideBack;
    private float fly = 1, party = 9, fallen = 1;
    private float strip0, stripMax;
    private float ll, lt, lr, lb;

    // Geçmiş: bitmiş maçlar, açılan maç ve değerlendirmesi
    private Vector pasts;
    private Past past1;
    private Review review;
    private HashSet book;
    private boolean replay, judging;
    private int eloGain, bestAt = -1;
    private String bestSan = "";
    private float gl, gt, gr, gb;

    private String note = "";
    private float noted = 9, noteFor;
    private boolean busy, thinking;
    private int ticket;

    App(Activity a) {
        super(a, "chess", VERSION, new int[] {R.raw.dugme, R.raw.hamle, R.raw.not, R.raw.hata, R.raw.tamam, R.raw.bitti, R.raw.rok, R.raw.alis, R.raw.sah, R.raw.mat}, SETTING,
                new int[] {0, 0, 0, 1, 1, 1, 1, 0, 0}, new int[] {3, 2, -1, 0, 0, 0, 0, 0, 5}, new int[] {3, 2, 4});
        sells(GOODS, PRICE, new Path[] {plank, pawn, drop});
        saved = Game.load(store.load(SLOT));
        level = store.num("level", 3);
        sidePick = store.num("side", 0);
        pace = store.num("pace", 0);
        // Bulmaca puanı 0.1.0'da 1000'den başlıyordu, artık 0'dan
        if (store.num("zero", 0) == 0) {
            if (store.num("rated", 0) > 0) {
                store.put("rating", Math.max(0, store.num("rating", 1000) - 1000));
                store.put("best", store.num("rating", 0));
                store.put("rated", 0);
            }
            store.put("zero", 1);
        }
        style();
    }

    private byte[] asset(String name) {
        try {
            InputStream in = activity.getAssets().open(name);
            try {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
                return o.toByteArray();
            } finally {
                in.close();
            }
        } catch (IOException e) {
            throw new RuntimeException(e.toString());
        }
    }

    private Puzzles puzzles() {
        if (puzzles == null) puzzles = new Puzzles(asset("bulmaca.bin"));
        return puzzles;
    }

    // --- görünüm ---

    protected void style() {
        super.style();
        look.accent = accent;
        look.tile = tile;
        look.light = light;
        bars(bg, light);
    }

    private String player(int s) {
        if (game.level == Game.FRIEND) return t(s == 0 ? "white" : "black");
        return s == game.me ? t("you") : t("computer") + " " + game.level;
    }

    /** "Bilgisayar 4 (1400)": seviye ve yaklaşık Elo. */
    private String bot(int k) {
        return t("computer") + " " + k + " (" + Brain.ELO[k] + ")";
    }

    private String badge(int i) {
        switch (i) {
            case 0: return t("wins") + ": 1";
            case 1: return t("wins") + ": 10";
            case 2: return t("wins") + ": 50";
            case 3: return t("wins") + ": 100";
            case 4: return t("computer") + " 8";
            case 5: return t("puzzles") + ": 10";
            case 6: return t("puzzles") + ": 100";
            case 7: return t("puzzles") + ": 500";
            case 8: return t("rating") + ": 1500";
            default: return t("badge8");
        }
    }

    private String aim(int kind) {
        if (kind >= Puzzles.MATE1 && kind <= Puzzles.MATE3) return t("mateIn", "" + kind, "");
        if (kind == Puzzles.LONG || kind == Puzzles.MATES) return t("findMate");
        return t(kind == Puzzles.MIX ? "mixed" : kind == Puzzles.ENDING ? "endings" : "find");
    }

    // --- oyun akışı ---

    protected boolean ticking() {
        return !quiz && game != null && game.base > 0 && !game.over() && game.b.n > 0;
    }

    /** Kabuk her tam saniyede yeniden çizer; geri sayımda sıradaki saniyeye kalan süre esastır. */
    protected int time() {
        return game == null ? 0 : (int) (1000 - game.left[game.b.turn] % 1000);
    }

    /** Son 20 saniyede saniyenin onda biri de akar. */
    protected int beat() {
        return game != null && game.left[game.b.turn] <= SHORT ? 100 : 1000;
    }

    protected void passed(long ms) {
        game.tick(ms);
        if (game.over()) finished();
    }

    private void changed() {
        if (!quiz && !replay && game != null) store.later(game.day.length() > 0 ? DAYSLOT : SLOT, game.save());
    }

    protected void save() {
        if (!quiz && !replay && game != null) store.save(game.day.length() > 0 ? DAYSLOT : SLOT, game.save());
    }

    protected void discard() {
        boolean day = game != null && game.day.length() > 0;
        store.save(day ? DAYSLOT : SLOT, "");
        calm();
        if (day) daily = null;
        else saved = null;
        game = null;
        show(HOME);
    }

    private boolean resumable() {
        return saved != null && !saved.over();
    }

    private void enter(Game g, boolean puzzle) {
        stopClock();
        quiz = puzzle;
        replay = false;
        told = g.over();
        set(g);
        show(GAME);
    }

    private void set(Game g) {
        game = g;
        flip = g.level != Game.FRIEND ? g.me == 1 : set[TURN] == 1 && g.b.turn == 1;
        for (int i = 0; i < 16; i++) first[i] = 0;
        Board b = new Board(g.start);
        for (int s = 0; s < 120; s++) if ((s & 0x88) == 0) first[b.sq[s]]++;
    }

    private void begin(int level) {
        int me = sidePick == 1 ? random.nextInt(2) : sidePick / 2;
        saved = new Game(level, me, BASE[pace], INC[pace], Board.START);
        enter(saved, false);
        changed();
    }

    protected void shown() {
        holding = dragging = rolling = false;
        sel = -1;
        askFrom = -1;
        markAt = -1;
        endHint();
        fly = 1;
        fallen = 1;
        party = noted = 9;
        calm();
        pastPly = -1;
        if (replay && screen != REPLAY) {
            replay = false;
            game = null;
            review = null;
        }
        if (screen == REPLAY) live();
        if (screen == GAME && game != null) {
            live();
            go(quiz ? 650 : 300);
        }
    }

    public void close() {
        calm();
        super.close();
    }

    /** Bekleyen işleri bırakır. */
    private void calm() {
        ticket++;
        busy = thinking = judging = false;
        if (brain != null) brain.stop = true;
    }

    private void live() {
        view = game.b.n;
        strip0 = 1e6f;
        legal = game.over() ? new int[0] : game.b.legal();
        sel = -1;
        invalidate();
    }

    private void say(String s, float seconds) {
        note = s;
        noted = 0;
        noteFor = seconds;
        invalidate();
    }

    /** Biraz sonra sıradaki kendiliğinden olan işi yapar. */
    private void go(int ms) {
        busy = true;
        final int mine = ++ticket;
        handler.postDelayed(new Runnable() {
            public void run() {
                if (mine != ticket || screen != GAME || sheet != NONE || game == null) return;
                busy = false;
                turn();
                invalidate();
            }
        }, ms);
    }

    protected void closeSheet() {
        boolean was = sheet != NONE && sheet != WON;
        super.closeSheet();
        if (was && screen == GAME && game != null) go(100);
    }

    private void turn() {
        if (quiz) {
            quizTurn();
            return;
        }
        if (game.over()) {
            if (!told) {
                told = true;
                open(WON);
            }
            return;
        }
        if (game.level == Game.FRIEND) {
            if (set[TURN] == 1) flip = game.b.turn == 1;
        } else if (!game.human(game.b.turn)) think(false);
    }

    /** Bilgisayarın hamlesi ya da (tip) oyuncuya ipucu; ekranı bekletmeden düşünür. */
    private void think(final boolean tip) {
        final Game g = game;
        final Board b = new Board(g.b);
        final int mine = ++ticket, left = g.base > 0 ? (int) g.left[b.turn] : 0;
        final long began = System.currentTimeMillis();
        busy = thinking = true;
        if (brain == null) brain = new Brain();
        final Brain e = brain;
        e.stop = true;
        // Eski telefonlarda iş parçacığının yığını küçüktür; arama derin iner
        new Thread(null, new Runnable() {
            public void run() {
                final int m;
                synchronized (e) {
                    if (mine != ticket) return;
                    e.stop = false;
                    m = tip ? e.best(b, 14, 900) : e.choose(b, g.level, new Random(), left);
                }
                long rest = tip ? 0 : Math.max(0, began + (left > 0 && left < 30000 ? 150 : 450) - System.currentTimeMillis());
                handler.postDelayed(new Runnable() {
                    public void run() {
                        if (mine != ticket || game != g || screen != GAME) return;
                        busy = thinking = false;
                        if (sheet != NONE || g.over()) return;
                        if (tip) {
                            hint = m;
                            g.helped = true;
                            changed();
                            hintLevel = 2;
                            invalidate();
                        } else play(m, false);
                    }
                }, rest);
            }
        }, "satranc", 512 * 1024).start();
    }

    /** Hamleyi oynar; dropped: taş parmakla bırakıldı, kaymasına gerek yok. */
    private void play(int m, boolean dropped) {
        sync();
        if (!quiz && game.over()) return;
        Board b = game.b;
        boolean took = b.sq[Board.to(m)] != 0 || (m & Board.EP) != 0;
        slide(m, false, b.sq[Board.to(m)]);
        if (dropped && (m & Board.CASTLE) == 0) fly = 1;
        endHint();
        markAt = -1;
        game.play(m);
        live();
        feel.play(b.check() ? b.legal().length == 0 ? Feel.LAST : Feel.MORE : took ? Feel.EXTRA : (m & Board.CASTLE) != 0 ? Feel.DEAL : Feel.PLACE);
        if (quiz) return;
        changed();
        if (game.over()) finished();
        else if (!game.human(b.turn)) go(120);
        else if (game.level == Game.FRIEND && set[TURN] == 1) go(420);
        restartClock();
    }

    private void slide(int m, boolean back, int gone) {
        slideMove = m;
        slideBack = back;
        slideGone = gone;
        fly = 0;
    }

    private void finished() {
        calm();
        endHint();
        sel = askFrom = -1;
        legal = new int[0];
        told = false;
        party = 0;
        fallen = game.winner == 2 ? 1 : 0;
        reward();
        pasts().add(0, new Past(System.currentTimeMillis() / 60000, game.save(), ""));
        store.later(PASTS, Past.save(pasts));
        final int kind = game.winner == 2 ? Feel.DONE : game.human(game.winner) ? Feel.WIN : Feel.ERROR;
        // Matın sesi hamleyle birlikte çalındı
        if (game.why != Game.MATE) handler.postDelayed(new Runnable() {
            public void run() {
                feel.play(kind);
            }
        }, 260);
        changed();
        go(1700);
    }

    /** İstatistik, puan ve rozetler; oyun bitince bir kez. */
    private void reward() {
        wonCoins = wonBadges = eloGain = 0;
        if (game.level == Game.FRIEND) return;
        if (rated()) {
            int mine = store.num("elo", 0), n = store.num("eloGames", 0);
            eloGain = Past.elo(mine, Brain.ELO[game.level], game.winner == 2 ? .5 : game.winner == game.me ? 1 : 0, n) - mine;
            store.put("elo", mine + eloGain);
            store.put("eloGames", n + 1);
        }
        int l = game.level;
        store.add("s" + l, 1);
        if (game.winner == 2) {
            store.add("d" + l, 1);
            wonCoins = REWARD[l] / 2;
        } else if (game.winner != game.me) store.put("series", 0);
        else {
            store.add("w" + l, 1);
            int row = store.num("series", 0) + 1;
            store.put("series", row);
            if (row > store.num("longest", 0)) store.put("longest", row);
            wonCoins = REWARD[l];
            if (game.day.length() > 0 && !solved(1)) {
                wonCoins += 40;
                solve(1, game.day);
            }
        }
        badges();
        store.add("coins", wonCoins);
    }

    /** Elo yalnızca baştan başlayan, ipucu ve geri alma kullanılmamış maçta değişir. */
    private boolean rated() {
        return game.level != Game.FRIEND && game.day.length() == 0 && !game.helped;
    }

    private void badges() {
        int all = 0, n = store.num("solved", 0);
        for (int i = 1; i <= Brain.LEVELS; i++) all += store.num("w" + i, 0);
        boolean[] got = {all >= 1, all >= 10, all >= 50, all >= 100, store.num("w8", 0) > 0, n >= 10, n >= 100, n >= 500, store.num("best", 0) >= 1500, store.num("streak", 0) >= 7};
        int have = store.num("badges", 0);
        wonBadges = 0;
        for (int i = 0; i < BADGES; i++) if (got[i] && (have >> i & 1) == 0) wonBadges |= 1 << i;
        store.put("badges", have | wonBadges);
        wonCoins += 50 * bits(wonBadges);
    }

    private static int bits(int m) {
        int n = 0;
        for (; m != 0; m &= m - 1) n++;
        return n;
    }

    private boolean solved(int i) {
        return store.text("day" + i).equals(today(0));
    }

    private void solve(int i, String day) {
        store.text("day" + i, day);
        String last = store.text("lastDay");
        if (last.equals(day)) return;
        store.put("streak", last.equals(today(1)) ? store.num("streak", 0) + 1 : 1);
        store.text("lastDay", day);
    }

    private int streak() {
        String last = store.text("lastDay");
        return last.equals(today(0)) || last.equals(today(1)) ? store.num("streak", 0) : 0;
    }

    private boolean free() {
        return game != null && !busy && !game.over() && view == game.b.n && game.human(game.b.turn) && (!quiz || quizState == 0 && game.b.n > 0);
    }

    private boolean canUndo() {
        return !quiz && game != null && !game.over() && game.canUndo() && (thinking || !busy);
    }

    private void undo() {
        if (!canUndo()) return;
        sync();
        calm();
        Board b = game.b;
        int m = b.moves[b.n - 1];
        int gone = b.gone[b.n - 1];
        game.undo();
        game.helped = true;
        endHint();
        live();
        slide(m, true, gone);
        if (game.level == Game.FRIEND && set[TURN] == 1) go(300);
        else if (!game.human(b.turn)) go(300);
        changed();
        feel.play(Feel.NOTE);
        restartClock();
    }

    /** Geçmişte gezinir. */
    private void seek(int ply) {
        ply = Math.max(0, Math.min(game.b.n, ply));
        if (ply == view) return;
        int old = view;
        if (Math.abs(ply - old) == 1) {
            int i = Math.min(ply, old);
            slide(game.b.moves[i], ply < old, game.b.gone[i]);
        } else fly = 1;
        view = ply;
        sel = askFrom = -1;
        keep();
        feel.play(Feel.NOTE);
        invalidate();
    }

    private Board shownBoard() {
        if (view == game.b.n) return game.b;
        if (pastPly != view || past == null) {
            past = game.at(view);
            pastPly = view;
        }
        return past;
    }

    private void endHint() {
        hint = hintLevel = 0;
    }

    private void hint() {
        if (!free()) return;
        sel = -1;
        if (!quiz) {
            if (hint == 0) think(true);
            return;
        }
        // Bulmacada önce taş, ikinci istekte hamle gösterilir
        hint = find(steps[quizAt]);
        hintLevel = Math.min(2, hintLevel + 1);
        miss();
        feel.play(Feel.TICK);
        invalidate();
    }

    private int find(int step) {
        int[] a = game.b.legal();
        for (int i = 0; i < a.length; i++) if ((a[i] & 0x1FFFF) == step) return a[i];
        return 0;
    }

    // --- bulmaca ---

    private int rating() {
        return store.num("rating", 0);
    }

    private static int dayNumber(String day) {
        int d = Integer.parseInt(day);
        return (d / 10000 - 2026) * 372 + (d / 100 % 100 - 1) * 31 + d % 100;
    }

    private void startQuiz(int kind, boolean day) {
        Puzzles p = puzzles();
        if (done == null) {
            done = new byte[p.count / 8 + 1];
            String s = store.load(DONE);
            for (int i = 0; i + 1 < s.length() && i / 2 < done.length; i += 2) done[i / 2] = (byte) Integer.parseInt(s.substring(i, i + 2), 16);
        }
        quizKind = kind;
        quizDaily = day;
        quizId = day ? p.daily(dayNumber(today(0))) : p.near(rating(), kind, done, random);
        if (quizId < 0) {
            // Bu türün hepsi çözülmüş: baştan
            for (int i = 0; i < p.count; i++) if (p.fits(i, kind)) done[i >> 3] &= ~(1 << (i & 7));
            quizId = p.near(rating(), kind, done, random);
        }
        steps = p.moves(quizId);
        quizAt = quizState = gain = 0;
        missed = solving = false;
        Board b = p.board(quizId);
        enter(new Game(1, b.turn ^ 1, 0, 0, b.fen()), true);
    }

    private void quizTurn() {
        if (quizState != 0) return;
        if (markAt >= 0 && !markGood) {
            // Yanlış hamle geri döner, yeniden denenir
            Board b = game.b;
            int m = b.moves[b.n - 1], gone = b.gone[b.n - 1];
            game.undo();
            markAt = -1;
            live();
            slide(m, true, gone);
            return;
        }
        if (quizAt < steps.length && (solving || !game.human(game.b.turn))) {
            play(find(steps[quizAt++]), false);
            if (quizAt >= steps.length) {
                quizState = 2;
                sel = -1;
            } else if (solving) go(750);
        }
    }

    private void answer(int m, boolean dropped) {
        boolean right = (m & 0x1FFFF) == steps[quizAt];
        play(m, dropped);
        // Başka bir mat da doğrudur
        boolean mate = game.over() && game.why == Game.MATE;
        markAt = Board.to(m);
        markGood = right || mate;
        if (!markGood) {
            miss();
            feel.play(Feel.ERROR);
            go(900);
            return;
        }
        quizAt++;
        if (!mate && quizAt < steps.length) {
            go(450);
            return;
        }
        quizState = 1;
        party = 0;
        wonCoins = 0;
        boolean fresh = !quizDaily || !solved(0);
        if (fresh) {
            store.add("solved", 1);
            wonCoins = quizDaily ? missed ? 15 : 40 : missed ? 1 : 5;
            if (quizDaily) solve(0, today(0));
            else if (!missed) score(1);
            finishQuiz();
        }
        if (game.b.legal().length > 0) handler.postDelayed(new Runnable() {
            public void run() {
                feel.play(Feel.DONE);
            }
        }, 220);
    }

    /** Rozetleri, puanı ve sorulmuş bulmacaları yazar. */
    private void finishQuiz() {
        badges();
        store.add("coins", wonCoins);
        for (int i = 0; i < BADGES; i++) if ((wonBadges >> i & 1) != 0) say(t("badgeWon", badge(i), ""), 2.4f);
        mark();
    }

    private void mark() {
        if (quizDaily) return;
        done[quizId >> 3] |= 1 << (quizId & 7);
        StringBuffer s = new StringBuffer();
        for (int i = 0; i < done.length; i++) s.append(Character.forDigit(done[i] >> 4 & 15, 16)).append(Character.forDigit(done[i] & 15, 16));
        store.save(DONE, s.toString());
    }

    /** İlk yanlış ya da ipucu bulmaca puanını bir kez düşürür. */
    private void miss() {
        if (missed) return;
        missed = true;
        if (quizDaily) return;
        score(0);
        mark();
    }

    private void score(int won) {
        int r = rating(), n = store.num("rated", 0);
        int next = Past.elo(r, puzzles.rating(quizId), won, n);
        if (next == r) next += won == 1 ? 1 : r > 0 ? -1 : 0;
        gain = Math.min(2900, next) - r;
        r += gain;
        store.put("rating", r);
        store.put("rated", n + 1);
        if (r > store.num("best", 0)) store.put("best", r);
    }

    // --- geçmiş ve değerlendirme ---

    private Vector pasts() {
        if (pasts == null) pasts = Past.load(store.load(PASTS));
        return pasts;
    }

    private void openPast(int i, boolean judge) {
        Game g = Game.load(((Past) pasts().get(i)).game);
        if (g == null) return;
        if (screen == GAME) save();
        stopClock();
        past1 = (Past) pasts.get(i);
        quiz = false;
        replay = true;
        set(g);
        if (g.level == Game.FRIEND) flip = false;
        review = past1.review.length() > 0 ? Review.load(g, past1.review) : null;
        bestAt = -1;
        show(REPLAY);
        if (judge && review == null) judge();
        else if (review != null) first();
    }

    /** Değerlendirme hep ilk hamleden izlenir. */
    private void first() {
        view = 0;
        strip0 = 0;
    }

    /** Maçı arka planda hamle hamle değerlendirir; sonuç geldikçe ekranda görünür. */
    private void judge() {
        if (judging || review != null && review.done()) return;
        final Past p = past1;
        final int mine = ++ticket;
        final Review w = review = new Review(game);
        final int ms = Math.max(150, Math.min(400, 24000 / w.count));
        judging = true;
        first();
        if (brain == null) brain = new Brain();
        final Brain e = brain;
        e.stop = true;
        final Runnable draw = new Runnable() {
            public void run() {
                if (mine != ticket) return;
                if (w.done()) {
                    judging = false;
                    p.review = w.save();
                    store.later(PASTS, Past.save(pasts));
                    feel.play(Feel.DONE);
                    if (sheet == NONE) open(REPORT);
                }
                invalidate();
            }
        };
        new Thread(null, new Runnable() {
            public void run() {
                synchronized (e) {
                    if (mine != ticket) return;
                    if (book == null) book = Review.book(new String(asset("acilis.bin")));
                    e.stop = false;
                    while (mine == ticket && !w.done() && w.step(e, book, ms)) handler.post(draw);
                }
            }
        }, "degerlendirme", 512 * 1024).start();
    }

    /** Oynanan hamlenin yerine en iyisinin yazımı; hamle zaten en iyiyse boş. */
    private String better(int ply) {
        if (bestAt != ply) {
            bestAt = ply;
            bestSan = review.best[ply] == game.b.moves[ply] ? "" : game.at(ply).san(review.best[ply]);
        }
        return bestSan;
    }

    /** Gösterilen hamlenin kalitesi; değerlendirilmediyse -1. */
    private int quality() {
        return replay && review != null && view > 0 && view <= review.n ? review.kind[view - 1] : -1;
    }

    private void mark(int k, float x, float y, float z) {
        box(x - z / 2, y - z / 2, x + z / 2, y + z / 2, z * .3f, TONE[k]);
        if (SIGN[k] != null) text(SIGN[k], x, y, z * .68f, 0xFFFFFFFF, CENTER, bold, z * .84f);
        else icon(glyph[k], x, y, z * .76f, 0xFFFFFFFF);
    }

    /** Geçmiş: en yeni maç üstte. */
    private void history() {
        float l = column(520f), rr = x0 + x1 - l, y = page(60 * dp), rh = 68 * dp;
        Vector v = pasts();
        int n = v.size();
        if (n == 0) paragraph(t("noGames"), l + 4 * dp, y + 10 * dp, rr - l - 8 * dp, 17 * dp, muted, true);
        else box(l, y, rr, y + rh * n, 16 * dp, tile);
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM, new Locale(tongue().substring(0, 2)));
        for (int i = 0; i < n; i++, y += rh) {
            if (y + rh < y0 || y > getHeight() + rh) continue;
            Past p = (Past) v.get(i);
            float m = y + rh / 2, x = l + 14 * dp, z = 36 * dp;
            if (pressed(OPEN, i)) box(l, y, rr, y + rh, 16 * dp, mix(tile, ink, .08f));
            if (i > 0) rule(l, y, rr);
            boolean two = p.level == Game.FRIEND, draw = p.winner == 2;
            box(x, m - z / 2, x + z, m + z / 2, 10 * dp, draw ? 0xFF7D8A96 : two ? light ? bg : plate() : p.winner == p.me ? GREEN : RED);
            if (draw) text("=", x + z / 2, m, 24 * dp, 0xFFFFFFFF, CENTER, bold, 0);
            else if (two) look.man(canvas, worn[MAN], Board.KING | p.winner << 3, x + z / 2, m, 31 * dp, 255);
            else icon(p.winner == p.me ? check : cross, x + z / 2, m, 24 * dp, 0xFFFFFFFF);
            int acc = p.accuracy(two ? 0 : p.me);
            float side = 26 * dp;
            arrow(ahead, rr - 18 * dp, m, 18 * dp, muted);
            if (acc >= 0) side += text(two ? acc + "% " + p.accuracy(1) + "%" : acc + "%", rr - 32 * dp, m, 16 * dp, mine, RIGHT, bold, 90 * dp) + 12 * dp;
            x += z + 12 * dp;
            text(two ? t("two") : bot(p.level), x, m - 12 * dp, 17 * dp, ink, LEFT, normal, rr - x - side);
            text(df.format(new Date(p.when * 60000)) + " · " + t("why" + p.why) + " · " + t("moves") + ": " + (p.moves + 1) / 2, x, m + 12 * dp, 13 * dp, muted, LEFT, normal, rr - x - side);
            hit(l, y, rr, y + rh, OPEN, i, false);
        }
        endPage(y, t("history"));
    }

    /** Hamlenin kalitesi ve daha iyisi; değerlendirilmemiş maçta başlatma düğmesi. */
    private void verdict(float l, float t, float r, float b) {
        float m = (t + b) / 2, x = l;
        if (review == null) {
            button(l, t, r, b, t("review"), null, JUDGE, 0, true);
            return;
        }
        int k = quality();
        if (k < 0) {
            box(l, t, r, b, 12 * dp, tile);
            if (judging) {
                int part = review.n * 100 / review.count;
                float w = text(part + "%", r - 12 * dp, m - 4 * dp, 17 * dp, mine, RIGHT, bold, 0);
                text(t("review"), l + 12 * dp, m - 4 * dp, 17 * dp, ink, LEFT, normal, r - l - w - 36 * dp);
                box(l + 12 * dp, b - 9 * dp, r - 12 * dp, b - 5 * dp, 2 * dp, mix(tile, line, .8f));
                box(l + 12 * dp, b - 9 * dp, l + 12 * dp + Math.max(4 * dp, (r - l - 24 * dp) * part / 100), b - 5 * dp, 2 * dp, accent);
            } else {
                float w = text(review.accuracy(0) + "% – " + review.accuracy(1) + "%", r - 12 * dp, m, 17 * dp, mine, RIGHT, bold, 0);
                text(t("accuracy"), l + 12 * dp, m, 17 * dp, ink, LEFT, normal, r - l - w - 36 * dp);
            }
            return;
        }
        box(l, t, r, b, 12 * dp, mix(tile, TONE[k], light ? .16f : .24f));
        mark(k, l + 24 * dp, m, 30 * dp);
        x += 48 * dp;
        String best = k <= Review.GREAT ? "" : better(view - 1);
        float room = r - x - 10 * dp;
        // Dar sütunda iki satır
        boolean two = r - l < 300 * dp && best.length() > 0;
        if (best.length() > 0) {
            if (two) text(t("q2") + ":  " + best, x, m + 10 * dp, 14 * dp, muted, LEFT, normal, room);
            else room -= text(t("q2") + ":  " + best, r - 12 * dp, m, 15 * dp, muted, RIGHT, normal, room * .5f) + 14 * dp;
        }
        text(t("q" + k), x, two ? m - 9 * dp : m, 18 * dp, ink, LEFT, bold, room);
    }

    /** Üstünlüğün gidişi: yukarısı beyazın. Dokununca o hamleye gider. */
    private void graph(float l, float t, float r, float b) {
        gl = l;
        gt = t;
        gr = r;
        gb = b;
        if (b - t < 30 * dp || review == null) {
            gr = l;
            return;
        }
        box(l, t, r, b, 10 * dp, 0xFF55565F);
        float w = r - l - 12 * dp, h = b - t, x = l + 6 * dp, step = w / review.count;
        Path p = new Path();
        p.moveTo(x, b - 4 * dp);
        for (int i = 0; i <= review.n; i++) p.lineTo(x + step * i, level(i, t, h));
        p.lineTo(x + step * review.n, b - 4 * dp);
        p.close();
        if (review.n > 0) {
            paint.setColor(0xFFEDEDF0);
            canvas.drawPath(p, paint);
        }
        paint.setColor(0x80808088);
        canvas.drawRect(x, (t + b) / 2 - .5f * dp, x + w, (t + b) / 2 + .5f * dp, paint);
        for (int i = 1; i <= review.n; i++) {
            int k = review.kind[i - 1];
            if (k > Review.GREAT && k != Review.MISTAKE && k < Review.MISSED_WIN) continue;
            paint.setColor(TONE[k]);
            canvas.drawCircle(x + step * i, level(i, t, h), 3.5f * dp, paint);
        }
        if (view <= review.n) {
            paint.setColor(accent);
            canvas.drawRect(x + step * view - dp, t + 3 * dp, x + step * view + dp, b - 3 * dp, paint);
        }
    }

    private float level(int i, float t, float h) {
        return t + 5 * dp + (h - 10 * dp) * (float) (1 - Review.hope(review.cp[i]));
    }

    /** Değerlendirmenin özeti: iki tarafın isabeti ve her kaliteden kaç hamlesi var. */
    private void report(float l, float y, float r, float h, boolean tight) {
        if (review == null) return;
        float c = (l + r) / 2, w = r - l, top = 34 * dp, bh = (tight ? 42 : 54) * dp;
        for (int s = 0; s < 2; s++) {
            float a = s == 0 ? l : c + 5 * dp, e = s == 0 ? c - 5 * dp : r, m = y + top + 24 * dp;
            box(a, m - 24 * dp, e, m + 24 * dp, 12 * dp, tile);
            box(a + 8 * dp, m - 17 * dp, a + 42 * dp, m + 17 * dp, 10 * dp, plate());
            look.man(canvas, worn[MAN], Board.KING | s << 3, a + 25 * dp, m, 29 * dp, 255);
            float v = text(review.accuracy(s) + "%", e - 10 * dp, m, 22 * dp, mine, RIGHT, bold, 0);
            text(player(s), a + 50 * dp, m, 15 * dp, ink, LEFT, normal, e - a - v - 66 * dp);
        }
        text(t("accuracy"), l + 4 * dp, y + 14 * dp, 20 * dp, ink, LEFT, bold, w - 8 * dp);
        y += top + 56 * dp;
        int cols = tight ? 2 : 1, rows = Review.KINDS / cols;
        float rh = (h - top - 56 * dp - bh - 10 * dp) / rows, cw = tight ? (w - 16 * dp) / 2 : w;
        float f = Math.min(17 * dp, rh * .62f), z = Math.min(25 * dp, rh - 3 * dp), most = 0;
        for (int k = 0; k < Review.KINDS; k++) most = Math.max(most, width(t("q" + k), f, normal));
        most = Math.min(most, cw - 88 * dp - z);
        for (int k = 0; k < Review.KINDS; k++) {
            float a = l + k / rows * (cw + 16 * dp), m = y + (k % rows + .5f) * rh, x = a + (cw - most - z - 8 * dp) / 2;
            int p = review.total(0, k), q = review.total(1, k);
            text("" + p, a + 20 * dp, m, f, p == 0 ? muted : ink, CENTER, p == 0 ? normal : bold, 0);
            text("" + q, a + cw - 20 * dp, m, f, q == 0 ? muted : ink, CENTER, q == 0 ? normal : bold, 0);
            mark(k, x + z / 2, m, z);
            text(t("q" + k), x + z + 8 * dp, m, f, ink, LEFT, normal, most);
        }
        y += rows * rh + 10 * dp;
        button(l, y, r, y + bh, t("next"), null, CLOSE, 0, true);
    }

    protected boolean goBack() {
        if (screen != REPLAY || sheet != NONE) return super.goBack();
        show(PAST);
        return true;
    }

    protected void extras() {
        if (screen != REPLAY || game == null) return;
        slot(1, 5, turnIcon, true, false, FLIP, 0);
        slot(2, 5, before, view > 0, false, PREV, 0);
        slot(3, 5, after, view < game.b.n, false, NEXT, 0);
        slot(4, 5, bars, review != null && !judging, false, SHEET, REPORT);
    }

    // --- günün oyunu ---

    private void dayGame() {
        if (daily == null) daily = Game.load(store.load(DAYSLOT));
        if (daily == null || !daily.day.equals(today(0)) || daily.over()) {
            if (scenes == null) scenes = new String(asset("gunluk.bin")).split("\n");
            String s = scenes[dayNumber(today(0)) % scenes.length];
            daily = new Game(DAYLEVEL, new Board(s).turn, 0, 0, s);
            daily.day = today(0);
        }
        enter(daily, false);
        if (daily.b.n == 0) say(t("winThis"), 2.4f);
    }

    // --- yerleşim ---

    private void arrange() {
        float w = x1 - x0, h = y1 - y0, pad = 7 * dp;
        wide = side || w > h * 1.05f;
        panel = wide ? Math.max(176 * dp, Math.min(330 * dp, w * .32f)) : 0;
        float top = wide ? 0 : 50 * dp, low = wide ? 0 : (quiz ? 128 : replay ? 50 + 48 + 50 : 50 + 48) * dp;
        u = Math.min((w - panel - 2 * pad - 2 * dp) / 8, (h - top - low - 2 * pad - 4 * dp) / 8);
        u = Math.min(u, 104 * dp);
        bl = Math.round(x0 + (w - panel - 8 * u) / 2);
        float spare = h - top - low - 8 * u - 2 * pad;
        // Yer kalırsa altına üstünlük çizgisi sığar
        if (replay && !wide && spare > 46 * dp) spare -= Math.min(90 * dp, spare);
        bt = Math.round(y0 + top + pad + spare / 2);
        // Geniş ekranda tahta ile yan sütun birlikte ortalanır
        if (wide) bl = Math.round(Math.max(x0 + pad, x0 + (w - 8 * u - panel - 18 * dp) / 2));
    }

    private float sx(int s) {
        int f = s & 7;
        return bl + ((flip ? 7 - f : f) + .5f) * u;
    }

    private float sy(int s) {
        int r = s >> 4;
        return bt + ((flip ? r : 7 - r) + .5f) * u;
    }

    private int find(float x, float y) {
        int c = (int) Math.floor((x - bl) / u), r = (int) Math.floor((y - bt) / u);
        if (c < 0 || c > 7 || r < 0 || r > 7) return -1;
        return flip ? r * 16 + 7 - c : (7 - r) * 16 + c;
    }

    // --- dokunma ---

    protected boolean silent(int id) {
        return super.silent(id) || id == POINT || id == UNDO || id == HINT || id == PROMOTE || id == PREV || id == NEXT || id == MOVE;
    }

    private boolean inGame() {
        return screen == GAME && sheet == NONE && game != null;
    }

    private boolean replaying() {
        return screen == REPLAY && sheet == NONE && game != null;
    }

    private boolean own(int s) {
        int p = game.b.sq[s];
        return p != 0 && p >> 3 == game.b.turn;
    }

    private int way(int from, int to) {
        for (int i = 0; i < legal.length; i++) if (Board.from(legal[i]) == from && Board.to(legal[i]) == to) return legal[i];
        return 0;
    }

    private void commit(int from, int to, boolean dropped) {
        int m = way(from, to);
        if (Board.promo(m) > 0) {
            askFrom = from;
            askTo = to;
            sel = -1;
            invalidate();
        } else if (quiz) answer(m, dropped);
        else play(m, dropped);
    }

    /** Terfi seçimi: karenin altına (ya da üstüne) dizilen dört taş. */
    private float askY(int i) {
        float y = sy(askTo);
        return y + (y < bt + 4 * u ? i : -i) * u;
    }

    private void promote(int i) {
        int from = askFrom, k = new int[] {Board.QUEEN, Board.KNIGHT, Board.ROOK, Board.BISHOP}[i];
        askFrom = -1;
        for (int j = 0; j < legal.length; j++) if (Board.from(legal[j]) == from && Board.to(legal[j]) == askTo && Board.promo(legal[j]) == k) {
            if (quiz) answer(legal[j], false);
            else play(legal[j], false);
            return;
        }
    }

    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getAction() & 255;
        float x = e.getX(), y = e.getY();
        if (rolling) {
            // Hamle şeridi parmakla kayar
            if (a == MotionEvent.ACTION_MOVE) {
                float now = wide ? y : x;
                if (Math.abs(now - (wide ? downY : downX)) > 8 * dp) dragging = true;
                if (dragging) strip0 = Math.max(0, Math.min(stripMax, strip0 + lastX - now));
                lastX = now;
                invalidate();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (!dragging && a == MotionEvent.ACTION_UP && (inGame() || replaying())) {
                    int i = moveAt(x, y);
                    if (i > 0) seek(i);
                }
                rolling = dragging = false;
            }
            return true;
        }
        if (!holding) {
            if (a == MotionEvent.ACTION_DOWN && replaying() && review != null && x >= gl && x < gr && y >= gt && y < gb) {
                feel.wake();
                seek(Math.round((x - gl - 6 * dp) / (gr - gl - 12 * dp) * game.b.n));
                return true;
            }
            if (a == MotionEvent.ACTION_DOWN && (inGame() || replaying())) {
                if (find(x, y) >= 0) {
                    if (replay) {
                        // Tahtanın sağına dokununca sonraki, soluna dokununca önceki hamle
                        feel.wake();
                        seek(view + (x > bl + 4 * u ? 1 : -1));
                        return true;
                    }
                    feel.wake();
                    keys = false;
                    holding = true;
                    dragging = again = false;
                    downX = atX = x;
                    downY = atY = y;
                    pressBoard(find(x, y));
                    return true;
                }
                if (!quiz && x >= ll && x < lr && y >= lt && y < lb) {
                    feel.wake();
                    rolling = true;
                    dragging = false;
                    downX = x;
                    downY = y;
                    lastX = wide ? y : x;
                    return true;
                }
            }
            return super.onTouchEvent(e);
        }
        if (!inGame()) {
            holding = dragging = false;
            return true;
        }
        atX = x;
        atY = y;
        if (a == MotionEvent.ACTION_MOVE) {
            if (!dragging && sel >= 0 && sel == find(downX, downY) && Math.abs(x - downX) + Math.abs(y - downY) > 9 * dp && free()) dragging = true;
            if (dragging) invalidate();
        } else if (a == MotionEvent.ACTION_UP) {
            holding = false;
            if (dragging) {
                dragging = false;
                int s = find(x, y);
                if (sel >= 0 && s >= 0 && s != sel && free()) {
                    if (way(sel, s) != 0) commit(sel, s, true);
                    else feel.play(Feel.NOTE);
                }
            } else release(find(downX, downY));
            invalidate();
        } else if (a == MotionEvent.ACTION_CANCEL) {
            holding = dragging = false;
            sel = -1;
            invalidate();
        }
        return true;
    }

    /** Taşa basıldığı an seçilir; kaldırmadan sürüklenebilir. */
    private void pressBoard(int s) {
        if (askFrom >= 0 || !free() || !own(s)) return;
        again = sel == s;
        sel = s;
        invalidate();
    }

    private void release(int s) {
        if (askFrom >= 0) {
            for (int i = 0; i < 4; i++) if ((s & 7) == (askTo & 7) && Math.abs(askY(i) - sy(s)) < .5f * u) {
                promote(i);
                return;
            }
            askFrom = -1;
            return;
        }
        if (view != game.b.n) {
            seek(game.b.n);
            return;
        }
        if (!free()) return;
        if (own(s)) {
            if (again) sel = -1;
            else feel.play(Feel.NOTE);
        } else if (sel >= 0) {
            if (way(sel, s) != 0) commit(sel, s, false);
            else sel = -1;
        }
    }

    protected boolean undoStep() {
        if (sel < 0 && askFrom < 0) return false;
        sel = askFrom = -1;
        invalidate();
        return true;
    }

    protected boolean key(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK) return goBack();
        if (replaying()) {
            if (code == KeyEvent.KEYCODE_COMMA) seek(view - 1);
            else if (code == KeyEvent.KEYCODE_PERIOD) seek(view + 1);
            else if (code == KeyEvent.KEYCODE_F) flip = !flip;
            else return false;
            return true;
        }
        if (!inGame()) return false;
        switch (code) {
            case KeyEvent.KEYCODE_Z: undo(); return true;
            case KeyEvent.KEYCODE_H: hint(); return true;
            case KeyEvent.KEYCODE_COMMA: seek(view - 1); return true;
            case KeyEvent.KEYCODE_PERIOD: seek(view + 1); return true;
            case KeyEvent.KEYCODE_F: flip = !flip; return true;
            case KeyEvent.KEYCODE_N: if (quiz && quizState > 0 && !quizDaily) action(MORE, 0); return true;
            default: return false;
        }
    }

    protected void action(int id, int a) {
        switch (id) {
            case LEVEL:
                level = a;
                store.put("level", a);
                break;
            case SIDE:
                sidePick = a;
                store.put("side", a);
                break;
            case PACE:
                pace = a;
                store.put("pace", a);
                break;
            case START: begin(a == 1 ? Game.FRIEND : level); break;
            case RESUME: enter(saved, false); break;
            case DAY:
                if (a == 0) startQuiz(Puzzles.MIX, true);
                else dayGame();
                break;
            case QUIZ: startQuiz(a, false); break;
            case MORE: startQuiz(quizKind, false); break;
            case SOLVE:
                if (busy || quizState != 0) break;
                miss();
                endHint();
                sel = askFrom = -1;
                solving = true;
                quizTurn();
                break;
            case UNDO: undo(); break;
            case PREV: seek(view - 1); break;
            case NEXT: seek(view + 1); break;
            case MOVE: seek(a); break;
            case HINT: hint(); break;
            case FLIP:
                flip = !flip;
                if (sheet != NONE) closeSheet();
                break;
            case RESIGN:
                sheet = NONE;
                int s = game.level == Game.FRIEND ? game.b.turn : game.me;
                game.end(s ^ 1, Game.RESIGN);
                finished();
                break;
            case AGAIN:
                show(HOME);
                open(NEW);
                break;
            case LOOK:
                sheet = NONE;
                party = 9;
                restartClock();
                break;
            case POINT:
                pressBoard(a);
                release(a);
                break;
            case PROMOTE: promote(a); break;
            case OPEN: openPast(a, false); break;
            case JUDGE:
                if (screen == GAME) openPast(0, true);
                else judge();
                break;
        }
        invalidate();
    }

    // --- çizim ---

    protected void drawScreen(int s) {
        if (s == HOME) home();
        else if (s == GAME) table();
        else if (s == STATS) stats();
        else if (s == PAST) history();
        else if (s == REPLAY) {
            unmirror();
            table();
        }
        else how();
    }

    private static final String MINI = "r.bk.." + ".p..pp" + "..N.P." + "PPQ..K";

    /** Ana ekran ve mağazadaki küçük tahta. */
    private void mini(float l, float t, float z, int cols, int rows, int board, int set) {
        look.board(canvas, board, l, t, z, cols, rows, 0, z * .14f);
        for (int r = 0; r < rows; r++) for (int c = 0; c < 6; c++) {
            // Üç satırlık örnekte ikinci satır atlanır
            char m = MINI.charAt((rows == 3 && r > 0 ? r + 1 : r) * 6 + c);
            if (m != '.') look.man(canvas, set, ".PNBRQK..pnbrqk".indexOf(m), l + (c + (cols - 6) / 2 + .5f) * z, t + (r + .5f) * z, z * .96f, 255);
        }
    }

    private void home() {
        float w = x1 - x0, h = y1 - y0;
        boolean wide = w > h * 1.05f;
        float cw = Math.min(420 * dp, (wide ? w / 2 : w) - 40 * dp);
        float mid = wide ? x0 + w * .75f : x0 + w / 2, l = mid - cw / 2, r = mid + cw / 2;
        boolean res = resumable();
        int n = res ? 5 : 4;
        float bh = Math.min(Math.min(58 * dp, h * (wide ? .14f : .085f) + 10 * dp), (h - 14 * dp) / n - 10 * dp), step = bh + 10 * dp;
        float top = y1 - (wide ? Math.max(12 * dp, (h - step * n) / 2) : 20 * dp) - step * n + 10 * dp;
        float ax = wide ? x0 + w * .27f : mid, ah = wide ? h : top - y0, k = Math.min(Math.min(58 * dp, ah / 6.1f), (wide ? w / 2 : w) / 7f);
        float ay = y0 + (ah - k * 5.3f) / 2;
        canvas.save();
        if (rtl) canvas.scale(-1, 1, ax, 0);
        mini(ax - k * 3, ay, k, 6, 4, worn[BOARD], worn[MAN]);
        canvas.restore();
        text(t("name"), ax, ay + k * 4.85f, Math.min(50 * dp, k * .95f), ink, CENTER, named(t("name")), wide ? w / 2 - 40 * dp : cw);
        float y = top;
        button(l, y, r, y + bh, t("play"), null, SHEET, NEW, true);
        y += step;
        if (res) {
            button(l, y, r, y + bh, t("resume"), saved.level == Game.FRIEND ? t("two") : bot(saved.level), RESUME, 0, false);
            y += step;
        }
        button(l, y, r, y + bh, t("puzzles"), "" + rating(), SHEET, PUZZLES, false);
        y += step;
        button(l, y, r, y + bh, t("daily"), (solved(0) ? 1 : 0) + (solved(1) ? 1 : 0) + "/2", SHEET, DAILY, false);
        y += step;
        button(l, y, r, y + bh, t("history"), pasts().size() > 0 ? "" + pasts.size() : "", GO, PAST, false);
    }

    private void paintField() {
        float pad = 7 * dp;
        int w = Math.round(8 * u + 2 * pad);
        String key = w + "." + worn[BOARD] + "." + accent + "." + tile + "." + light;
        if (!key.equals(fieldKey)) {
            fieldKey = key;
            field = Bitmap.createBitmap(w, w, Bitmap.Config.ARGB_8888);
            look.board(new Canvas(field), worn[BOARD], pad, pad, u, 8, 8, 0, pad);
        }
        canvas.drawBitmap(field, bl - pad, bt - pad, null);
    }

    private void fill(int s, int color) {
        float g = worn[BOARD] == 0 ? .022f * u : 0, x = sx(s), y = sy(s);
        box(x - u / 2 + g, y - u / 2 + g, x + u / 2 - g, y + u / 2 - g, worn[BOARD] == 0 ? .12f * u : 0, color);
    }

    private void table() {
        if (game == null) return;
        arrange();
        paintField();
        Board b = shownBoard();
        int[] tone = look.tones(worn[BOARD]);
        // Son hamle ve seçili kare
        if (view > 0) {
            int m = game.b.moves[view - 1];
            int k = quality(), tint = (k < 0 ? SEEN : TONE[k]) & 0xFFFFFF;
            fill(Board.from(m), 0x80000000 | tint);
            fill(Board.to(m), 0xA0000000 | tint);
            if (set[BLIND] > 0) for (int i = 0; i < 2; i++) {
                int s = i == 0 ? Board.from(m) : Board.to(m);
                frame(sx(s) - .48f * u, sy(s) - .48f * u, sx(s) + .48f * u, sy(s) + .48f * u, .1f * u, .05f * u, 0xFF1B1B1D);
            }
        }
        if (sel >= 0) fill(sel, 0xC0000000 | SEEN & 0xFFFFFF);
        if (b.check()) {
            int k = b.king[b.turn];
            fill(k, 0xD0000000 | RED & 0xFFFFFF);
            if (set[BLIND] > 0) frame(sx(k) - .46f * u, sy(k) - .46f * u, sx(k) + .46f * u, sy(k) + .46f * u, .1f * u, .07f * u, 0xFFFFFFFF);
        }
        if (set[COORDS] == 1) for (int i = 0; i < 8; i++) {
            int f = flip ? 7 - i : i, r = flip ? i : 7 - i;
            text("" + (char) ('a' + f), bl + (i + 1) * u - .07f * u, bt + 7.87f * u, .2f * u, letter(tone[i + 7 & 1]), RIGHT, plain, 0);
            text("" + (r + 1), bl + .07f * u, bt + (i + .15f) * u, .2f * u, letter(tone[i & 1]), LEFT, plain, 0);
        }
        if (hint != 0) fill(Board.from(hint), 0xB0000000 | accent & 0xFFFFFF);
        fly = run(fly, .17f);
        men(b);
        if (hintLevel == 2) arrow(Board.from(hint), Board.to(hint), accent);
        if (sel >= 0 && free() && set[LIT] == 1) ways();
        if (quality() >= 0) {
            int k = quality(), s = Board.to(game.b.moves[view - 1]), m = review.best[view - 1];
            if (k >= Review.INACCURACY) arrow(Board.from(m), Board.to(m), TONE[Review.BEST]);
            float z = .42f * u;
            // Köşeye konan işaret tahtadan taşmasın
            mark(k, Math.min(sx(s) + .4f * u, bl + 8 * u - z * .42f), Math.max(sy(s) - .4f * u, bt + z * .42f), z);
        }
        if (markAt >= 0) badge(sx(markAt) + .36f * u, sy(markAt) - .36f * u, .23f * u, markGood);
        if (dragging && sel >= 0 && !rolling) {
            int s = find(atX, atY);
            if (s >= 0 && way(sel, s) != 0) frame(sx(s) - .47f * u, sy(s) - .47f * u, sx(s) + .47f * u, sy(s) + .47f * u, .1f * u, .06f * u, 0xFFFFFFFF);
            look.man(canvas, worn[MAN], game.b.sq[sel], atX, atY - .45f * u, 1.35f * u, 255);
        }
        if (party < 1.5f) {
            party += dt;
            more();
            if (!quiz && game.winner >= 0 && game.winner != 2 && game.human(game.winner)) celebrate(party);
        }
        if (askFrom >= 0) ask();
        if (quiz) quizRows();
        else rows(b);
        if (noted < noteFor) notice();
        // Klavye ve trackball odağı; dokunma bunları kullanmaz
        if (askFrom >= 0) for (int i = 0; i < 4; i++) hit(sx(askTo) - u / 2, askY(i) - u / 2, sx(askTo) + u / 2, askY(i) + u / 2, PROMOTE, i, false);
        else if (free()) for (int i = 0; i < legal.length; i++) {
            int s = sel < 0 ? Board.from(legal[i]) : Board.to(legal[i]);
            if (sel >= 0 && Board.from(legal[i]) != sel || sel < 0 && i > 0 && Board.from(legal[i - 1]) == s) continue;
            hit(sx(s) - u / 2, sy(s) - u / 2, sx(s) + u / 2, sy(s) + u / 2, POINT, s, false);
        }
    }

    /** Karenin üstünde okunan harf rengi. */
    private static int letter(int c) {
        return Look.dark(c) ? mix(c, 0xFFFFFFFF, .6f) : mix(c, 0xFF000000, .5f);
    }

    private void men(Board b) {
        int set = worn[MAN], skip = -1, skip2 = -1, m = slideMove;
        float d = .98f * u, e = ease(fly);
        if (fly < 1) {
            int a = slideBack ? Board.to(m) : Board.from(m), z = slideBack ? Board.from(m) : Board.to(m);
            skip = z;
            if (!slideBack && slideGone != 0) look.man(canvas, set, slideGone, sx(z), sy(z), d, 255);
            if ((m & Board.CASTLE) != 0) {
                int t = Board.to(m), r = t > Board.from(m) ? t + 1 : t - 2, q = t > Board.from(m) ? t - 1 : t + 1;
                int ra = slideBack ? q : r, rz = slideBack ? r : q;
                skip2 = rz;
                look.man(canvas, set, b.sq[rz], sx(ra) + (sx(rz) - sx(ra)) * e, sy(ra) + (sy(rz) - sy(ra)) * e, d, 255);
            }
        }
        boolean fell = !quiz && game.over() && game.winner != 2 && view == game.b.n && game.why != Game.TIME;
        int lost = fell ? b.king[game.winner ^ 1] : -1;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0 || b.sq[s] == 0 || s == skip || s == skip2) continue;
            if (s == lost) {
                // Yenilen şah karesinin ortasında yan yatar
                fallen = run(fallen, .5f);
                canvas.save();
                canvas.rotate((sx(s) > bl + 4 * u ? -90 : 90) * ease(fallen), sx(s), sy(s));
                look.man(canvas, set, b.sq[s], sx(s), sy(s), d, 255);
                canvas.restore();
            } else look.man(canvas, set, b.sq[s], sx(s), sy(s), d, dragging && s == sel ? 80 : 255);
        }
        if (skip >= 0) {
            int a = slideBack ? Board.to(m) : Board.from(m);
            look.man(canvas, set, b.sq[skip], sx(a) + (sx(skip) - sx(a)) * e, sy(a) + (sy(skip) - sy(a)) * e, d, 255);
        }
    }

    /** Gidilebilecek kareler: boşta nokta, alınacak taşta halka. */
    private void ways() {
        for (int i = 0; i < legal.length; i++) {
            int m = legal[i], t = Board.to(m);
            if (Board.from(m) != sel || Board.promo(m) > 1 && Board.promo(m) != Board.QUEEN) continue;
            if (game.b.sq[t] != 0 || (m & Board.EP) != 0) {
                paint.setStyle(android.graphics.Paint.Style.STROKE);
                paint.setStrokeWidth(.085f * u);
                paint.setColor(0x70000000);
                canvas.drawCircle(sx(t), sy(t), .44f * u, paint);
                paint.setStyle(android.graphics.Paint.Style.FILL);
            } else {
                paint.setColor(0x60000000);
                canvas.drawCircle(sx(t), sy(t), .16f * u, paint);
            }
        }
    }

    private void badge(float x, float y, float r, boolean good) {
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(x, y, r * 1.12f, paint);
        paint.setColor(good ? GREEN : RED);
        canvas.drawCircle(x, y, r, paint);
        icon(good ? check : cross, x, y, r * 1.4f, 0xFFFFFFFF);
    }

    /** İpucu oku. */
    private void arrow(int a, int z, int color) {
        float x = sx(a), y = sy(a), dx = sx(z) - x, dy = sy(z) - y, n = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= n;
        dy /= n;
        float ex = sx(z) - dx * .1f * u, ey = sy(z) - dy * .1f * u, hx = ex - dx * .42f * u, hy = ey - dy * .42f * u, w = .1f * u, q = .26f * u;
        Path p = new Path();
        p.moveTo(x + dx * .3f * u - dy * w, y + dy * .3f * u + dx * w);
        p.lineTo(hx - dy * w, hy + dx * w);
        p.lineTo(hx - dy * q, hy + dx * q);
        p.lineTo(ex, ey);
        p.lineTo(hx + dy * q, hy - dx * q);
        p.lineTo(hx + dy * w, hy - dx * w);
        p.lineTo(x + dx * .3f * u + dy * w, y + dy * .3f * u - dx * w);
        p.close();
        paint.setColor(0xD0000000 | mix(color, 0xFF000000, .12f) & 0xFFFFFF);
        canvas.drawPath(p, paint);
    }

    private void ask() {
        paint.setColor(0x90000000);
        canvas.drawRect(bl, bt, bl + 8 * u, bt + 8 * u, paint);
        float x = sx(askTo), a = Math.min(askY(0), askY(3)) - u / 2;
        box(x - u / 2, a, x + u / 2, a + 4 * u, .14f * u, 0xFFF4F4F6);
        int[] k = {Board.QUEEN, Board.KNIGHT, Board.ROOK, Board.BISHOP};
        for (int i = 0; i < 4; i++) look.man(canvas, worn[MAN], k[i] | game.b.turn << 3, x, askY(i), .98f * u, 255);
    }

    private void celebrate(float t) {
        float cx = bl + 4 * u, cy = bt + 4 * u;
        for (int i = 0; i < 20; i++) {
            float k = (t - i % 4 * .09f) / 1.15f;
            if (k <= 0 || k >= 1) continue;
            double a = i * Math.PI / 10 + i % 4 * .25;
            float far = 5 * u * ease(k) * (.55f + .15f * (i % 4));
            look.man(canvas, worn[MAN], Board.PAWN + i % 5 | game.winner << 3, cx + far * (float) Math.cos(a), cy + far * (float) Math.sin(a) + k * k * 1.5f * u, .98f * u, (int) (255 * Math.min(1, (1 - k) * 3)));
        }
    }

    private void notice() {
        noted += dt;
        more();
        float k = Math.min(1, Math.min(noted / .15f, (noteFor - noted) / .2f)), y = bt + 4 * u, x = bl + 4 * u;
        if (k <= 0) return;
        float size = 19 * dp, w = Math.min(7.6f * u, width(note, size, bold) + 36 * dp);
        int a = (int) (240 * k);
        box(x - w / 2, y - size * 1.2f, x + w / 2, y + size * 1.2f, size * 1.2f, 0x1B1B1D | a << 24);
        text(note, x, y, size, 0xFFFFFF | a << 24, CENTER, bold, w - 28 * dp);
    }

    // --- tahtanın çevresi ---

    private void rows(Board b) {
        int low = flip ? 1 : 0;
        if (wide) {
            float l = bl + 8 * u + 7 * dp + 14 * dp, r = Math.min(x1 - 10 * dp, l + panel - 20 * dp), top = bt - 7 * dp, end = bt + 8 * u + 7 * dp;
            mirror((l + r) / 2);
            row(b, low ^ 1, l, top + 25 * dp, r);
            row(b, low, l, end - 25 * dp, r);
            unmirror();
            if (replay) {
                float room = end - top - 112 * dp, g = room > 210 * dp ? 70 * dp : 0;
                mirror((l + r) / 2);
                verdict(l, top + 56 * dp, r, top + 104 * dp);
                unmirror();
                moves(l, top + 110 * dp, r, end - 56 * dp - (g > 0 ? g + 6 * dp : 0));
                graph(l, end - 56 * dp - g, r, end - 56 * dp);
            } else moves(l, top + 56 * dp, r, end - 56 * dp);
            return;
        }
        float l = Math.max(x0 + 10 * dp, bl), r = x0 + x1 - l;
        mirror((l + r) / 2);
        row(b, low ^ 1, l, bt - 7 * dp - 25 * dp, r);
        row(b, low, l, bt + 8 * u + 7 * dp + 25 * dp, r);
        unmirror();
        float y = bt + 8 * u + 7 * dp + 52 * dp;
        if (replay) {
            mirror((l + r) / 2);
            verdict(l, y, r, y + 44 * dp);
            unmirror();
            y += 50 * dp;
        }
        moves(l, y, r, y + 40 * dp);
        if (replay) graph(l, y + 46 * dp, r, Math.min(y + 124 * dp, y1 - 6 * dp));
    }

    /** Oyuncu: şahı, adı, aldığı taşlar, saati. */
    private void row(Board b, int s, float l, float y, float r) {
        boolean on = !game.over() && game.b.turn == s;
        // Dar sütunda saat ile ad sığsın diye şah çizilmez
        boolean timed = game.base > 0 && !replay, slim = timed && r - l < 200 * dp;
        float right = r, x = l + (slim ? 2 : 45) * dp;
        if (!slim) {
            box(l, y - 18 * dp, l + 36 * dp, y + 18 * dp, 10 * dp, on ? accent : plate());
            look.man(canvas, worn[MAN], Board.KING | s << 3, l + 18 * dp, y, 31 * dp, 255);
        }
        if (timed) {
            long ms = game.left[s];
            float w = (slim ? 70 : 84) * dp;
            boolean hurry = ms < SHORT;
            box(r - w, y - 18 * dp, r, y + 18 * dp, 10 * dp, on ? hurry ? RED : accent : tile);
            float size = (slim ? 18 : 21) * dp;
            if (hurry) {
                // Rakamların eni farklı; yazı ortalanmaz ki akarken titremesin
                float half = width(ms < 10000 ? "0.0" : "00.0", size, bold) / 2;
                text(ms / 1000 + "." + ms / 100 % 10, r - w / 2 - half, y, size, on ? 0xFFFFFFFF : light ? RED : 0xFFFF6B70, LEFT, bold, 0);
            } else text(clock(ms), r - w / 2, y, size, on ? onAccent : muted, CENTER, bold, w - 10 * dp);
            right -= w + 8 * dp;
        } else if (on && thinking && !game.human(s)) {
            for (int i = 0; i < 3; i++) {
                paint.setColor(muted);
                canvas.drawCircle(r - (26 - 10 * i) * dp, y, 3 * dp, paint);
            }
            right -= 40 * dp;
        }
        if (replay && review != null && review.done()) right -= text(review.accuracy(s) + "%", r, y, 20 * dp, mine, RIGHT, bold, 0) + 10 * dp;
        else if (replay && game.winner == s) {
            icon(check, r - 14 * dp, y, 24 * dp, GREEN);
            right -= 34 * dp;
        }
        int[] now = new int[16];
        for (int i = 0; i < 120; i++) if ((i & 0x88) == 0) now[b.sq[i]]++;
        int o = (s ^ 1) << 3, total = 0;
        // Terfi eden piyon alınmış sayılmaz
        for (int k = 2; k < 6; k++) now[1 | o] += Math.max(0, now[k | o] - first[k | o]);
        for (int k = 1; k < 6; k++) total += Math.max(0, first[k | o] - now[k | o]);
        String name = player(s);
        if (!slim && game.level != Game.FRIEND && s != game.me) name = bot(game.level);
        if (!replay && game.level != Game.FRIEND && s == game.me && game.day.length() == 0) name += " (" + store.num("elo", 0) + ")";
        text(name, x, total > 0 ? y - 9 * dp : y, 17 * dp, ink, LEFT, on ? bold : normal, right - x);
        if (total == 0) return;
        float step = Math.min(11 * dp, (right - x - 30 * dp) / total);
        if (!light && s == 0) box(x - 2 * dp, y + 1 * dp, x + step * (total - 1) + 16 * dp, y + 19 * dp, 6 * dp, plate());
        for (int k = 1; k < 6; k++) for (int i = first[k | o] - now[k | o]; i > 0; i--, x += step) look.man(canvas, worn[MAN], k | o, x + 7 * dp, y + 10 * dp, 17 * dp, 255);
        int lead = Game.ahead(b, s);
        if (lead > 0) text("+" + lead, x + 9 * dp, y + 10 * dp, 13 * dp, muted, LEFT, normal, 0);
    }

    /** Siyah taşın koyu temada da seçildiği küçük zemin. */
    private int plate() {
        return light ? tile : 0xFF8D8F99;
    }

    private static final float LINE = 32;
    private int ahead0;

    /** Değerlendirmede hamlenin yanına kalite işareti de sığar. */
    private float cell() {
        return replay && review != null ? 94 : 76;
    }

    /** Hamle listesi: dik ekranda yana, geniş ekranda aşağı kayar. Taşlar harfle değil resmiyle yazılır. */
    private void moves(float l, float t, float r, float b) {
        ll = l;
        lt = t;
        lr = r;
        lb = b;
        if (b - t < 24 * dp) {
            lr = l;
            return;
        }
        Board start = game.b;
        ahead0 = start.n % 2 == start.turn ? 0 : 1;
        int n = start.n, pairs = (n + ahead0 + 1) / 2, number = start.full - (n + ahead0) / 2;
        if (n > 0 || wide) box(l, t, r, b, 12 * dp, tile);
        float num = 30 * dp, cell = wide ? (r - l - num - 12 * dp) / 2 : cell() * dp, pair = num + 2 * cell;
        stripMax = Math.max(0, wide ? pairs * LINE * dp + 8 * dp - (b - t) : pairs * pair + 12 * dp - (r - l));
        strip0 = Math.max(0, Math.min(stripMax, strip0));
        canvas.save();
        canvas.clipRect(l + 2 * dp, t, r - 2 * dp, b);
        for (int i = 0; i < pairs; i++) {
            float x = wide ? l + 6 * dp : l + 6 * dp + i * pair - strip0, y = wide ? t + 4 * dp + (i + .5f) * LINE * dp - strip0 : (t + b) / 2;
            if (x > r || x + pair < l || y > b + 20 * dp || y < t - 20 * dp) continue;
            text(number + i + ".", x + num - 6 * dp, y, 13 * dp, muted, RIGHT, plain, num - 4 * dp);
            for (int j = 0; j < 2; j++) {
                int ply = i * 2 + j - ahead0;
                if (ply < 0 || ply >= n) continue;
                float a = x + num + j * cell;
                boolean on = ply + 1 == view;
                if (on) box(a, y - 15 * dp, a + cell - 3 * dp, y + 15 * dp, 8 * dp, accent);
                san(game.san[ply], j, a + 7 * dp, y, on ? onAccent : ink, cell - (replay && review != null ? 30 : 12) * dp);
                if (replay && review != null && ply < review.n) mark(review.kind[ply], a + cell - 15 * dp, y, 17 * dp);
            }
        }
        canvas.restore();
    }

    private void san(String s, int side, float x, float y, int color, float room) {
        // Koyu temada yazıdaki taşlar hep açık renk
        if (!light) side = 0;
        float size = 17 * dp;
        int k = ".PNBRQK".indexOf(s.charAt(0)), cut = s.indexOf('=');
        if (k > 0) {
            look.man(canvas, worn[MAN], k | side << 3, x + 8 * dp, y, 20 * dp, 255);
            x += 18 * dp;
            room -= 18 * dp;
            s = s.substring(1);
        }
        if (cut < 0) {
            text(s, x, y, size, color, LEFT, plain, room);
            return;
        }
        x += text(s.substring(0, cut), x, y, size * .85f, color, LEFT, plain, room);
        look.man(canvas, worn[MAN], ".PNBRQK".indexOf(s.charAt(cut + 1)) | side << 3, x + 8 * dp, y, 18 * dp, 255);
        text(s.substring(cut + 2), x + 16 * dp, y, size * .85f, color, LEFT, plain, 0);
    }

    private int moveAt(float x, float y) {
        float num = 30 * dp, cell = wide ? (lr - ll - num - 12 * dp) / 2 : cell() * dp, pair = num + 2 * cell;
        float a = x - ll - 6 * dp + (wide ? 0 : strip0);
        int i = wide ? (int) ((y - lt - 4 * dp + strip0) / (LINE * dp)) : (int) (a / pair);
        float in = wide ? a : a - i * pair;
        int ply = i * 2 + (in > num + cell ? 1 : 0) - ahead0;
        return ply < 0 ? 0 : Math.min(game.b.n, ply + 1);
    }

    /** Gösterilen hamle listede görünür kalsın. */
    private void keep() {
        if (lr <= ll) return;
        float pair = wide ? LINE * dp : (30 + 2 * cell()) * dp, room = wide ? lb - lt : lr - ll, at = Math.max(0, view - 1 + ahead0) / 2 * pair;
        if (at < strip0) strip0 = at;
        else if (at + pair + 10 * dp > strip0 + room) strip0 = at + pair + 10 * dp - room;
    }

    private void quizRows() {
        float l, r, top, y;
        String s = "" + rating();
        if (wide) {
            l = bl + 8 * u + 21 * dp;
            r = Math.min(x1 - 10 * dp, l + panel - 20 * dp);
            top = bt + 12 * dp;
            y = top + 44 * dp;
        } else {
            l = Math.max(x0 + 14 * dp, bl);
            r = x0 + x1 - l;
            top = bt - 32 * dp;
            y = bt + 8 * u + 32 * dp;
        }
        mirror((l + r) / 2);
        float w = 0;
        if (!quizDaily) {
            if (gain != 0) w = text((gain > 0 ? "+" : "") + gain, r, top, 17 * dp, gain > 0 ? GREEN : RED, RIGHT, bold, 0) + 8 * dp;
            w += text(s, r - w, top, 20 * dp, ink, RIGHT, bold, 0) + 10 * dp;
        }
        text(t(quizDaily ? "daily" : "puzzles"), l, top, 20 * dp, ink, LEFT, bold, r - l - w);
        int me = game.me, kind = puzzles.kind(quizId);
        box(l, y - 18 * dp, l + 36 * dp, y + 18 * dp, 10 * dp, plate());
        look.man(canvas, worn[MAN], Board.KING | me << 3, l + 18 * dp, y, 31 * dp, 255);
        boolean bad = markAt >= 0 && !markGood;
        String line = quizState == 1 ? t("won") : bad ? t("wrong") : quizState == 0 && quizAt > 1 && !solving ? t("right") : kind == Puzzles.ENDING ? t("find") : aim(kind);
        float cw = 0;
        if (quizState == 1 && wonCoins > 0) {
            cw = text("+" + wonCoins, r, y, 18 * dp, ink, RIGHT, bold, 0) + 28 * dp;
            coin(r - cw + 14 * dp, y, 20 * dp, ORANGE, ON_ORANGE);
        }
        text(line, l + 46 * dp, y, 19 * dp, quizState == 1 ? mix(GREEN, ink, .25f) : bad ? RED : ink, LEFT, bold, r - l - 50 * dp - cw);
        unmirror();
        float t = y + 30 * dp, h = 54 * dp;
        if (wide) t = Math.max(t, Math.min(bt + 8 * u - h, y1 - h - 10 * dp));
        if (quizState > 0) button(l, t, r, t + h, t(quizDaily ? "home" : "next"), null, quizDaily ? GO : MORE, HOME, true);
        else if (missed && !solving) button(l, t, r, t + h, t("solution"), null, SOLVE, 0, false);
    }

    protected void tools() {
        boolean on = game != null;
        slot(1, 6, undo, canUndo(), false, UNDO, 0);
        slot(2, 6, back, on && view > 0, false, PREV, 0);
        slot(3, 6, ahead, on && view < game.b.n, false, NEXT, 0);
        slot(4, 6, bulb, free(), hint != 0, HINT, 0);
        slot(5, 6, dots, true, false, SHEET, MENU);
    }

    // --- paneller ---

    private boolean tight(float full) {
        return full < 400 * dp;
    }

    private boolean canResign() {
        return !quiz && !game.over() && game.b.n > 0;
    }

    private int menuRows() {
        return quiz ? 3 : canResign() ? 5 : 4;
    }

    protected float sheetHeight(float full) {
        switch (sheet) {
            case NEW: return Math.min(full, (tight(full) ? 276 : 400) * dp);
            case MENU: return 44 * dp + rows(menuRows(), full - 44 * dp);
            case DAILY: return 44 * dp + rows(2, full - 44 * dp);
            case PUZZLES: return 44 * dp + rows(4, full - 44 * dp);
            case REPORT: return Math.min(full, (tight(full) ? 300 : 530) * dp);
            default: {
                float extra = (168 + 26 * bits(wonBadges)) * dp;
                return extra + rows(tight(full) ? 2 : 3, full - extra);
            }
        }
    }

    protected void drawSheet(float l, float y, float r, float h) {
        float full = y1 - y0 - 60 * dp, c = (l + r) / 2;
        if (sheet == NEW) {
            fresh(l, y, r, h, tight(full));
            return;
        }
        if (sheet == REPORT) {
            report(l, y, r, h, tight(full));
            return;
        }
        if (sheet == WON) {
            boolean tight = tight(full);
            float extra = (168 + 26 * bits(wonBadges)) * dp, bh = row(tight ? 2 : 3, full - extra);
            text(game.winner == 2 ? t("draw") : t("winner", player(game.winner), ""), c, y + 18 * dp, 28 * dp, ink, CENTER, bold, r - l);
            text(t("why" + game.why), c, y + 48 * dp, 16 * dp, muted, CENTER, normal, r - l);
            String n = "" + (game.b.n + 1) / 2;
            if (game.day.length() > 0) figures(new String[] {n, "" + streak(), "+" + wonCoins}, new String[] {t("moves"), t("streak"), t("coins")}, 2, 1, l, y + 88 * dp, r);
            else if (rated()) figures(new String[] {n, "" + store.num("elo", 0), "+" + wonCoins}, new String[] {t("moves"), "Elo " + (eloGain < 0 ? "" : "+") + eloGain, t("coins")}, 2, 1, l, y + 88 * dp, r);
            else figures(new String[] {n, "+" + wonCoins}, new String[] {t("moves"), t("coins")}, 1, -1, l, y + 88 * dp, r);
            float yy = y + 148 * dp;
            for (int i = 0; i < BADGES; i++) if ((wonBadges >> i & 1) != 0) {
                text(t("badgeWon", badge(i), ""), c, yy, 16 * dp, mine, CENTER, normal, r - l);
                yy += 26 * dp;
            }
            y += extra;
            // Yatık telefonda ilk iki düğme yan yana
            float e = tight ? c - 5 * dp : r;
            if (game.day.length() > 0) {
                if (solved(1)) button(l, y, e, y + bh, t("home"), null, GO, HOME, true);
                else button(l, y, e, y + bh, t("restart"), null, DAY, 1, true);
            } else button(l, y, e, y + bh, t("again"), null, AGAIN, 0, true);
            if (!tight) y += bh + 10 * dp;
            button(tight ? c + 5 * dp : l, y, r, y + bh, t("review"), null, JUDGE, 0, false);
            y += bh + 10 * dp;
            button(l, y, c - 5 * dp, y + bh, t("moves"), null, LOOK, 0, false);
            button(c + 5 * dp, y, r, y + bh, t("home"), null, GO, HOME, false);
            return;
        }
        if (sheet == PUZZLES) {
            float w = text("" + rating(), r - 4 * dp, y + 14 * dp, 20 * dp, mine, RIGHT, bold, 0);
            text(t("rating"), r - w - 12 * dp, y + 14 * dp, 14 * dp, muted, RIGHT, normal, (r - l) * .4f);
            text(t("puzzles"), l + 4 * dp, y + 14 * dp, 20 * dp, ink, LEFT, bold, (r - l) * .42f);
            y += 44 * dp;
            float bh = row(4, full - 44 * dp);
            button(l, y, r, y + bh, t("mixed"), null, QUIZ, Puzzles.MIX, true);
            for (int i = 0; i < 6; i++) {
                float a = i % 2 == 0 ? l : c + 5 * dp, t = y + (i / 2 + 1) * (bh + 10 * dp);
                button(a, t, i % 2 == 0 ? c - 5 * dp : r, t + bh, aim(KINDS[i]), null, QUIZ, KINDS[i], false);
            }
            return;
        }
        heading(t(sheet == MENU ? "menu" : "daily"), l, y, r);
        y += 44 * dp;
        if (sheet == DAILY) {
            float bh = row(2, full - 44 * dp);
            for (int i = 0; i < 2; i++, y += bh + 10 * dp) {
                boolean done = solved(i);
                button(l, y, r, y + bh, t(i == 0 ? "daily" : "dayGame"), "", done ? SWALLOW : DAY, i, false);
                if (done) icon(check, r - 28 * dp, y + bh / 2, 24 * dp, mine);
            }
            return;
        }
        float bh = row(menuRows(), full - 44 * dp), step = bh + 10 * dp;
        if (!quiz) {
            button(l, y, r, y + bh, t("again"), "", AGAIN, 0, false);
            y += step;
        }
        button(l, y, r, y + bh, t("flip"), "", FLIP, 0, false);
        y += step;
        if (canResign()) {
            button(l, y, r, y + bh, t("why6"), "", RESIGN, 0, false);
            y += step;
        }
        button(l, y, r, y + bh, t("how"), "", GO, HOW, false);
        y += step;
        if (quiz) button(l, y, r, y + bh, t("home"), "", GO, HOME, false);
        else button(l, y, r, y + bh, t("delete"), "", SHEET, SURE, false);
    }

    /** Yeni oyun: bilgisayarın seviyesi, renk, süre. */
    private void fresh(float l, float y, float r, float h, boolean tight) {
        float z = dp * Math.min(1, h / ((tight ? 276 : 400) * dp)), g = 6 * z, ch = (tight ? 46 : 50) * z;
        text(t("again"), l + 4 * z, y + 14 * z, 20 * z, ink, LEFT, bold, r - l);
        y += 38 * z;
        if (!tight) {
            text(t("computer"), l + 4 * z, y + 8 * z, 15 * z, muted, LEFT, normal, r - l);
            text("Elo", r - 4 * z, y + 8 * z, 15 * z, muted, RIGHT, normal, 0);
            y += 24 * z;
        }
        float w = (r - l + g) / 8;
        for (int i = 0; i < 8; i++) {
            chip(l + i * w, y, l + (i + 1) * w - g, y + ch, i + 1 == level, LEVEL, i + 1);
            float c = l + (i + .5f) * w - g / 2;
            boolean on = i + 1 == level;
            text("" + (i + 1), c, y + ch * .36f, 19 * z, on ? onAccent : ink, CENTER, on ? bold : normal, 0);
            text("" + Brain.ELO[i + 1], c, y + ch * .76f, 12 * z, on ? onAccent : muted, CENTER, normal, w - g - 2 * z);
        }
        y += ch + 10 * z;
        w = (r - l + g) / 3;
        for (int i = 0; i < 3; i++) {
            float a = l + i * w, c = a + (w - g) / 2, d = ch * .82f;
            chip(a, y, a + w - g, y + ch, i == sidePick, SIDE, i);
            if (i == 1) {
                // Rastgele: yarısı beyaz, yarısı siyah şah
                for (int k = 0; k < 2; k++) {
                    canvas.save();
                    canvas.clipRect(k == 0 ? c - d : c, y, k == 0 ? c : c + d, y + ch);
                    look.man(canvas, worn[MAN], Board.KING | k << 3, c, y + ch / 2, d, 255);
                    canvas.restore();
                }
            } else look.man(canvas, worn[MAN], Board.KING | i / 2 << 3, c, y + ch / 2, d, 255);
        }
        y += ch + 10 * z;
        if (!tight) {
            text(t("time"), l + 4 * z, y + 8 * z, 15 * z, muted, LEFT, normal, r - l);
            y += 24 * z;
        }
        w = (r - l + g) / BASE.length;
        for (int i = 0; i < BASE.length; i++) {
            float a = l + i * w, c = a + (w - g) / 2;
            boolean on = i == pace;
            chip(a, y, a + w - g, y + ch, on, PACE, i);
            if (i == 0) icon(endless, c, y + ch / 2, 26 * z, on ? onAccent : ink);
            else text(BASE[i] / 60 + (INC[i] > 0 ? "+" + INC[i] : ""), c, y + ch / 2, 17 * z, on ? onAccent : ink, CENTER, on ? bold : normal, w - g - 4 * z);
        }
        y += ch + 14 * z;
        float bh = 54 * z, c = (l + r) / 2;
        if (tight) {
            button(l, y, c - 5 * z, y + bh, t("play"), null, START, 0, true);
            button(c + 5 * z, y, r, y + bh, t("two"), null, START, 1, false);
        } else {
            button(l, y, r, y + bh, t("play"), null, START, 0, true);
            button(l, y + bh + 10 * z, r, y + 2 * bh + 10 * z, t("two"), null, START, 1, false);
        }
    }

    private void chip(float l, float t, float r, float b, boolean on, int id, int arg) {
        box(l, t, r, b, 12 * dp, on ? accent : pressed(id, arg) ? mix(tile, ink, .1f) : tile);
        hit(l - 2 * dp, t - 3 * dp, r + 2 * dp, b + 3 * dp, id, arg, false);
    }

    // --- sayfalar ---

    private void stats() {
        float l = column(520f), rr = x0 + x1 - l, y = page(60 * dp), w = rr - l;
        int played = 0, won = 0;
        for (int i = 1; i <= Brain.LEVELS; i++) {
            played += store.num("s" + i, 0);
            won += store.num("w" + i, 0);
        }
        box(l, y, rr, y + 64 * dp, 16 * dp, tile);
        float ew = text("" + store.num("elo", 0), rr - 18 * dp, y + 32 * dp, 30 * dp, mine, RIGHT, bold, 0);
        text("Elo", l + 18 * dp, y + 32 * dp, 20 * dp, ink, LEFT, bold, w - ew - 50 * dp);
        y += 74 * dp;
        box(l, y, rr, y + 84 * dp, 16 * dp, tile);
        figures(new String[] {"" + played, (played == 0 ? 0 : won * 100 / played) + "%", "" + store.num("series", 0), "" + store.num("longest", 0)}, new String[] {t("games"), t("rate"), t("series"), t("longest")}, -1, -1, l, y + 32 * dp, rr);
        y += 94 * dp;
        box(l, y, rr, y + 84 * dp, 16 * dp, tile);
        figures(new String[] {"" + rating(), "" + store.num("solved", 0), "" + streak(), "" + store.num("coins", 0)}, new String[] {t("rating"), t("puzzles"), t("streak"), t("coins")}, 3, 0, l, y + 32 * dp, rr);
        y += 96 * dp;
        float rh = 42 * dp;
        box(l, y, rr, y + rh * (Brain.LEVELS + 1), 16 * dp, tile);
        float[] col = {l + w * .56f, l + w * .78f, rr - 14 * dp};
        String[] top = {t("games"), t("wins"), t("draw")}, keys = {"s", "w", "d"};
        for (int i = 0; i < 3; i++) text(top[i], col[i], y + rh / 2, 13 * dp, muted, RIGHT, normal, w * .2f);
        for (int k = 1; k <= Brain.LEVELS; k++) {
            float m = y + rh * (k + .5f);
            rule(l, y + rh * k, rr);
            text(bot(k), l + 16 * dp, m, 17 * dp, ink, LEFT, normal, w * .38f);
            for (int i = 0; i < 3; i++) text("" + store.num(keys[i] + k, 0), col[i], m, 17 * dp, ink, RIGHT, normal, 0);
        }
        y += rh * (Brain.LEVELS + 1) + 24 * dp;
        int have = store.num("badges", 0);
        text(t("badges"), l + 4 * dp, y, 20 * dp, ink, LEFT, bold, 0);
        text(bits(have) + "/" + BADGES, rr - 4 * dp, y, 15 * dp, muted, RIGHT, normal, 0);
        y += 20 * dp;
        box(l, y, rr, y + 46 * dp * BADGES, 16 * dp, tile);
        for (int i = 0; i < BADGES; i++, y += 46 * dp) {
            boolean got = (have >> i & 1) != 0;
            float m = y + 23 * dp;
            box(l + 14 * dp, m - 13 * dp, l + 40 * dp, m + 13 * dp, 8 * dp, got ? accent : mix(tile, line, .7f));
            if (got) icon(check, l + 27 * dp, m, 18 * dp, onAccent);
            text(badge(i), l + 54 * dp, m, 17 * dp, got ? ink : muted, LEFT, normal, w - 70 * dp);
        }
        endPage(y, t("stats"));
    }

    protected void swatch(int g, int i, float x, float y) {
        if (g == MAN) {
            look.man(canvas, i, Board.KING | 8, x + 8 * dp, y - 1 * dp, 36 * dp, 255);
            look.man(canvas, i, Board.KNIGHT, x - 7 * dp, y + 1 * dp, 36 * dp, 255);
        } else look.board(canvas, i, x - 16 * dp, y - 16 * dp, 16 * dp, 2, 2, 0, 3 * dp);
    }

    protected void sample(float l, float t, float r, float b) {
        look.accent = accent;
        float z = (b - t) / 3.28f;
        int cols = Math.max(6, (int) ((r - l - .28f * z) / z));
        if (cols % 2 == 1) cols--;
        canvas.save();
        if (rtl) canvas.scale(-1, 1, (l + r) / 2, 0);
        mini((l + r - cols * z) / 2, t + .14f * z, z, cols, 3, look(BOARD), look(MAN));
        canvas.restore();
        look.accent = worn[COLOR] == 0 || set[BLIND] > 0 ? accent : ACCENT[worn[COLOR]];
    }

    /** Taşların gidişi resimle, özel kurallar yazıyla. */
    private void how() {
        float l = column(520f), rr = x0 + x1 - l, y = page(60 * dp), w = rr - l, cw = (w - 20 * dp) / 3, z = (cw - 16 * dp) / 5;
        int[] order = {Board.KING, Board.QUEEN, Board.ROOK, Board.BISHOP, Board.KNIGHT, Board.PAWN};
        for (int i = 0; i < 6; i++) {
            float a = l + i % 3 * (cw + 10 * dp), t = y + i / 3 * (cw + 10 * dp);
            box(a, t, a + cw, t + cw, 16 * dp, tile);
            float bx = a + 8 * dp, by = t + 8 * dp;
            int k = order[i], row = k == Board.PAWN ? 3 : 2;
            look.board(canvas, 0, bx, by, z, 5, 5, 0, 0);
            for (int r = 0; r < 5; r++) for (int c = 0; c < 5; c++) {
                int dx = Math.abs(c - 2), dy = Math.abs(r - row);
                boolean go = k == Board.KING ? dx < 2 && dy < 2 : k == Board.QUEEN ? dx == dy || dx == 0 || dy == 0 : k == Board.ROOK ? dx == 0 || dy == 0 : k == Board.BISHOP ? dx == dy : k == Board.KNIGHT ? dx + dy == 3 && dx > 0 && dy > 0 : dx == 0 && (r == 2 || r == 1);
                float x = bx + (c + .5f) * z, yy = by + (r + .5f) * z;
                if (dx == 0 && dy == 0) look.man(canvas, worn[MAN], k, x, yy, z * 1.05f, 255);
                else if (go) {
                    paint.setColor(0x66000000);
                    canvas.drawCircle(x, yy, z * .17f, paint);
                } else if (k == Board.PAWN && dx == 1 && r == 2) {
                    // Piyon çaprazdan alır
                    look.man(canvas, worn[MAN], Board.PAWN | 8, x, yy, z * .95f, 255);
                    frame(x - z * .46f, yy - z * .46f, x + z * .46f, yy + z * .46f, z * .46f, z * .08f, 0x80000000);
                }
            }
        }
        y += 2 * (cw + 10 * dp);
        for (int i = 0; i < 5; i++) {
            String s = t("g" + i);
            float h = paragraph(s, 0, 0, w - 32 * dp, 16 * dp, 0, false);
            box(l, y, rr, y + h + 24 * dp, 16 * dp, tile);
            paragraph(s, l + 16 * dp, y + 12 * dp, w - 32 * dp, 16 * dp, ink, true);
            y += h + 34 * dp;
        }
        endPage(y, t("how"));
    }
}
