package com.example.wallpaper;

import android.app.*;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.URL;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class MainActivity extends Activity {
    static final String REPO = "mrgawande108-hash/HD-wallpaper-";
    static final String FOLDER = "src/main/assets/";
        static final String FORM = "https://docs.google.com/forms/d/e/1FAIpQLSduUnjT99BZjW5f2cgp32IZLxO3bJPsQGtq51omN78ccZrfCA/viewform";

    final ExecutorService pool = Executors.newFixedThreadPool(3);
    final Map<String, List<String[]>> sections = new TreeMap<>();
    LinearLayout home;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);        File log = new File(getFilesDir(), "crash.txt");
        if (log.exists()) {
            TextView t = new TextView(this);
            try (Scanner s = new Scanner(log)) {
                t.setText(s.useDelimiter("\\A").next());
            } catch (Exception e) {
                t.setText("Error file nahi padhi gayi");
            }
            log.delete();
            setContentView(scroll(t));
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler((th, e) -> {
            try (PrintStream p = new PrintStream(log)) {
                e.printStackTrace(p);
            } catch (IOException x) {
            }
            System.exit(1);
        });
        home = column();
        setContentView(scroll(home));
        refresh();
    }
    void checkUpdate() {
        pool.execute(() -> {
            try (Scanner s = new Scanner(new URL("https://api.github.com/repos/" + REPO + "/releases/latest").openStream(), "UTF-8")) {
                JSONObject r = new JSONObject(s.useDelimiter("\\A").next());
                int latest = Integer.parseInt(r.getString("tag_name").substring(1));
                if (latest <= getPackageManager().getPackageInfo(getPackageName(), 0).versionCode) return;
                String link = r.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
                runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle("Naya update aaya hai")
                        .setPositiveButton("Update karein", (d, i) -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))))
                        .setNegativeButton("Baad mein", null)
                        .show());
            } catch (Exception e) {
                // update check na ho to app chalta rahega
            }
        });
    }
    void refresh() {
        home.removeAllViews();
        button(home, "⚙ Settings", v -> settings());
        TextView wait = new TextView(this);
        wait.setText("Load ho raha hai...");
        home.addView(wait);
        pool.execute(() -> {
            File saved = new File(getFilesDir(), "list.json");
            try {
                download("https://api.github.com/repos/" + REPO + "/git/trees/main?recursive=1", saved);
            } catch (IOException e) {
                // internet na ho to purani list chalegi
            }
            try (Scanner s = new Scanner(saved, "UTF-8")) {
                JSONArray tree = new JSONObject(s.useDelimiter("\\A").next()).getJSONArray("tree");
                Map<String, List<String[]>> found = new TreeMap<>();
                for (int i = 0; i < tree.length(); i++) {
                    JSONObject item = tree.getJSONObject(i);
                    String path = item.getString("path");
                    String low = path.toLowerCase();
                    if (!path.startsWith(FOLDER) || !(low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png"))) continue;
                    String rest = path.substring(FOLDER.length());
                    int cut = rest.indexOf('/');
                    String name = cut < 0 ? "Aur Photos" : rest.substring(0, cut).replace('_', ' ');
                    if (!found.containsKey(name)) found.put(name, new ArrayList<>());
                    found.get(name).add(new String[]{path, item.getString("sha")});
                }
                runOnUiThread(() -> {
                    sections.clear();
                    sections.putAll(found);
                    home.removeView(wait);
                    for (String name : sections.keySet()) button(home, name, v -> section(name));
                });
            } catch (Exception e) {
                runOnUiThread(() -> wait.setText("Load nahi hua. Internet check karein."));
            }
        });
    }

    void download(String link, File to) throws IOException {
        File temp = File.createTempFile("temp", null, getCacheDir());
        try (InputStream in = new URL(link).openStream(); OutputStream out = new FileOutputStream(temp)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        }
        if (!temp.renameTo(to)) throw new IOException();
    }

    interface Done { void use(Bitmap b); }

    void photo(String[] item, int width, Done done) {
        pool.execute(() -> {
            try {
                File file = new File(getCacheDir(), item[1]);
                if (!file.exists())
                    download("https://raw.githubusercontent.com/" + REPO + "/main/" + Uri.encode(item[0], "/"), file);
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(file.getPath(), o);
                o.inSampleSize = 1;
                while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2;
                o.inJustDecodeBounds = false;
                Bitmap b = BitmapFactory.decodeFile(file.getPath(), o);
                if (b != null) runOnUiThread(() -> done.use(b));
            } catch (IOException e) {
                runOnUiThread(() -> toast("Photo load nahi hui"));
            }
        });
    }

        void section(String name) {
        List<String[]> items = sections.get(name);
        FrameLayout frame = new FrameLayout(this);
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(v, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        frame.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        final int[] index = {0};
        final Bitmap[] current = {null};
        Runnable show = () -> {
            current[0] = null;
            v.setImageBitmap(null);
            int wanted = index[0];
            photo(items.get(wanted), 1080, b -> {
                if (wanted != index[0]) return;
                current[0] = b;
                v.setImageBitmap(b);
            });
        };
        String[] labels = {"Pichla", "Wallpaper lagayein", "Agla"};
        for (int i = 0; i < 3; i++) {
            int step = i - 1;
            Button button = new Button(this);
            button.setText(labels[i]);
            button.setOnClickListener(x -> {
                if (step != 0) {
                    index[0] = (index[0] + step + items.size()) % items.size();
                    show.run();
                } else if (current[0] != null) {
                    set(current[0]);
                }
            });
            bar.addView(button);
        }
        show.run();
        screen(frame);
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

    void settings() {
        String[] options = {"Nayi photos check karein", "Feedback bhejein", "App ke baare mein"};
        new AlertDialog.Builder(this).setTitle("Settings").setItems(options, (d, i) -> {
            if (i == 0) refresh();
            else if (i == 2) toast("HD Wallpaper - Shubham G");
            else if (FORM.isEmpty()) toast("Feedback jaldi aayega");
            else startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(FORM)));
        }).show();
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

    void screen(View v) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.setContentView(v);
        d.show();
    }

    void button(LinearLayout parent, String text, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setOnClickListener(click);
        parent.addView(b, new LinearLayout.LayoutParams(-1, 200));
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
