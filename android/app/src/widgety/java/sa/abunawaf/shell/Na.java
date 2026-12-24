package sa.abunawaf.shell;

import android.graphics.*;

/** رسم الأشكال 1 إلى 29: عقارب ورقمية وطقس وتقويم وشامل • برمجة أبو نواف */
class Na {
    static final int R = Nv.R, L = Nv.L, M = Nv.M;
    static final String[] RN = {"XII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI"}, AN = {"١٢","١","٢","٣","٤","٥","٦","٧","٨","٩","١٠","١١"}, WS = {"ح","ن","ث","ر","خ","ج","س"};
    static final String W = "#ffffff";

    static void draw(Nv v, int n, Nd d) {
        double C = 220; int i;
        switch (n) {
        case 1:
            v.r(0,0,440,440,0,"#1b1e21"); v.o(C,C,200,v.rg(C,C,200,Nv.cs("#2b2f33","#121416"),null));
            for (i=0;i<60;i++) v.tk(C,C,i%5!=0?184:176,194,i*6,"#e9e4cf",i%5!=0?2:5,false);
            v.path("M220 34 L236 66 H204 Z","#e9e4cf");
            for (i=1;i<12;i++) v.t(""+i,C+Nv.px(143,i*30),C+Nv.py(143,i*30)+17,48,"#e9e4cf","D7",M);
            v.t(d.wdN(),C,150,19,"#bfe9e4cf","P4",M); break;
        case 2:
            v.r(0,0,440,440,0,"#c9d0d8"); v.o(C,C,206,"#8e98a5"); v.o(C,C,200,v.rg(C,C,200,Nv.cs(W,"#dfe4ea"),null)); v.os(C,C,186,"#27364f",1.5); v.os(C,C,176,"#27364f",1.5);
            for (i=0;i<60;i++) v.tk(C,C,176,186,i*6,"#27364f",i%5!=0?1.5:5,false);
            for (i=0;i<12;i++) v.tr(RN[i],C,C,145,i*30,17,50,"#1d2a40","C6"); break;
        case 3:
            v.r(0,0,440,440,0,"#04202f"); v.o(C,C,212,"#a9b8bf"); v.o(C,C,206,"#07293c");
            for (i=0;i<60;i++) if (i%5!=0) v.tk(C,C,i<15?184:190,i<15?200:194,i*6,"#d8e6ea",2.5,false);
            for (i=10;i<60;i+=10) v.tr(""+i,C,C,190,i*6,9,27,"#d8e6ea","D7");
            for (i=5;i<60;i+=10) v.tk(C,C,181,199,i*6,"#d8e6ea",7,false);
            v.path("M220 45 L206 21 H234 Z","#8ff0c8"); v.o(C,C,172,v.rg(C,C,172,Nv.cs("#1c7fa8","#0b4668","#062a42"),new float[]{0,.6f,1}));
            for (i=0;i<12;i++) if (i%3!=0) v.o(C+Nv.px(142,i*30),C+Nv.py(142,i*30),11,"#d9fff0"); else if (i==0) v.path("M220 100 L204 66 H236 Z","#d9fff0"); else v.tk(C,C,124,158,i*30,"#d9fff0",14,false);
            v.t(""+d.gd,C,300,26,W,"D7",M); break;
        case 4:
            v.r(0,0,440,440,0,"#f4f4f1"); for (i=0;i<12;i++) v.tk(C,C,i%3!=0?186:164,200,i*30,"#17181a",i%3!=0?3:9,false); break;
        case 5:
            v.r(0,0,440,440,0,"#7a4a2c"); v.o(C,C,206,"#d8b184"); tri(v,166,36,30,"#7a4a2c",0); v.o(C,C,160,"#8f5a36"); tri(v,134,24,22,"#f1dcbc",7.5); v.o(C,C,130,"#d8b184");
            for (i=0;i<12;i++) v.t(AN[i],C+Nv.px(104,i*30),C+Nv.py(104,i*30)+13,37,"#4b2a16","K7",M);
            tri(v,24,8,28,"#a5673d",0); break;
        case 6:
            v.r(0,0,440,440,0,"#21090f"); v.o(C,C,208,"#c9ae8b"); v.o(C,C,202,v.rg(C,C,202,Nv.cs("#5a2030","#2b0c15"),null));
            for (i=0;i<60;i++) v.tk(C,C,i%5!=0?188:178,198,i*6,"#f0e2cc",i%5!=0?1.5:5,false);
            for (i=0;i<12;i++) if (i!=3&&i!=6&&i!=9) v.tk(C,C,146,172,i*30,"#f0e2cc",8,false);
            sub(v,128,220,Math.max(0,d.bat),d.bat<0?"--":""+d.bat,"بطارية"); sub(v,312,220,d.has?Math.max(0,Math.min(100,d.t*2)):0,d.temp(),"الحرارة"); sub(v,220,312,d.gd*100.0/31,""+d.gd,d.gM());
            v.t(d.wdN(),C,128,22,"#f0e2cc","M6",M); break;
        case 7:
            v.r(0,0,440,440,0,"#0f3b33"); v.os(C,C,196,"#c9a34e",2);
            for (i=0;i<24;i++) { v.path("M0 -196 q9 11 0 22 q-9 -11 0 -22",C,C,1,i*15,"#c9a34e"); }
            for (i=0;i<12;i++) v.t(AN[i],C+Nv.px(140,i*30),C+Nv.py(140,i*30)+15,50,"#f0e3bd","A7",M); break;
        case 8:
            v.r(0,0,440,440,0,v.lg(0,0,0,440,Nv.cs("#5b6ee1","#e58bb4"),null)); for (i=0;i<4;i++) v.o(C+Nv.px(186,i*90),C+Nv.py(186,i*90),6,W); break;
        case 9: v.r(0,0,440,440,0,"#e9512f"); break;
        case 10:
            v.r(0,0,440,440,0,"#d7e3dc"); v.ln(290,62,290,384,"#17382d",2,false); v.t(d.wdN(),410,98,30,"#17382d","P6",R,112); v.t(d.gd+" "+d.gM(),410,136,24,"#17382d","P4",R,112);
            v.t(d.temp(),410,356,50,"#17382d","R3",R); v.t(d.cond(),410,384,20,"#17382d","P4",R,112); break;
        case 11:
            v.r(0,0,760,360,0,v.lg(0,0,0,360,Nv.cs("#28356e","#c0607a","#ffb56b"),new float[]{0,.55f,1})); v.o(600,205,40,"#ffe6b0");
            v.path("M0 262 Q190 180 390 250 T760 214 V360 H0 Z","#a34a3e"); v.path("M0 306 Q240 226 470 300 T760 276 V360 H0 Z","#6b2a35"); v.path("M0 346 Q200 290 420 336 T760 322 V360 H0 Z","#381626");
            v.t(d.wdN()+" "+d.gd+" "+d.gM(),380,215,27,W,"P6",M); break;
        case 12:
            v.r(0,0,760,360,0,"#0c0d0e");
            for (int x : new int[]{46,396}) { v.r(x,42,318,232,20,v.lg(0,42,0,274,Nv.cs("#3a3d42","#2c2f33","#212326","#2a2c30"),new float[]{0,.5f,.5f,1})); v.r(x-4,140,12,34,4,"#8d9198"); v.r(x+310,140,12,34,4,"#8d9198"); }
            v.t(d.wdN(),714,324,28,"#f6f3ea","P6",R); v.t(d.hijY(),46,324,26,"#b9bcc2","P4",L); break;
        case 13:
            v.r(0,0,760,360,0,"#15110f"); band(v,22,56); band(v,282,56); v.t(d.wdN(),720,170,44,"#f3e8d6","K7",R,250); v.t(d.hij(),720,218,34,"#e0566a","K7",R,250); break;
        case 14: sunArc(v,d); break;
        case 15: {
            String[] nm = {d.city,"لندن","نيويورك"};
            for (i=0;i<3;i++) { boolean dy = Nw.dayAt(Nw.TZ[i]); double x = new double[]{506.6,253.3,0}[i]; String bg = i==0?"#ffd95e":i==1?"#ffb48f":"#1b2140", f = i==2?W:"#1b2140";
                v.r(x,0,254,360,0,bg); v.t(nm[i],x+127,88,34,f,"P6",M,220); if (dy) v.sun(x+127,312,10,f); else v.moon(x+127,312,.9,i==2?"#dfe6ff":f); } break; }
        case 16: {
            sky(v,d,440,440); boolean clear = d.code<=2; if (d.day&&clear) { v.o(340,108,96,"#24ffffff"); v.o(340,108,54,"#ffd65c"); } else if (!d.day&&clear) v.moon(340,104,2.7,"#f1f3ff");
            if (d.code!=0||!d.has) v.cloud(270,176,1.7,0xFFFFFFFF); v.cloud(90,120,.8,0xA6FFFFFF);
            if (d.code>=51) for (i=0;i<5;i++) v.ln(222+i*24,226,214+i*24,248,"#cfe9ff",5,true);
            v.t(d.temp(),38,340,150,W,"R3",L); v.t(d.cond(),402,302,30,W,"P6",R,170); v.t(d.city,402,340,24,W,"P4",R,170); v.t(d.hiT(),402,402,25,W,"P5",R); v.t(d.loT(),38,402,25,W,"P5",L); break; }
        case 17: {
            v.r(0,0,440,440,0,"#fbfbfd"); Paint q = v.line(0xFFFFFFFF,30,true); q.setShader(new LinearGradient(60,0,380,0,Nv.cs("#3fa7ff","#59d6a4","#ffd04f","#ff5b3a"),new float[]{0,.45f,.7f,1},Shader.TileMode.CLAMP)); v.arc(220,235,160,145,250,q);
            for (i=0;i<11;i+=2) v.t(""+i*5,220+Nv.px(118,-125+i*25),243+Nv.py(118,-125+i*25),22,"#8a90a0","R5",M);
            double a = -125+250*Math.max(0,Math.min(50,d.t))/50.0; if (d.has) { v.o(220+Nv.px(160,a),235+Nv.py(160,a),24,W); v.o(220+Nv.px(160,a),235+Nv.py(160,a),13,"#1a1d29"); }
            v.t(d.temp(),226,268,98,"#1a1d29","R5",M); v.t(d.cond(),220,342,30,"#1a1d29","P6",M,200); if (d.has) v.t("المحسوسة "+d.feels+"°",220,384,23,"#6d7382","P4",M); break; }
        case 18: hours(v,d); break;
        case 19:
            v.r(0,0,760,360,0,"#10324a"); if (d.dn==0) { v.t("جاري تحميل الطقس",380,190,32,W,"P6",M); break; }
            days(v,d,722,545,478,130,310,100,52,64,"#ffffff",.85,29); break;
        case 20:
            v.r(0,0,440,440,0,"#123c3a"); for (i=0;i<72;i++) v.tk(220,196,i%6!=0?148:140,158,i*5,"#cfeee6",i%6!=0?1.5:4,false);
            v.t("ش",220,97,28,"#ffb35c","P7",M); v.t("شرق",328,205,22,"#cfeee6","P7",M); v.t("ج",220,321,28,"#cfeee6","P7",M); v.t("غرب",112,205,22,"#cfeee6","P7",M);
            if (d.hum>0) { v.path("M0 -100 L15 -66 L-15 -66 Z M0 100 L9 72 L-9 72 Z",220,196,1,d.dir,"#ffb35c"); v.t(""+d.wind,220,212,66,W,"R7",M); v.t("الرطوبة "+d.hum+"%",400,408,25,W,"P5",R); v.t("المطر "+d.rain+"%",40,408,25,W,"P5",L); } else v.t("--",220,212,66,W,"R7",M);
            v.t("كم/س",220,240,20,"#cfeee6","P4",M); break;
        case 21: {
            boolean dy = d.day; v.r(0,0,440,440,0,v.lg(0,0,0,440,dy?Nv.cs("#1f6fc4","#4aa3d8","#f3c48a"):Nv.cs("#141b4d","#5a3f96","#c56f9e"),new float[]{0,.6f,1}));
            if (!dy) for (i=0;i<24;i++) v.o((i*151)%440,(i*67+20)%230,i%4!=0?1.5:2.6,"#b3ffffff");
            v.wx(d.has?d.code:0,dy,340,104,2.1); v.t(d.temp(),36,140,112,W,"R3",L); v.t(d.cond(),40,186,28,W,"P6",L,220);
            Paint q = v.fill(0x2BFFFFFF); v.r(24,226,392,190,30,q); v.r(24,226,392,190,30,v.line(0x59FFFFFF,1.5,false));
            for (i=0;i<4&&d.hn>i*2+2;i++) { int j=i*2+2; double x=360-i*94; v.t(Nd.hour(d.hH[j]),x,272,23,W,"P4",M); v.wx(d.hC[j],d.hD[j],x,320,.95); v.t(d.hT[j]+"°",x+3,384,30,W,"R5",M); } break; }
        case 22:
            v.r(0,0,440,440,0,W); v.t(d.gM(),404,66,42,"#17223b","M7",R); v.t(""+d.gy,36,64,30,"#8b94a7","R3",L); month(v,d,22,118,396,330,"#17223b","#8b94a7","#e0314f",W); break;
        case 23: {
            v.r(0,0,440,440,0,"#28594a"); v.r(66,54,308,352,6,"#d8d6cd"); Paint q=v.fill(0xFFFDFCF7); q.setShadowLayer(8,0,4,0x55000000); v.r(62,48,316,352,6,q);
            v.r(62,48,316,78,6,"#c22f2f"); v.o(130,54,9,"#28594a"); v.o(310,54,9,"#28594a"); v.t(d.gM()+" "+d.gy,220,102,32,W,"P6",M); v.t(""+d.gd,220,290,186,"#1c1c1c","D7",M);
            v.t(d.wdN(),220,340,38,"#c22f2f","M7",M); v.t(d.hm>0?d.hijY()+" هـ":"",220,380,24,"#55554f","P4",M,290); break; }
        case 24:
            v.r(0,0,380,360,0,"#f2ead8"); v.r(380,0,380,360,0,"#0e4a3f"); for (i=0;i<9;i++) v.path("M380 "+i*40+" l20 20 l-20 20 l-20 -20 Z",i%2!=0?"#c79a3c":"#0a352d");
            v.t(d.hM(),585,78,44,"#f2ead8","M7",M,320); v.t(d.hd>0?""+d.hd:"",585,230,160,"#e6bd62","M7",M); v.t(d.hy>0?d.hy+" هـ":"",585,306,30,"#f2ead8","P4",M);
            v.t(d.gM(),175,78,44,"#0e4a3f","M7",M); v.t(""+d.gd,175,230,160,"#0e4a3f","M7",M); v.t(d.gy+" م",175,306,30,"#0e4a3f","P4",M); break;
        case 25:
            v.r(0,0,760,360,0,"#3b2a78"); v.t(d.wdN(),720,72,46,W,"M7",R); v.t(d.hijY(),40,70,28,"#cbbff5","P4",L);
            for (i=0;i<7;i++) { double x=720-i*98-92; boolean on=i==d.wd; java.util.Calendar k=(java.util.Calendar)d.g.clone(); k.add(java.util.Calendar.DAY_OF_MONTH,i-d.wd); int[] h=Wg.hijriOf(k); String f=on?"#3b2a78":W, m=on?"#3b2a78":"#cbbff5";
                v.r(x,120,86,200,43,on?"#ffce54":"#17ffffff"); v.t(Wg.DAYS[i].substring(2),x+43,170,19,m,"P6",M,74); v.t(""+k.get(java.util.Calendar.DAY_OF_MONTH),x+43,238,42,f,"R7",M); if (h!=null) v.t(""+h[2],x+43,288,24,m,"R4",M); } break;
        case 26: moonPhase(v,d); break;
        case 27: {
            v.r(0,0,440,440,0,v.lg(0,0,440,440,Nv.cs("#0b7a75","#2fb39a","#f3cf7a"),new float[]{0,.55f,1})); v.o(360,70,110,"#8cf7dd96"); v.o(60,400,130,"#9907524f"); v.r(34,34,372,372,38,v.fill(0x33FFFFFF)); v.r(34,34,372,372,38,v.line(0x73FFFFFF,1.5,false));
            v.t(d.wdN(),372,96,38,W,"M7",R); v.t(d.gM(),68,94,28,W,"P4",L); v.t(""+d.gd,220,268,180,W,"R7",M); v.ln(68,308,372,308,"#80ffffff",1.5,false); v.t(d.hm>0?d.hijY()+" هـ":"",220,360,30,W,"P6",M,320); break; }
        case 28: full(v,d); break;
        case 29:
            v.r(0,0,760,360,0,"#f0ede6"); v.o(170,180,146,"#1f2a37"); for (i=0;i<12;i++) v.tk(170,180,i%3!=0?124:114,134,i*30,"#f0ede6",i%3!=0?3:7,false);
            v.t(d.wdN(),724,82,52,"#1f2a37","M7",R); v.t(d.gd+" "+d.gM()+" "+d.gy,724,126,28,"#1f2a37","P4",R); v.t(d.hm>0?d.hijY()+" هـ":"",724,164,26,"#7b6f5c","P4",R,372); v.ln(352,194,724,194,"#1f2a37",2,false);
            { String t=d.temp(); v.t(t,724,284,66,"#1f2a37","R5",R); if (d.has) wxDark(v,d,558,262,1.35); }
            v.t(d.nxName+" "+Prayer.hm(d.nxAt),352,250,28,"#1f2a37","P6",L,160); v.t(d.has?"العظمى "+d.hi+"° والصغرى "+d.lo+"°":"",724,334,23,"#7b6f5c","P4",R); break;
        }
    }
    /** الغيم الأبيض ما يبان على خلفية فاتحة، فنحط وراه دائرة */
    static void wxDark(Nv v, Nd d, double x, double y, double s) { v.o(x,y,36*s,"#5b8fb0"); v.wx(d.code,d.day,x,y,s); }
    static void tri(Nv v, double r, int n, double s, String c, double o) { for (int i=0;i<n;i++) v.path("M0 "+(-r-s)+" L"+(s*.62)+" "+(-r)+" L"+(-s*.62)+" "+(-r)+" Z",220,220,1,i*360.0/n+o,c); }
    static void sub(Nv v, double x, double y, double pct, String big, String sm) {
        v.o(x,y,50,"#1d070d"); v.os(x,y,50,"#d9c3a5",2); for (int i=0;i<24;i++) v.tk(x,y,42,47,i*15,"#d9c3a5",1.5,false);
        v.arc(x,y,38,-90,pct*3.6,v.line(Nv.col("#e8b04a"),5,false)); v.t(big,x,y+5,27,W,"D7",M); v.t(sm,x,y+22,13,"#e6d4bb","P4",M);
    }
    static void band(Nv v, double y, double h) {
        v.r(0,y,760,h,0,"#a3182a"); double m=y+h/2;
        for (int i=0;i<20;i++) { v.path("M"+(i*40-20)+" "+m+" l20 "+(-h/2+5)+" l20 "+(h/2-5)+" l-20 "+(h/2-5)+" Z",i%2!=0?"#15110f":"#f3e8d6"); v.path("M"+(i*40-9)+" "+m+" l9 -13 l9 13 l-9 13 Z",i%2!=0?"#f3e8d6":"#a3182a"); }
        v.r(0,y-9,760,5,0,"#f3e8d6"); v.r(0,y+h+4,760,5,0,"#f3e8d6");
    }
    static void sunArc(Nv v, Nd d) {
        boolean dy = d.now>=d.rise&&d.now<d.set; v.r(0,0,760,360,0,v.lg(0,0,0,360,dy?Nv.cs("#0d3f5c","#1b7c8c"):Nv.cs("#0b1230","#2b3a72"),null));
        double t = dy ? (d.now-d.rise)*1.0/(d.set-d.rise) : d.now<d.rise ? 1-(d.rise-d.now)/(86400000.0-(d.set-d.rise)) : (d.now-d.set)/(86400000.0-(d.set-d.rise)); t=Math.max(.02,Math.min(.98,t));
        for (int i=1;i<54;i++) { double q=i/54.0; if (q>t) v.o(700-q*640,232-Math.sin(q*Math.PI)*176,2,"#66ffffff"); }
        Path p=new Path(); for (int i=0;i<=30;i++) { double q=t*i/30; float X=(float)(700-q*640),Y=(float)(232-Math.sin(q*Math.PI)*176); if (i==0) p.moveTo(X,Y); else p.lineTo(X,Y); }
        String c=dy?"#ffd166":"#cdd6ff"; v.c.drawPath(p,v.line(Nv.col(c),6,true)); double X=700-t*640,Y=232-Math.sin(t*Math.PI)*176; v.o(X,Y,32,dy?"#47ffd166":"#47cdd6ff"); if (dy) v.o(X,Y,19,c); else { v.o(X,Y,22,"#1a2450"); v.moon(X,Y,.95,c); }
        v.ln(40,234,720,234,"#66ffffff",2,false); v.t(dy?"الشروق":"الغروب",712,276,23,"#cfe9ec","P4",R); v.t(Prayer.hm(dy?d.rise:d.set),712,314,32,W,"R5",R); v.t(dy?"الغروب":"الشروق",48,276,23,"#cfe9ec","P4",L); v.t(Prayer.hm(dy?d.set:d.rise),48,314,32,W,"R5",L);
        v.t(d.wdN()+" "+d.gd+" "+d.gM(),380,298,27,W,"P6",M,440);
    }
    static int[] skyCol(Nd d) {
        if (!d.day) return d.code>=3?Nv.cs("#1b2338","#4a5674"):Nv.cs("#0f1a44","#3b4f94");
        if (d.code==45||d.code==48) return Nv.cs("#74808c","#b9c1c6"); if (d.code>=51) return Nv.cs("#3f566e","#8ba3b8"); if (d.code==3) return Nv.cs("#56789a","#a9c3d6");
        return Nv.cs("#1f7fe0","#7cc6f0");
    }
    static void sky(Nv v, Nd d, double w, double h) { v.r(0,0,w,h,0,v.lg(0,0,0,h,skyCol(d),null)); }
    static void hours(Nv v, Nd d) {
        v.r(0,0,760,360,0,"#1c1b3a"); v.t(d.city,722,58,28,W,"P6",R,360); v.t(d.temp(),38,62,46,W,"R5",L);
        if (d.hn<13) { v.t("جاري تحميل الطقس",380,210,32,W,"P6",M); return; }
        int mn=99,mx=-99; for (int i=0;i<7;i++) { mn=Math.min(mn,d.hT[i*2]); mx=Math.max(mx,d.hT[i*2]); } double k=102.0/Math.max(6,mx-mn); Path p=new Path(); float[] X=new float[7],Y=new float[7];
        for (int i=0;i<7;i++) { X[i]=698-i*106; Y[i]=(float)(228-(d.hT[i*2]-mn)*k*.82); if (i==0) p.moveTo(X[0],Y[0]); else { float m=(X[i]+X[i-1])/2; p.cubicTo(m,Y[i-1],m,Y[i],X[i],Y[i]); } }
        Path f=new Path(p); f.lineTo(X[6],296); f.lineTo(X[0],296); f.close(); v.c.drawPath(f,v.lg(0,130,0,296,Nv.cs("#8cffb84d","#00ffb84d"),null)); v.c.drawPath(p,v.line(Nv.col("#ffb84d"),5,true));
        for (int i=0;i<7;i++) { v.o(X[i],Y[i],i>0?6:10,i>0?"#ffb84d":W); v.t(d.hT[i*2]+"°",X[i]+3,Y[i]-20,25,W,"R5",M); v.wx(d.hC[i*2],d.hD[i*2],X[i],272,.72); v.t(Nd.hour(d.hH[i*2]),X[i],332,22,"#b8b6dc","P4",M); }
    }
    static void days(Nv v, Nd d, double xn, double xi, double xh, double x0, double bw, double xl, double y0, double dy, String col, double is, double ts) {
        int a=99,b=-99; for (int i=0;i<d.dn;i++) { a=Math.min(a,d.dLo[i]); b=Math.max(b,d.dHi[i]); } double k=bw/Math.max(1,b-a);
        for (int i=0;i<d.dn;i++) { double y=y0+i*dy; v.t(i==0?"اليوم":Wg.DAYS[(d.wd+i)%7],xn,y+10,ts,col,i==0?"P7":"P5",R); v.wx(d.dC[i],true,xi,y,is); v.t(d.dLo[i]+"°",xl,y+10,ts-1,"#ccffffff","R4",M); v.t(d.dHi[i]+"°",xh,y+10,ts-1,col,"R5",M);
            v.r(x0,y-6,bw,12,6,"#30ffffff"); double s=x0+(d.dLo[i]-a)*k; v.r(s,y-6,Math.max(12,(d.dHi[i]-d.dLo[i])*k),12,6,v.lg(x0,0,x0+bw,0,Nv.cs("#6cc4ff","#ffbb48"),null)); }
    }
    /** شبكة الشهر، والأسبوع يبدأ من الأحد */
    static void month(Nv v, Nd d, double x, double y, double w, double h, String fg, String mu, String ac, String at) {
        double cw=w/7; for (int i=0;i<7;i++) v.t(WS[i],x+w-cw*(i+.5),y,20,mu,"P6",M);
        java.util.Calendar k=(java.util.Calendar)d.g.clone(); k.set(java.util.Calendar.DAY_OF_MONTH,1); int f=k.get(java.util.Calendar.DAY_OF_WEEK)-1, n=k.getActualMaximum(java.util.Calendar.DAY_OF_MONTH), rows=(f+n+6)/7; double rh=Math.min(h/5.8,h/(rows+.3)); double sz=Math.min(24,rh*.46);
        for (int i=0;i<n;i++) { int p=i+f,c=p%7,r=p/7; double cx=x+w-cw*(c+.5),cy=y+rh*(r+1); boolean on=i+1==d.gd; if (on) v.r(cx-22,cy-sz*.37-20,44,40,12,ac); v.t(""+(i+1),cx,cy,sz,on?at:c==5?ac:fg,on?"R7":"R4",M); }
    }
    static void moonPhase(Nv v, Nd d) {
        v.r(0,0,440,440,0,"#0a1330"); for (int i=0;i<46;i++) v.o((i*137)%440,(i*89+30)%440,i%5!=0?1.2:2.2,v.fill(((int)(255*(.3+(i%4)*.15))<<24)|0xFFFFFF));
        double cx=220,cy=170,r=112; int day=d.hd>0?d.hd:15; double ph=Math.max(0,Math.min(1,(day-.5)/29.5)), k=Math.cos(2*Math.PI*ph); boolean fullM=day>=13&&day<=16;
        v.o(cx,cy,r+20,"#14fff6cf"); v.o(cx,cy,r,"#1b2648"); Path p=new Path(); RectF o=new RectF((float)(cx-r),(float)(cy-r),(float)(cx+r),(float)(cy+r));
        if (day>=14&&day<=15) p.addCircle((float)cx,(float)cy,(float)r,Path.Direction.CW);
        else { boolean wax=ph<.5; float e=(float)(r*Math.abs(k)); p.arcTo(o,wax?-90:90,180,true); RectF q=new RectF((float)cx-e,o.top,(float)cx+e,o.bottom); boolean cres=k>0; p.arcTo(q,wax?90:-90,cres?-180:180,false); p.close(); }
        v.c.save(); v.c.drawPath(p,v.rg(cx-22,cy-34,r*1.35,Nv.cs("#fffbe9","#d8cfae"),null)); v.c.clipPath(p);
        double[][] a={{180,130,20},{250,150,14},{215,205,26},{275,205,11},{160,190,10},{230,105,9}}; for (double[] q:a) v.o(q[0],q[1],q[2],"#66b9ae88"); v.c.restore();
        String nm=day<=3?"هلال":day<=6?"هلال متزايد":day<=8?"التربيع الأول":day<=12?"أحدب متزايد":fullM?"بدر":day<=20?"أحدب متناقص":day<=23?"التربيع الأخير":day<=28?"هلال متناقص":"محاق";
        v.t(d.hij(),220,348,44,W,"M7",M,380); v.t(nm,220,392,25,"#b7c1ea","P4",M);
    }
    static void full(Nv v, Nd d) {
        v.r(0,0,760,760,0,"#e6ebef"); v.r(0,0,760,270,0,v.lg(0,0,0,270,skyCol(d),null)); v.wx(d.code,d.day,110,82,1.9); v.t(d.wdN()+" "+d.gd+" "+d.gM(),722,215,32,W,"P6",R,440); v.t(d.temp(),38,190,66,W,"R5",L); v.t(d.city,38,232,24,W,"P4",L,230);
        v.r(24,294,440,344,26,W); month(v,d,38,336,412,285,"#17223b","#8b94a7","#c22f4a",W);
        v.r(484,294,252,162,26,"#0e4a3f"); v.t(d.hm>0?d.hM()+" "+d.hy:"",610,346,26,"#e6bd62","M6",M,220); v.t(d.hd>0?""+d.hd:"",610,430,76,W,"M7",M);
        v.r(484,476,252,162,26,"#ffce54"); v.t(d.evName,610,524,25,"#3a2a00","P6",M,220);
        if (d.evDays>2) { v.t(""+d.evDays,632,604,76,"#3a2a00","R9",M); v.t(d.unit(d.evDays),d.evDays>99?552:572,600,25,"#3a2a00","P4",R); } else v.t(d.evLeft(),610,594,d.evDays<0?22:44,"#3a2a00","P7",M,220);
        v.r(24,658,712,80,26,"#17223b"); for (int i=0;i<5;i++) { double x=665-i*142; if (i==d.nx) v.r(x-64,666,128,64,20,"#2f7fa8"); v.t(i==1&&d.wd==5?"الجمعة":Prayer.NAMES[i],x,692,20,W,"P4",M); v.t(Prayer.hm(d.pr[i]),x,720,24,W,"R7",M); }
    }
}
