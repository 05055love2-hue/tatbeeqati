package sa.abunawaf.shell;

/**
 * قراءة لوحة الشطرنج من صورة الشاشة (بدون أي مكتبات):
 *  - find(): يدوّر على مكان اللوحة (مربعات فاتحة وغامقة بالتناوب)
 *  - read(): لكل مربع: هل فيه قطعة (تباين الألوان في وسطه) + لونه المتوسط
 * الصورة: مصفوفة ARGB بعرض w وارتفاع h.
 */
public class BoardScan {
    /** مكان اللوحة في الصورة: x,y,size (بالبكسل) */
    public static class Rect {
        public int x, y, s; public double score;
        Rect(int x, int y, int s, double score) { this.x = x; this.y = y; this.s = s; this.score = score; }
        public String toString() { return "x=" + x + " y=" + y + " s=" + s + " score=" + Math.round(score); }
    }

    // نقاط أخذ العينات داخل كل مربع (أعلاه يمين ويسار: بعيد عن القطع والأرقام غالبًا)
    private static final double[][] PTS = { {0.07, 0.07}, {0.93, 0.07}, {0.07, 0.93}, {0.93, 0.93} };

    private static double score(int[] r, int[] g, int[] b, int w, int h, double x0, double y0, double s, int npts) {
        double cell = s / 8;
        double sa0 = 0, sa1 = 0, sa2 = 0, sb0 = 0, sb1 = 0, sb2 = 0, qa = 0, qb = 0;
        int na = 0, nb = 0;
        for (int row = 0; row < 8; row++) for (int col = 0; col < 8; col++) {
            int[] cr = new int[4], cg = new int[4], cb = new int[4];
            for (int k = 0; k < 4; k++) {
                int px = (int) (x0 + (col + PTS[k][0]) * cell), py = (int) (y0 + (row + PTS[k][1]) * cell);
                if (px < 0 || py < 0 || px >= w || py >= h) return -1;
                int i = py * w + px; cr[k] = r[i]; cg[k] = g[i]; cb[k] = b[i];
            }
            // الوسيط: نتجاهل نقطة شاذة (رقم أو حرف على طرف المربع)
            double R = med4(cr), G = med4(cg), B = med4(cb);
            if (((row + col) & 1) == 0) { sa0 += R; sa1 += G; sa2 += B; qa += R * R + G * G + B * B; na++; }
            else { sb0 += R; sb1 += G; sb2 += B; qb += R * R + G * G + B * B; nb++; }
        }
        double ma0 = sa0 / na, ma1 = sa1 / na, ma2 = sa2 / na, mb0 = sb0 / nb, mb1 = sb1 / nb, mb2 = sb2 / nb;
        double va = qa / na - (ma0 * ma0 + ma1 * ma1 + ma2 * ma2);
        double vb = qb / nb - (mb0 * mb0 + mb1 * mb1 + mb2 * mb2);
        double d = (ma0 - mb0) * (ma0 - mb0) + (ma1 - mb1) * (ma1 - mb1) + (ma2 - mb2) * (ma2 - mb2);
        if (d < 300) return 0; // لازم المربعات الفاتحة تختلف عن الغامقة بوضوح
        return d / (60 + Math.max(0, va) + Math.max(0, vb)) * Math.sqrt(Math.sqrt(s));
    }

    private static double med4(int[] v) {
        int a = v[0], b = v[1], c = v[2], d = v[3], t;
        if (a > b) { t = a; a = b; b = t; } if (c > d) { t = c; c = d; d = t; }
        if (a > c) { t = a; a = c; c = t; } if (b > d) { t = b; b = d; d = t; }
        return (b + c) / 2.0;
    }

    private static double lines(int[] r, int[] g, int[] b, int w, int h, int x0, int y0, int s) {
        double c = s / 8.0, sum = 0;
        for (int k = 1; k < 8; k++) for (int j = 0; j < 8; j++) for (int e = 0; e < 2; e++) {
            double t = j * c + (e == 0 ? 0.08 : 0.92) * c;
            // خط عمودي
            int X = (int) Math.round(x0 + k * c), Y = (int) (y0 + t);
            sum += diff(r, g, b, w, h, X - 2, Y, X + 1, Y);
            // خط أفقي
            X = (int) (x0 + t); Y = (int) Math.round(y0 + k * c);
            sum += diff(r, g, b, w, h, X, Y - 2, X, Y + 1);
        }
        return sum;
    }

    private static double diff(int[] r, int[] g, int[] b, int w, int h, int x1, int y1, int x2, int y2) {
        if (x1 < 0 || y1 < 0 || x2 < 0 || y2 < 0 || x1 >= w || x2 >= w || y1 >= h || y2 >= h) return 0;
        int i = y1 * w + x1, j = y2 * w + x2;
        return Math.abs(r[i] - r[j]) + Math.abs(g[i] - g[j]) + Math.abs(b[i] - b[j]);
    }

