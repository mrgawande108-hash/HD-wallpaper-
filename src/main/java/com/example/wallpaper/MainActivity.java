package com.example.wallpaper;

import android.app.*;
import android.os.Bundle;
import android.graphics.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout list = column();
        try {
            for (String folder : getAssets().list("")) {
                if (!hasPhoto(folder)) continue;
                Button b = new Button(this);
                b.setText(folder.replace('_', ' '));
                b.setTextSize(22);
                b.setOnClickListener(x -> section(folder));
                list.addView(b, new LinearLayout.LayoutParams(-1, 250));
            }
        } catch (IOException e) {
            toast("Sections load nahi hue");
        }
        setContentView(scroll(list));
    }

    boolean isPhoto(String name) {
        String n = name.toLowerCase();
        return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png");
    }

    boolean hasPhoto(String folder) throws IOException {
        for (String f : getAssets().list(folder)) if (isPhoto(f)) return true;
        return false;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    ScrollView scroll(View v) {
        ScrollView s = new ScrollView(this);
        s.addView(v);
        return s;
    }

    Dialog screen(View v) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.setContentView(v);
        d.show();
        return d;
    }

    void section(String folder) {
        LinearLayout list = column();
        try {
            for (String f : getAssets().list(folder)) {
                if (!isPhoto(f)) continue;
                String path = folder + "/" + f;
                ImageView v = new ImageView(this);
                v.setImageBitmap(load(path, 600));
                v.setScaleType(ImageView.ScaleType.CENTER_CROP);
                v.setPadding(8, 8, 8, 8);
                v.setOnClickListener(x -> open(path));
                list.addView(v, new LinearLayout.LayoutParams(-1, 700));
            }
            screen(scroll(list));
        } catch (IOException e) {
            toast("Photos load nahi hui");
        }
    }

    Bitmap load(String path, int width) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getAssets().open(path)) { BitmapFactory.decodeStream(in, null, o); }
        o.inSampleSize = 1;
        while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        try (InputStream in = getAssets().open(path)) { return BitmapFactory.decodeStream(in, null, o); }
    }

    void open(String path) {
        try {
            Bitmap photo = load(path, 1080);
            FrameLayout frame = new FrameLayout(this);
            ImageView v = new ImageView(this);
            v.setImageBitmap(photo);
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(v);
            Button b = new Button(this);
            b.setText("Wallpaper lagayein");
            b.setOnClickListener(x -> set(photo));
            frame.addView(b, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            screen(frame);
        } catch (IOException e) {
            toast("Photo nahi khuli");
        }
    }

    void set(Bitmap p) {
        DisplayMetrics m = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        float ratio = (float) m.widthPixels / m.heightPixels;
        int w = Math.min(p.getWidth(), Math.round(p.getHeight() * ratio));
        int h = Math.min(p.getHeight(), Math.round(p.getWidth() / ratio));
        Bitmap cut = Bitmap.createBitmap(p, (p.getWidth() - w) / 2, (p.getHeight() - h) / 2, w, h);
        try {
            WallpaperManager.getInstance(this).setBitmap(cut);
            toast("Wallpaper lag gaya");
        } catch (IOException e) {
            toast("Wallpaper nahi laga");
        }
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
