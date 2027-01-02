package com.renstek.chess;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.HashMap;
import java.util.Random;
import renstek.core.Ui;

/** Tahta ve taş görünümleri. Taşlar 100 birimlik kutuda çizilir, bir kez resme dönüşür, sonra kopyalanır. */
final class Look {
    /** Açık kare, koyu kare, çerçeve, doku (1 ahşap, 2 mermer, 3 kakma, 4 çizgi); ilki temadan gelir. */
    private static final int[][] BOARD = {{0, 0, 0, 0}, {0xFFE9CC9F, 0xFFB57F4E, 0xFF6E4225, 1}, {0xFFEFEEEA, 0xFFA3A9B2, 0xFF767C85, 2}, {0xFFECE8D2, 0xFF5B9068, 0xFF27523A, 0}, {0xFFDDE5F2, 0xFF5D7BB0, 0xFF22345C, 0}, {0xFFEFE0D0, 0xFFA04F5B, 0xFF4B1C26, 0},
            {0xFFE5D0B4, 0xFF8D6546, 0xFF3F281A, 1}, {0xFFF1E6CF, 0xFFA87348, 0xFF4A2A18, 3}, {0xFFF6ECD7, 0xFFD3B07C, 0xFFA88652, 0}, {0xFF949DCB, 0xFF4E568F, 0xFF1D2140, 0}, {0xFFDCEEE4, 0xFF62AB8D, 0xFF1F4A3C, 2}, {0xFFE6E9ED, 0xFF8A95A4, 0xFF414955, 4}};
    /** Beyaz ve siyah taşın dolgusu, kenar çizgileri, biçim ailesi (3 piksel), doku. */
    private static final int[][] SET = {{0xFFFFFFFF, 0xFF3A3B44, 0xFF2A2B31, 0xFF111215, 0, 0}, {0xFFFBF3E2, 0xFF4A3B33, 0xFF4A382B, 0xFF17110E, 1, 0}, {0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0, 0}, {0xFFFFFFFF, 0xFF1F2026, 0xFFE0601A, 0xFF63B4EE, 1, 0}, {0xFFFFF1E4, 0xFF7C6E9E, 0xFFB57B62, 0xFF41365F, 2, 0},
            {0xFFEBC48B, 0xFF6B4024, 0xFF6B4322, 0xFF2A150A, 1, 1}, {0xFFF6F5F1, 0xFF4B525C, 0xFF6D737B, 0xFF1B1F25, 1, 2}, {0xFFFFFFFF, 0xFF43444E, 0xFF2A2B31, 0xFF0B0B0E, 3, 0}, {0xFFC4EEDA, 0xFF1F6450, 0xFF2C7A60, 0xFF08281E, 2, 0}, {0xFFC9D0FF, 0xFF2A2F58, 0xFF434C93, 0xFF0B0D1F, 0, 0}, {0xFFF0C767, 0xFF565C69, 0xFF7D5A12, 0xFF1C2027, 1, 0}, {0xFFFFC2D8, 0xFF6A4A9C, 0xFFB5457A, 0xFF2C1A4D, 2, 0}};
    private static final String[][] SHAPE = {
            {"O 50 31 15|R 35 43 65 51 4|M 43 49 L 57 49 C 58 62 63 69 70 77 L 30 77 C 37 69 42 62 43 49 Z|R 24 76 76 90 6",
                    "M 46 10 C 48 16 52 18 57 20 C 73 26 80 45 77 77 L 32 77 C 31 62 46 57 50 44 C 45 49 39 49 35 53 C 32 58 27 60 23 57 C 18 54 17 49 20 43 C 24 35 27 30 32 24 C 36 20 42 17 46 10 Z|R 21 76 79 90 6#O 40 31 1.5#M 60 29 C 68 38 71 52 69 67",
                    "O 50 13 5.5|M 50 17 C 67 30 71 45 60 56 L 40 56 C 29 45 33 30 50 17 Z|R 33 54 67 62 4|M 42 61 L 58 61 C 59 68 64 72 70 77 L 30 77 C 36 72 41 68 42 61 Z|R 24 76 76 90 6#M 57 27 L 48 39",
                    "M 26 15 L 38 15 L 38 23 L 44 23 L 44 15 L 56 15 L 56 23 L 62 23 L 62 15 L 74 15 L 74 33 L 66 40 L 69 77 L 31 77 L 34 40 L 26 33 Z|R 21 76 79 90 6#M 35 41 L 65 41",
                    "O 50 14 5.5|O 14 27 5|O 31 19 5|O 69 19 5|O 86 27 5|M 14 30 L 31 48 L 32 22 L 42 44 L 50 18 L 58 44 L 68 22 L 69 48 L 86 30 L 74 66 L 26 66 Z|M 28 64 L 72 64 L 76 77 L 24 77 Z|R 21 76 79 90 6#M 29 65 L 71 65",
                    "R 46 5 54 32 2|R 39 10 61 18 2|M 41 37 C 43 26 57 26 59 37 C 66 28 88 28 86 46 C 85 55 77 60 74 67 L 26 67 C 23 60 15 55 14 46 C 12 28 34 28 41 37 Z|M 28 64 L 72 64 L 76 77 L 24 77 Z|R 21 76 79 90 6#M 29 66 L 71 66#M 50 42 L 50 55"},
            {"O 50 33 12.5|M 38 47 C 38 42 62 42 62 47 C 62 51 38 51 38 47 Z|M 44 48 L 56 48 C 56 60 60 67 67 73 L 33 73 C 40 67 44 60 44 48 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4",
                    "M 44 9 L 51 18 C 67 22 77 37 75 55 C 74 64 69 68 68 74 L 33 74 C 33 63 44 58 49 49 C 50 46 50 44 49 42 C 43 48 37 47 33 51 C 31 56 27 58 24 55 C 20 53 19 49 21 45 C 24 38 26 32 31 25 C 34 21 41 18 44 9 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4#O 39 30 1.3#M 56 25 C 66 31 70 43 68 57",
                    "O 50 13 4.5|M 50 17 C 63 27 68 41 58 52 L 42 52 C 32 41 37 27 50 17 Z|M 36 54 C 36 49 64 49 64 54 C 64 58 36 58 36 54 Z|M 44 56 L 56 56 C 56 65 60 69 67 73 L 33 73 C 40 69 44 65 44 56 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4#M 56 26 L 49 36",
                    "M 29 17 L 38 17 L 38 23 L 45 23 L 45 17 L 55 17 L 55 23 L 62 23 L 62 17 L 71 17 L 69 34 L 31 34 Z|R 33 33 67 39 2.5|M 37 37 L 63 37 C 62 54 64 65 69 73 L 31 73 C 36 65 38 54 37 37 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4#M 34 34 L 66 34",
                    "O 50 10 4.5|M 26 22 L 35 29 L 38 18 L 46 27 L 50 14 L 54 27 L 62 18 L 65 29 L 74 22 L 65 45 L 35 45 Z|M 32 47 C 32 42 68 42 68 47 C 68 52 32 52 32 47 Z|M 40 49 L 60 49 C 59 60 63 67 69 73 L 31 73 C 37 67 41 60 40 49 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4#M 36 42 L 64 42",
                    "R 47 3 53 24 1.5|R 41 8 59 14 1.5|M 32 25 C 38 19 62 19 68 25 L 63 45 L 37 45 Z|M 32 47 C 32 42 68 42 68 47 C 68 52 32 52 32 47 Z|M 40 49 L 60 49 C 59 60 63 67 69 73 L 31 73 C 37 67 41 60 40 49 Z|M 33 72 C 30 74 29 76 27 81 L 73 81 C 71 76 70 74 67 72 Z|R 23 80 77 90 4#M 36 42 L 64 42"},
            {"O 50 37 17|M 24 90 C 22 56 78 56 76 90 Z",
                    "M 45 15 L 53 8 L 57 15 C 73 20 80 38 78 90 L 29 90 C 28 74 44 68 47 56 C 40 61 32 64 26 60 C 18 55 21 43 29 34 C 31 25 36 20 45 15 Z#O 41 35 2#M 63 30 C 70 42 70 56 69 74",
                    "O 50 17 6.5|M 50 20 C 73 36 73 58 60 66 L 40 66 C 27 58 27 36 50 20 Z|M 24 90 C 22 60 78 60 76 90 Z#M 58 33 L 49 46",
                    "R 24 20 39 44 4|R 42.500 20 57.500 44 4|R 61 20 76 44 4|R 24 34 76 56 5|M 31 52 L 69 52 C 70 68 76 76 78 90 L 22 90 C 24 76 30 68 31 52 Z#M 33 57 L 67 57",
                    "O 50 17 6.5|O 20 30 6.5|O 80 30 6.5|M 19 32 L 37 48 L 50 18 L 63 48 L 81 32 L 77 90 L 23 90 Z#M 27 74 L 73 74",
                    "R 46 7 54 34 3|R 38 13 62 21 3|M 20 44 C 20 29 42 27 50 39 C 58 27 80 29 80 44 C 80 55 74 62 77 90 L 23 90 C 26 62 20 55 20 44 Z#M 27 74 L 73 74"}};
    private static final String[] PIXEL = {
            "............|............|.....XX.....|....XXXX....|....XXXX....|.....XX.....|....XXXX....|.....XX.....|....XXXX....|...XXXXXX...|..XXXXXXXX..|............",
            "............|.....X.X....|....XXXXX...|...XXXXXXX..|..XX.XXXXX..|.XXXXXXXXX..|.XXXXXXXXX..|..X..XXXXX..|....XXXXX...|...XXXXXX...|..XXXXXXXX..|............",
            ".....XX.....|.....XX.....|....XXXX....|...XXX.XX...|...XX.XXX...|...XXXXXX...|....XXXX....|.....XX.....|....XXXX....|...XXXXXX...|..XXXXXXXX..|............",
            "............|..XX.XX.XX..|..XX.XX.XX..|..XXXXXXXX..|...XXXXXX...|....XXXX....|....XXXX....|....XXXX....|...XXXXXX...|..XXXXXXXX..|..XXXXXXXX..|............",
            ".....XX.....|X....XX....X|X...XXXX...X|XX..XXXX..XX|XXX.XXXX.XXX|XXXXXXXXXXXX|.XXXXXXXXXX.|..XXXXXXXX..|...XXXXXX...|..XXXXXXXX..|.XXXXXXXXXX.|............",
            ".....XX.....|....XXXX....|.....XX.....|.XXX.XX.XXX.|XXXXXXXXXXXX|XXXXXXXXXXXX|XXXXXXXXXXXX|.XXXXXXXXXX.|..XXXXXXXX..|...XXXXXX...|.XXXXXXXXXX.|............"};