    /** يدوّر على اللوحة. يرجع null لو ما لقاها */
    public static Rect find(int[] px, int w, int h) {
        // 1) نصغّر الصورة 4 مرات ونجرب كل الأحجام والأماكن
        int f = 4, sw = w / f, sh = h / f;
        int[] r = new int[sw * sh], g = new int[sw * sh], b = new int[sw * sh];
        for (int y = 0; y < sh; y++) for (int x = 0; x < sw; x++) {
            int R = 0, G = 0, B = 0;
            for (int dy = 0; dy < f; dy += 2) for (int dx = 0; dx < f; dx += 2) {
                int c = px[(y * f + dy) * w + x * f + dx];
                R += (c >> 16) & 255; G += (c >> 8) & 255; B += c & 255;
            }
            int i = y * sw + x; r[i] = R / 4; g[i] = G / 4; b[i] = B / 4;
        }
        int minS = (int) (Math.min(sw, sh) * 0.45), maxS = Math.min(sw, sh);
        Rect best = null;
        for (int s = maxS; s >= minS; s--) {
            for (int y = 0; y + s <= sh; y++) for (int x = 0; x + s <= sw; x++) {
                double sc = score(r, g, b, sw, sh, x, y, s, 4);
                if (sc > 0 && (best == null || sc > best.score)) best = new Rect(x, y, s, sc);
            }
        }
        if (best == null) return null;
        // 2) تدقيق على الصورة الكاملة حول أفضل نتيجة
        int[] R = new int[w * h], G = new int[w * h], B = new int[w * h];
        for (int i = 0; i < w * h; i++) { int c = px[i]; R[i] = (c >> 16) & 255; G[i] = (c >> 8) & 255; B[i] = c & 255; }
        Rect fine = null;
        int bx = best.x * f, by = best.y * f, bs = best.s * f;
        for (int s = bs - 8; s <= bs + 8; s++) for (int y = by - 8; y <= by + 8; y++) for (int x = bx - 8; x <= bx + 8; x++) {
            double sc = score(R, G, B, w, h, x, y, s, 4);
            if (sc > 0 && (fine == null || sc > fine.score)) fine = new Rect(x, y, s, sc);
        }
        if (fine == null) return null;
        // 3) ضبط دقيق: خطوط الشبكة الداخلية لازم تقع بالضبط بين المربعات (تباين قوي على جانبيها)
        Rect exact = fine; double bestL = -1;
        for (int s = fine.s - 8; s <= fine.s + 8; s++) for (int y = fine.y - 8; y <= fine.y + 8; y++) for (int x = fine.x - 8; x <= fine.x + 8; x++) {
            double L = lines(R, G, B, w, h, x, y, s);
            if (L > bestL) { bestL = L; exact = new Rect(x, y, s, fine.score); }
        }
        return exact;
    }

    /** اللوحة لازالت في مكانها؟ (نتسامح مع 10 مربعات ملوّنة: آخر نقلة، الإطارات، إلخ) */
    public static boolean still(int[] px, int w, int h, Rect rc) {
        double cell = rc.s / 8.0;
        int[][] col = new int[64][3];
        for (int row = 0; row < 8; row++) for (int c = 0; c < 8; c++) {
            int[] cr = new int[4], cg = new int[4], cb = new int[4];
            for (int k = 0; k < 4; k++) {
                int x = (int) (rc.x + (c + PTS[k][0]) * cell), y = (int) (rc.y + (row + PTS[k][1]) * cell);
                if (x < 0 || y < 0 || x >= w || y >= h) return false;
                int v = px[y * w + x]; cr[k] = (v >> 16) & 255; cg[k] = (v >> 8) & 255; cb[k] = v & 255;
            }
            col[row * 8 + c] = new int[]{ (int) med4(cr), (int) med4(cg), (int) med4(cb) };
        }
        int[] A = medColor(col, 0), B = medColor(col, 1);
        if (dist(A, B) < 300) return false;
        int good = 0;
        for (int i = 0; i < 64; i++) {
            int[] own = (((i / 8) + (i % 8)) & 1) == 0 ? A : B, other = own == A ? B : A;
            if (dist(col[i], own) < dist(col[i], other)) good++;
        }
        return good >= 54;
    }

    private static int[] medColor(int[][] col, int parity) {
        int[] out = new int[3];
        for (int k = 0; k < 3; k++) {
            int[] v = new int[32]; int n = 0;
            for (int i = 0; i < 64; i++) if ((((i / 8) + (i % 8)) & 1) == parity) v[n++] = col[i][k];
            java.util.Arrays.sort(v); out[k] = v[16];
        }
        return out;
    }

    private static int dist(int[] a, int[] b) {
        int d0 = a[0] - b[0], d1 = a[1] - b[1], d2 = a[2] - b[2];
        return d0 * d0 + d1 * d1 + d2 * d2;
    }

    /**
     * يقرأ المربعات. يرجع لكل مربع (بترتيب الشاشة: صف 0 فوق، عمود 0 يسار):
     * std = تباين الإضاءة في وسط المربع (عالي = فيه قطعة)، و r,g,b = متوسط الألوان في الوسط
     */
    public static double[][] read(int[] px, int w, int h, Rect rc) {
        double[][] out = new double[64][5];
        double cell = rc.s / 8.0;
        int N = 12;
        for (int row = 0; row < 8; row++) for (int col = 0; col < 8; col++) {
            double s = 0, q = 0, R = 0, G = 0, B = 0; int n = 0;
            for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
                int x = (int) (rc.x + (col + 0.22 + 0.56 * i / (N - 1)) * cell);
                int y = (int) (rc.y + (row + 0.22 + 0.56 * j / (N - 1)) * cell);
                if (x < 0 || y < 0 || x >= w || y >= h) continue;
                int c = px[y * w + x];
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                double L = 0.299 * r + 0.587 * g + 0.114 * b;
                s += L; q += L * L; R += r; G += g; B += b; n++;
            }
            if (n == 0) n = 1;
            double m = s / n;
            double[] o = out[row * 8 + col];
            o[0] = Math.sqrt(Math.max(0, q / n - m * m));
            o[1] = R / n; o[2] = G / n; o[3] = B / n; o[4] = m;
        }
        return out;
    }
}
