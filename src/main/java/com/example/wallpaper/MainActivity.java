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
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        try {
            for (String name : getAssets().list("")) {
                String n = name.toLowerCase();
                if (!(n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))) continue;
                ImageView v = new ImageView(this);
                v.setImageBitmap(load(name, 600));
                v.setScaleType(ImageView.ScaleType.CENTER_CROP);
                v.setPadding(8, 8, 8, 8);
                v.setOnClickListener(x -> open(name));
                list.addView(v, new LinearLayout.LayoutParams(-1, 700));
            }
        } catch (IOException e) {
            toast("Photos load nahi hui");
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
    }

    Bitmap load(String name, int width) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getAssets().open(name)) { BitmapFactory.decodeStream(in, null, o); }
        o.inSampleSize = 1;
        while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        try (InputStream in = getAssets().open(name)) { return BitmapFactory.decodeStream(in, null, o); }
    }

    void open(String name) {
        try {
            Bitmap photo = load(name, 1080);
            Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            FrameLayout frame = new FrameLayout(this);
            ImageView v = new ImageView(this);
            v.setImageBitmap(photo);
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(v);
            Button b = new Button(this);
            b.setText("Wallpaper lagayein");
            b.setOnClickListener(x -> set(photo));
            frame.addView(b, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            d.setContentView(frame);
            d.show();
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