    int accent, tile;
    boolean light;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), bits = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix matrix = new Matrix();
    private final HashMap men = new HashMap();
    private int room;

    static boolean dark(int c) {
        return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10 < 128;
    }

    // --- tahta ---

    int[] tones(int b) {
        if (b > 0) return BOARD[b];
        return light ? new int[] {0xFFFFFFFF, Ui.mix(0xFFFFFFFF, accent, .46f), 0xFFD5D6DC, 0} : new int[] {0xFFC6C7CF, Ui.mix(0xFF77787F, accent, .6f), Ui.mix(tile, 0xFFFFFFFF, .08f), 0};
    }

    /** cols x rows kare; (l, t) ilk karenin köşesi, u kare eni. Köşedeki kare shift'e göre açık ya da koyudur. */
    void board(Canvas c, int b, float l, float t, float u, int cols, int rows, int shift, float pad) {
        int[] k = tones(b);
        float w = cols * u, h = rows * u;
        p.setColor(k[2]);
        r.set(l - pad, t - pad, l + w + pad, t + h + pad);
        c.drawRoundRect(r, pad * 1.3f + (b == 0 ? u * .1f : 0), pad * 1.3f + (b == 0 ? u * .1f : 0), p);
        for (int y = 0; y < rows; y++) for (int x = 0; x < cols; x++) {
            int color = k[x + y + shift & 1];
            float a = l + x * u, z = t + y * u;
            p.setColor(color);
            if (b == 0) {
                // Karo görünümü: her kare yuvarlak köşeli
                float g = u * .022f;
                r.set(a + g, z + g, a + u - g, z + u - g);
                c.drawRoundRect(r, u * .12f, u * .12f, p);
                continue;
            }
            float x0 = Math.round(a), y0 = Math.round(z), x1 = Math.round(a + u), y1 = Math.round(z + u);
            c.drawRect(x0, y0, x1, y1, p);
            if (k[3] > 0) grain(c, k[3], x0, y0, x1, y1, color, u, x * 31 + y * 17 + 5);
        }
    }

    /** Karenin içindeki doku. */
    private void grain(Canvas c, int kind, float l, float t, float rr, float b, int base, float u, int seed) {
        c.save();
        c.clipRect(l, t, rr, b);
        Random q = new Random(seed);
        int ink = dark(base) ? 0xFFFFFF : 0;
        Path s = new Path();
        float w = rr - l, h = b - t;
        p.setStyle(Paint.Style.STROKE);
        if (kind == 1) for (float y = t - u * .2f; y < b + u * .2f; y += u * (.07f + .11f * q.nextFloat())) {
            p.setColor(8 + q.nextInt(18) << 24 | ink);
            p.setStrokeWidth(u * (.015f + .03f * q.nextFloat()));
            float k = u * .22f;
            s.reset();
            s.moveTo(l, y);
            s.cubicTo(l + w * .3f, y + k * (q.nextFloat() - .5f), l + w * .6f, y + k * (q.nextFloat() - .5f), rr, y + k * (q.nextFloat() - .5f));
            c.drawPath(s, p);
        } else if (kind == 2) for (int i = 0; i < 2; i++) {
            p.setColor(12 + q.nextInt(22) << 24 | ink);
            p.setStrokeWidth(u * (.015f + .04f * q.nextFloat()));
            float x = l + w * q.nextFloat() * .5f, y = t + h * q.nextFloat();
            s.reset();
            s.moveTo(x, y);
            for (int j = 0; j < 3; j++) {
                float dx = u * (.15f + .3f * q.nextFloat()), dy = u * (q.nextFloat() - .35f) * .5f;
                s.quadTo(x + dx * .3f, y + dy, x += dx, y += dy);
            }
            c.drawPath(s, p);
        } else if (kind == 3) {
            p.setColor(0x26000000 | ink);
            p.setStrokeWidth(u * .025f);
            for (int i = 0; i < 2; i++) {
                float e = u * (i == 0 ? .4f : .3f), x = (l + rr) / 2, y = (t + b) / 2;
                s.reset();
                s.moveTo(x, y - e);
                s.lineTo(x + e, y);
                s.lineTo(x, y + e);
                s.lineTo(x - e, y);
                s.close();
                c.drawPath(s, p);
            }
        } else {
            p.setColor(0x12000000 | ink);
            p.setStrokeWidth(u * .07f);
            for (float x = l - h; x < rr; x += u * .25f) c.drawLine(x, b, x + h, t, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    // --- taşlar ---

    /** "|" ile ayrılan parçalar; R yuvarlak köşeli kutu, ötekiler Ui.path dili. */
    private static Path[] parts(String s) {
        String[] t = s.split("\\|");
        Path[] r = new Path[t.length];
        for (int i = 0; i < t.length; i++) {
            if (t[i].charAt(0) != 'R') {
                r[i] = Ui.path(t[i]);
                continue;
            }
            String[] v = t[i].split(" ");
            r[i] = new Path();
            float e = Float.parseFloat(v[5]);
            r[i].addRoundRect(new RectF(Float.parseFloat(v[1]), Float.parseFloat(v[2]), Float.parseFloat(v[3]), Float.parseFloat(v[4])), e, e, Path.Direction.CW);
        }
        return r;
    }

    /** man: Board'daki taş kodu. */
    private Bitmap man(int set, int man, int d) {
        d = Math.max(4, d);
        Integer key = new Integer(set * 16 + man << 12 | d);
        Bitmap m = (Bitmap) men.get(key);
        if (m != null) return m;
        // Ekran boyu değişince eski boydaki resimler atılır
        if (room > 3000000 + d * d * 64) {
            men.clear();
            room = 0;
        }
        room += d * d * 4;
        m = Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(m);
        int who = man >> 3, kind = (man & 7) - 1, k = SET[set][who], e = SET[set][2 + who];
        float z = d / 100f;
        if (SET[set][4] == 3) pixel(c, PIXEL[kind], d, k, e);
        else {
            matrix.setScale(z, z);
            String[] s = SHAPE[SET[set][4]][kind].split("#");
            Path[] a = parts(s[0]);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(e);
            p.setStrokeWidth(Math.max(1.6f, 6.4f * z));
            for (int i = 0; i < a.length; i++) {
                a[i].transform(matrix);
                c.drawPath(a[i], p);
            }
            p.setStyle(Paint.Style.FILL);
            // Hafif ışık soldan gelir; taş tok durur
            p.setColor(0xFF000000);
            if (set != 2) p.setShader(new LinearGradient(26 * z, 0, 76 * z, 0, Ui.mix(k, 0xFFFFFFFF, who == 0 ? .3f : .1f), Ui.mix(k, 0xFF000000, who == 0 ? .1f : .2f), Shader.TileMode.CLAMP));
            else p.setColor(k);
            for (int i = 0; i < a.length; i++) c.drawPath(a[i], p);
            p.setShader(null);
            if (SET[set][5] > 0) vein(c, a[a.length - 1], SET[set][5], k, d);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, 3.4f * z));
            p.setColor(e);
            for (int i = 1; i < s.length; i++) {
                Path q = Ui.path(s[i]);
                q.transform(matrix);
                c.drawPath(q, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        men.put(key, m);
        return m;
    }

    /** Ahşapta halkalar, mermerde damar: yalnızca tabanda, kenardan taşmaz. */
    private void vein(Canvas c, Path base, int kind, int k, int d) {
        RectF b = new RectF();
        base.computeBounds(b, true);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.mix(k, dark(k) ? 0xFFFFFFFF : 0xFF000000, .28f));
        p.setStrokeWidth(Math.max(1, d * .012f));
        float w = b.width(), y = b.centerY();
        if (kind == 1) for (int i = -1; i < 2; i++) c.drawLine(b.left + w * .12f, y + i * b.height() * .25f, b.right - w * .12f, y + i * b.height() * .25f, p);
        else for (int i = 0; i < 4; i++) c.drawLine(b.left + w * (.15f + .2f * i), b.bottom - b.height() * .2f, b.left + w * (.22f + .2f * i), b.top + b.height() * .2f, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void pixel(Canvas c, String s, int d, int k, int e) {
        // Kenarlar tam piksele oturur
        float u = d / 14f;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) != 'X') continue;
            int x = i % 13 + 1, y = i / 13 + 1, g = pass == 0 ? 1 : 0;
            p.setColor(pass == 0 ? e : x > 7 ? Ui.mix(k, 0xFF000000, .1f) : k);
            if (pass == 0) {
                c.drawRect(Math.round((x - g) * u), Math.round(y * u), Math.round((x + 1 + g) * u), Math.round((y + 1) * u), p);
                c.drawRect(Math.round(x * u), Math.round((y - g) * u), Math.round((x + 1) * u), Math.round((y + 1 + g) * u), p);
            } else c.drawRect(Math.round(x * u), Math.round(y * u), Math.round((x + 1) * u), Math.round((y + 1) * u), p);
        }
    }

    /** Taşı ortası (x, y) olacak şekilde çizer; alpha 0-255. */
    void man(Canvas c, int set, int man, float x, float y, float d, int alpha) {
        Bitmap m = man(set, man, Math.round(d));
        bits.setAlpha(alpha);
        c.drawBitmap(m, Math.round(x - m.getWidth() / 2f), Math.round(y - m.getHeight() / 2f), bits);
    }
}
