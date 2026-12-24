package sa.abunawaf.shell;

import android.content.Context;
import android.graphics.*;

import org.json.JSONObject;

/** رسم مجموعة الآيفون (30 إلى 40) بثلاثة ألوان: زجاجي وفاتح وغامق • برمجة أبو نواف */
class Ni {
    static final int R = Nv.R, L = Nv.L, M = Nv.M; static final String W = "#ffffff";

    static void draw(Nv v, int n, Nd d, String th) {
        boolean g = th.equals("glass"), lt = th.equals("light"); double w = Nw.dw(n), h = Nw.dh(n); int i;
        String f = lt ? "#111318" : W, m = g ? "#d0ffffff" : lt ? "#7b7f89" : "#9a9ca5", l = g ? "#40ffffff" : lt ? "#e4e5ea" : "#3a3b42", a = g ? W : lt ? "#1677f2" : "#4a9dff", r = g ? W : lt ? "#ea3b34" : "#ff5148", on = g ? "#1d2b4a" : W;
        if (g) v.r(0,0,w,h,0,v.lg(0,0,w,h,new int[]{0x5CFFFFFF,0x2EFFFFFF,0x40FFFFFF},new float[]{0,.45f,1})); else v.r(0,0,w,h,0,lt?W:"#1e1f25");
        boolean wxn = n==31||n==34||n==40; if (wxn&&!g) { int[] c = lt ? Na.skyCol(d) : Nv.cs("#142244","#35508a"); v.r(0,0,w,h,0,v.lg(0,0,0,h,c,null)); }
        switch (n) {
        case 30:
            v.o(200,200,172,g?"#38ffffff":lt?"#f1f2f5":"#f5f5f7"); for (i=0;i<60;i++) v.tk(200,200,i%5!=0?158:152,164,i*6,g?W:"#9a9ca5",i%5!=0?2:4,true);
            for (i=0;i<12;i++) v.t(""+(i==0?12:i),200+Nv.px(128,i*30),212+Nv.py(128,i*30),34,g?W:"#111318","R5",M); break;
        case 31:
            v.t(d.city,364,70,29,W,"P6",R,330); v.t(d.temp(),364,178,108,W,"R3",R); v.wx(d.code,d.day,66,252,1.35); v.t(d.cond(),364,262,29,W,"P6",R,240); v.t(d.hiT(),364,340,27,W,"P5",R); v.t(d.loT(),36,340,27,W,"P5",L); break;
        case 32:
            v.t(d.wdN(),364,72,34,r,"P7",R); v.t(""+d.gd,364,184,122,f,"R4",R); v.r(354,226,8,122,4,a); v.t(d.hijY(),340,256,28,f,"P6",R,300); v.t(d.evName,340,300,26,f,"P5",R,300); v.t(d.evLeft(),340,338,25,m,"P4",R,300); break;
        case 33:
            v.ring(200,158,98,24,Math.max(0,d.bat),d.bat>=0&&d.bat<=20&&!d.ch?"#ff453a":"#34c759",l); v.r(178.3,119.3,43.4,77.5,11,v.line(Nv.col(f),6.2,false));
            if (d.ch) v.path("M6 -20 L-12 4 H-1 L-6 20 L12 -4 H1 Z",200,158,1,0,"#34c759"); else v.ln(194,184,206,184,f,5.4,true); v.t(d.bat<0?"--":d.bat+"%",204,348,68,f,"R5",M); break;
        case 34: hours(v,d,m); break;
        case 35:
            v.t(d.wdN(),784,72,34,r,"P7",R); v.t(""+d.gd,784,184,122,f,"R4",R); v.t(d.hij(),784,258,32,f,"P6",R,270); v.t(d.hy>0?d.hy+" هـ":"",784,300,26,m,"P4",R); v.t(d.gM()+" "+d.gy,784,348,26,m,"P4",R); Na.month(v,d,32,64,464,330,f,m,r,on); break;
        case 36: {
            int[] p = {Math.max(0,d.bat),d.sto,d.ram}; String[] c = {"#34c759","#0a9bff","#ff9f0a"}, nm = {"البطارية","التخزين","الذاكرة"};
            for (i=0;i<3;i++) { double x=676-i*264; v.ring(x,158,86,22,p[i],c[i],l); v.t(p[i]+"%",x+2,174,46,f,"R5",M); v.t(nm[i],x,322,31,f,"P6",M); } break; }
        case 37: {
            v.t("الصلاة القادمة",364,70,27,m,"P5",R); v.t(d.nxName,364,134,52,f,"P7",R); v.t(Prayer.hm(d.nxAt),364,224,84,f,"R3",R); v.r(36,276,328,16,8,l);
            double q=Math.max(0,Math.min(1,(d.now-d.nxPrev)*1.0/Math.max(1,d.nxAt-d.nxPrev))),bw=Math.max(16,328*q); v.r(364-bw,276,bw,16,8,"#34c759"); break; }
        case 38: {
            String[] nm = {d.city,"لندن","نيويورك","طوكيو"}; for (i=0;i<4;i++) { double x=i%2==1?108:292,y=i<2?96:276; boolean dy=Nw.dayAt(Nw.TZ[i]);
                v.o(x,y,66,g?(dy?"#e6ffffff":"#8c0a122d"):dy?(lt?"#eceef2":"#f5f5f7"):(lt?"#16181f":"#000000")); if (android.os.Build.VERSION.SDK_INT>=31) for (int k=0;k<12;k++) v.tk(x,y,k%3!=0?54:50,58,k*30,dy?"#111318":W,k%3!=0?2:4,true); v.t(nm[i],x,y+96,24,f,"P6",M,170); } break; }
        case 39: music(v,f,m,l); break;
        case 40:
            hours(v,d,m); v.ln(40,402,784,402,"#59ffffff",2,false); if (d.dn>0) Na.days(v,d,784,600,526,140,340,96,462,84,W,1.05,32); break;
        }
    }
    static void hours(Nv v, Nd d, String m) {
        v.t(d.city,784,68,30,W,"P6",R,380); v.t(d.temp(),784,150,84,W,"R3",R); v.t(d.cond(),40,68,28,W,"P6",L,300); v.t(d.has?d.hiT()+" "+d.loT():"",40,112,26,W,"P4",L); v.ln(40,188,784,188,"#59ffffff",2,false);
        for (int i=0;i<6&&i<d.hn;i++) { double x=730-i*127; v.t(i==0?"الآن":Nd.hour(d.hH[i]),x,234,25,W,"P6",M); v.wx(d.hC[i],d.hD[i],x,290,1.1); v.t(d.hT[i]+"°",x+4,364,32,W,"R5",M); }
    }
    static void music(Nv v, String f, String m, String l) {
        Context c = v.x; JSONObject o = Wg.media(c); boolean acc=o.optBoolean("access"),has=o.optBoolean("has"),play=o.optBoolean("playing"); Bitmap b = has ? Nw.cover(c) : null; RectF q = new RectF(504,40,784,320);
        q = new RectF(504,60,784,340);
        if (b != null) { Paint p=v.fill(0xFFFFFFFF); BitmapShader s=new BitmapShader(b,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP); float k=Math.max(280f/b.getWidth(),280f/b.getHeight()); Matrix x=new Matrix(); x.setScale(k,k); x.postTranslate(504-(b.getWidth()*k-280)/2,60-(b.getHeight()*k-280)/2); s.setLocalMatrix(x); p.setShader(s); v.c.drawRoundRect(q,34,34,p); }
        else { v.c.drawRoundRect(q,34,34,v.lg(504,60,784,340,Nv.cs("#ff7a59","#7b2ff7"),null)); v.o(615,245,24,W); v.o(691,229,24,W); v.path("M626 245 V157 L715 139 V229 H702 V169 L639 182 V245 Z",W); }
        String t=!acc?"اربط الموسيقى":!has?"ما فيه أغنية شغالة":o.optString("title"), a=!acc?"اضغط هنا":!has?"شغّل أي تطبيق موسيقى":o.optString("artist"); if (t.isEmpty()) t="بدون اسم";
        v.t(cut(v,t,38,"P7"),468,98,38,f,"P7",R); v.t(cut(v,a,29,"P4"),468,146,29,m,"P4",R); long dur=o.optLong("dur")/1000; if (has&&dur>0) { v.t(dur/60+":"+(dur%60<10?"0":"")+dur%60,468,214,26,m,"R4",R); }
        v.r(40,226,428,3,1.5,l);
        if (play) { v.r(230,282,18,58,5,f); v.r(264,282,18,58,5,f); } else { v.path("M232 278 L288 311 L232 344 Z",f); }
        v.path("M128 311 l38 -26 v52 Z M88 311 l38 -26 v52 Z M384 311 l-38 -26 v52 Z M424 311 l-38 -26 v52 Z",f);
    }
    static String cut(Nv v, String s, double size, String f) {
        Paint p=v.fill(0xFFFFFFFF); p.setTypeface(Nv.font(v.x,f)); p.setTextSize((float)size); if (p.measureText(s)<=428) return s;
        while (s.length()>1&&p.measureText(s+"…")>428) s=s.substring(0,s.length()-1); return s.trim()+"…";
    }
}
