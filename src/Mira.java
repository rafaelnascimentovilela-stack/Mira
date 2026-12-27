
package com.exemplo.mira;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Mira extends Activity {
    static final int[] CORES = {Color.GREEN, Color.RED, Color.CYAN, Color.YELLOW, Color.WHITE};
    static final String[] NOMES = {"Verde", "Vermelho", "Ciano", "Amarelo", "Branco"};
    int cor = 0, tam = 40;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences p = getSharedPreferences("mira", 0);
        cor = p.getInt("cor", 0);
        tam = p.getInt("tam", 40);

        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(60, 60, 60, 60);

        Button bCor = botao(l, "Cor: " + NOMES[cor]);
        bCor.setOnClickListener(v -> {
            cor = (cor + 1) % CORES.length;
            bCor.setText("Cor: " + NOMES[cor]);
            p.edit().putInt("cor", cor).apply();
        });

        TextView t = new TextView(this);
        t.setText("Tamanho da mira");
        l.addView(t);

        SeekBar s = new SeekBar(this);
        s.setMax(100);
        s.setProgress(tam);
        l.addView(s, new LinearLayout.LayoutParams(-1, -2));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int v, boolean u) {
                tam = Math.max(10, v);
                p.edit().putInt("tam", tam).apply();
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });

        botao(l, "LIGAR MIRA").setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            Intent i = new Intent(this, Overlay.class);
            stopService(i);
            startForegroundService(i);
        });

        botao(l, "DESLIGAR").setOnClickListener(v ->
                stopService(new Intent(this, Overlay.class)));

        setContentView(l);
    }

    Button botao(LinearLayout l, String texto) {
        Button b = new Button(this);
        b.setText(texto);
        l.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    public static class Overlay extends Service {
        View mira;

        @Override
        public IBinder onBind(Intent i) {
            return null;
        }

        @Override
        public void onCreate() {
            super.onCreate();
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(
                    "m", "Mira", NotificationManager.IMPORTANCE_LOW));
            startForeground(1, new Notification.Builder(this, "m")
                    .setContentTitle("Mira ligada")
                    .setSmallIcon(android.R.drawable.ic_menu_compass)
                    .setContentIntent(PendingIntent.getActivity(this, 0,
                            new Intent(this, Mira.class), PendingIntent.FLAG_IMMUTABLE))
                    .build());

            SharedPreferences p = getSharedPreferences("mira", 0);
            final int cor = CORES[p.getInt("cor", 0)];
            final int tam = p.getInt("tam", 40) + 10;
            final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
            tinta.setColor(cor);
            tinta.setStrokeWidth(4);

            mira = new View(this) {
                @Override
                protected void onDraw(Canvas c) {
                    float m = getWidth() / 2f, g = m / 3;
                    c.drawLine(0, m, m - g, m, tinta);
                    c.drawLine(m + g, m, getWidth(), m, tinta);
                    c.drawLine(m, 0, m, m - g, tinta);
                    c.drawLine(m, m + g, m, getWidth(), tinta);
                    c.drawCircle(m, m, 3, tinta);
                }
            };

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    tam, tam,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER;
            lp.alpha = 0.8f;
            if (Build.VERSION.SDK_INT >= 28) {
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            getSystemService(WindowManager.class).addView(mira, lp);
        }

        @Override
        public void onDestroy() {
            if (mira != null) getSystemService(WindowManager.class).removeView(mira);
            super.onDestroy();
        }
    }
}
