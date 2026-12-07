package com.sonora.studio;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(9, 11, 14);
    private static final int PANEL = Color.rgb(22, 26, 32);
    private static final int PANEL_LIGHT = Color.rgb(31, 36, 44);
    private static final int GOLD = Color.rgb(245, 197, 66);
    private static final int WHITE = Color.rgb(246, 247, 249);
    private static final int MUTED = Color.rgb(160, 168, 179);
    private LinearLayout root, content;
    private int selectedImages = 0;
    private Uri selectedAudio;
    private Uri selectedVoiceSample;
    private boolean voicePermissionConfirmed;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        showHome();
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable bg(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void gap(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void setup(String active) {
        root = vertical();
        root.setBackgroundColor(Color.TRANSPARENT);

        FrameLayout screen = new FrameLayout(this);
        ImageView studioBackground = new ImageView(this);
        studioBackground.setImageResource(R.drawable.sonora_studio_bg);
        studioBackground.setScaleType(ImageView.ScaleType.CENTER_CROP);
        screen.addView(studioBackground, new FrameLayout.LayoutParams(-1, -1));
        View shade = new View(this);
        shade.setBackgroundColor(0x66070A0D);
        screen.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        screen.addView(root, new FrameLayout.LayoutParams(-1, -1));
        setContentView(screen);

        LinearLayout header = horizontal();
        header.setPadding(dp(22), dp(12), dp(22), dp(12));
        TextView logo = label("SONORA", 25, GOLD, true);
        header.addView(logo, new LinearLayout.LayoutParams(0, -2, 1));
        TextView beta = label("BETA VERSION", 10, MUTED, true);
        beta.setLetterSpacing(0.13f);
        header.addView(beta);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = vertical();
        content.setPadding(dp(20), dp(12), dp(20), dp(40));
        scroll.setClipToPadding(false);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = horizontal();
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        nav.setBackgroundColor(0xE6101318);
        String[] names = {"⌂  Home", "♫  Music", "▣  Video", "▤  Library"};
        Runnable[] actions = {this::showHome, this::showMusic, this::showVideo, this::showLibrary};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView item = label(names[i], 11, active.equals(names[i]) ? GOLD : MUTED, true);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(2), dp(10), dp(2), dp(10));
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> actions[index].run());
        }
        root.addView(nav);

        // Android 15/16 edge-to-edge: reserve status/navigation bar space.
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(dp(22), dp(12) + systemBars.top, dp(22), dp(12));
            nav.setPadding(dp(8), dp(8), dp(8), dp(8) + systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void pageIntro(String eyebrow, String title, String subtitle) {
        TextView overline = label(eyebrow.toUpperCase(), 10, GOLD, true);
        overline.setLetterSpacing(0.16f);
        content.addView(overline);
        gap(content, 9);
        content.addView(label(title, 28, WHITE, true));
        if (subtitle != null) {
            gap(content, 7);
            content.addView(label(subtitle, 14, MUTED, false));
        }
        gap(content, 22);
    }

    private LinearLayout featureCard(String symbol, String title, String description, Runnable click) {
        LinearLayout card = vertical();
        card.setPadding(dp(16), dp(17), dp(14), dp(17));
        card.setBackground(bg(PANEL, 18, Color.rgb(47, 53, 62)));
        card.addView(label(symbol, 25, GOLD, true));
        gap(card, 14);
        card.addView(label(title, 16, WHITE, true));
        gap(card, 5);
        card.addView(label(description, 12, MUTED, false));
        card.setOnClickListener(v -> click.run());
        return card;
    }

    private void showHome() {
        setup("⌂  Home");
        pageIntro("YOUR CREATIVE SPACE", "Make something\nthat sounds like you.", "A saját zenéd. A saját vizuális világod. Egyetlen stúdióban.");

        LinearLayout hero = vertical();
        hero.setPadding(dp(18), dp(19), dp(18), dp(19));
        hero.setBackground(bg(Color.rgb(38, 34, 23), 18, Color.rgb(111, 87, 34)));
        hero.addView(label("SONORA AI STUDIO", 11, GOLD, true));
        gap(hero, 9);
        hero.addView(label("Ötletből hangzás.\nHangzásból klip.", 22, WHITE, true));
        gap(hero, 8);
        hero.addView(label("Alkosd meg a saját világodat.", 13, MUTED, false));
        content.addView(hero);

        gap(content, 24);
        content.addView(label("STUDIO", 11, MUTED, true));
        gap(content, 12);
        LinearLayout first = horizontal();
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1);
        left.setMargins(0, 0, dp(7), 0);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
        right.setMargins(dp(7), 0, 0, 0);
        first.addView(featureCard("♫", "Music Studio", "Zene és hangprofil", this::showMusic), left);
        first.addView(featureCard("▣", "Video Studio", "Klip és lip-sync", this::showVideo), right);
        content.addView(first);
        gap(content, 12);
        LinearLayout second = horizontal();
        second.addView(featureCard("♫", "My Songs", "Elkészült zenéid", this::showLibrary), left);
        second.addView(featureCard("▶", "My Videos", "Elmentett videóid", this::showLibrary), right);
        content.addView(second);

        gap(content, 24);
        content.addView(label("MAKING ROOM FOR YOUR SOUND", 10, MUTED, true));
        gap(content, 7);
        content.addView(label("A zene- és videógeneráló motor integrációja folyamatban.", 12, MUTED, false));
    }

    private void section(String title, String helper) {
        TextView t = label(title.toUpperCase(), 11, GOLD, true);
        t.setLetterSpacing(0.1f);
        content.addView(t);
        if (helper != null) {
            gap(content, 6);
            content.addView(label(helper, 12, MUTED, false));
        }
        gap(content, 10);
    }

    private EditText input(String hint, int lines) {
        EditText e = new EditText(this);
        e.setTextColor(WHITE);
        e.setHintTextColor(Color.rgb(128, 137, 149));
        e.setHint(hint);
        e.setTextSize(14);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        e.setBackground(bg(PANEL_LIGHT, 12, Color.rgb(57, 64, 74)));
        e.setMinLines(lines);
        e.setGravity(Gravity.TOP | Gravity.START);
        content.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    private void primaryButton(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(BG);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackground(bg(GOLD, 12, 0));
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setOnClickListener(v -> action.run());
        content.addView(b, new LinearLayout.LayoutParams(-1, dp(50)));
    }

    private void showMusic() {
        setup("♫  Music");
        pageIntro("MUSIC STUDIO", "Build your sound.", "Állítsd össze a zenei ötletedet. A generálómotor még nincs csatlakoztatva.");
        section("Track title", null);
        input("Pl. Éjféli város", 1);
        gap(content, 16);
        section("Your prompt", "Hangzás, hangulat, tempó és előadás.");
        input("Magyar trap, feszes dobok, mély 808, agresszív refrén, 100 BPM…", 4);
        gap(content, 16);
        section("Genre & direction", null);
        input("Trap / Rap  •  Reggaeton  •  Afrobeat", 1);
        gap(content, 16);
        section("Tempo", "Állítsd be a dal tempóját.");
        TextView bpm = label("100 BPM", 18, WHITE, true);
        content.addView(bpm);
        SeekBar tempo = new SeekBar(this);
        tempo.setMax(140);
        tempo.setProgress(40);
        tempo.setProgressTintList(ColorStateList.valueOf(GOLD));
        tempo.setThumbTintList(ColorStateList.valueOf(GOLD));
        content.addView(tempo);
        tempo.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) { bpm.setText((60 + p) + " BPM"); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        gap(content, 16);
        section("Voice profile", "Saját hangprofil csak a saját vagy engedéllyel használt hanggal készülhet.");
        content.addView(label("Default vocal  •  Rap / singing profile planned", 13, MUTED, false));
        gap(content, 8);
        CheckBox consent = new CheckBox(this);
        consent.setText("Megerősítem, hogy a hangminta az enyém, vagy rendelkezem a tulajdonos kifejezett engedélyével.");
        consent.setTextColor(WHITE);
        consent.setTextSize(12);
        consent.setButtonTintList(ColorStateList.valueOf(GOLD));
        consent.setChecked(voicePermissionConfirmed);
        consent.setOnCheckedChangeListener((button, checked) -> voicePermissionConfirmed = checked);
        content.addView(consent);
        gap(content, 8);
        primaryButton("HANGMINTA KIVÁLASZTÁSA", this::pickVoiceSample);
        if (selectedVoiceSample != null) {
            gap(content, 6);
            content.addView(label("Hangminta kiválasztva – még nincs feltöltve vagy tanítva", 12, GOLD, true));
        }
        gap(content, 20);
        primaryButton("GENERÁLÁS  •  MOTOR INTEGRÁCIÓ ALATT", () -> Toast.makeText(this, "A zene-generáló motor még nincs csatlakoztatva.", Toast.LENGTH_LONG).show());
        gap(content, 10);
        primaryButton("SAJÁT HANGFÁJL KIVÁLASZTÁSA", this::pickAudio);
        if (selectedAudio != null) {
            gap(content, 8);
            content.addView(label("Hangfájl kiválasztva", 12, GOLD, true));
        }
    }

    private void pickVoiceSample() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("audio/*");
        try { startActivityForResult(Intent.createChooser(intent, "Saját / engedélyezett hangminta kiválasztása"), 23); }
        catch (Exception ex) { Toast.makeText(this, "A fájlválasztó nem nyitható meg.", Toast.LENGTH_SHORT).show(); }
    }

    private void pickAudio() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("audio/*");
        try { startActivityForResult(Intent.createChooser(intent, "Hangfájl kiválasztása"), 21); }
        catch (Exception ex) { Toast.makeText(this, "A fájlválasztó nem nyitható meg.", Toast.LENGTH_SHORT).show(); }
    }

    private void showVideo() {
        setup("▣  Video");
        pageIntro("VIDEO STUDIO", "Turn sound into visuals.", "Klipkoncepció, képek és jelenetek. A videógenerálás még nincs bekötve.");
        section("Video concept", "Írd le a klip hangulatát és képi világát.");
        input("Éjszakai város, neonfények, filmszerű kameramozgás, füstből előtűnő felirat…", 4);
        gap(content, 16);
        section("Visual style", null);
        input("Cinematic  •  Anime  •  Realistic  •  Dreamwave", 1);
        gap(content, 16);
        section("Your images", "Legfeljebb 30 referencia kép.");
        content.addView(label(selectedImages + " / 30 kép kiválasztva", 13, WHITE, true));
        gap(content, 10);
        primaryButton("KÉPEK HOZZÁADÁSA", () -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            try { startActivityForResult(Intent.createChooser(intent, "Képek kiválasztása"), 22); }
            catch (Exception ex) { Toast.makeText(this, "A galéria nem nyitható meg.", Toast.LENGTH_SHORT).show(); }
        });
        gap(content, 18);
        section("Maximum duration", "A tervezett felső határ 5 perc.");
        content.addView(label("05:00", 23, WHITE, true));
        gap(content, 20);
        primaryButton("VIDEÓ KÉSZÍTÉSE  •  FEJLESZTÉS ALATT", () -> Toast.makeText(this, "A videógeneráló motor még nincs csatlakoztatva.", Toast.LENGTH_LONG).show());
    }

    private void showLibrary() {
        setup("▤  Library");
        pageIntro("YOUR LIBRARY", "Your work, in one place.", "Az elkészült zenék és videók külön gyűjteménye.");
        section("MY SONGS", null);
        emptyState("♫", "Még nincs mentett zenéd.", "A generálás és mentés összekötése után itt jelennek meg a dalaid.");
        gap(content, 16);
        section("MY VIDEOS", null);
        emptyState("▣", "Még nincs mentett videód.", "Az elkészült klipek itt lesznek lejátszhatók és letölthetők.");
    }

    private void emptyState(String symbol, String title, String description) {
        LinearLayout box = vertical();
        box.setPadding(dp(16), dp(17), dp(16), dp(17));
        box.setBackground(bg(PANEL, 14, Color.rgb(45, 52, 61)));
        box.addView(label(symbol, 24, GOLD, true));
        gap(box, 8);
        box.addView(label(title, 14, WHITE, true));
        gap(box, 5);
        box.addView(label(description, 12, MUTED, false));
        content.addView(box);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == 21 && data.getData() != null) {
            selectedAudio = data.getData();
            showMusic();
        } else if (requestCode == 23 && data.getData() != null) {
            selectedVoiceSample = data.getData();
            showMusic();
        } else if (requestCode == 22) {
            if (data.getClipData() != null) selectedImages = Math.min(30, data.getClipData().getItemCount());
            else if (data.getData() != null) selectedImages = 1;
            showVideo();
        }
    }
}
