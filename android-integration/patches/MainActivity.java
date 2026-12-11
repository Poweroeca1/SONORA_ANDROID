package com.sonora.studio;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int MAX_SECONDS = 300;
    private final ArrayList<Uri> imageUris = new ArrayList<>();
    private Uri audioUri;
    private LinearLayout root, imageList;
    private EditText titleInput, musicPrompt, lyricInput, visualPrompt, backendUrlInput;
    private TextView audioLabel, imagesLabel, lengthLabel, statusLabel, songLengthLabel;
    private SeekBar lengthSeek, songLengthSeek;
    private Spinner genreSpinner, styleSpinner;
    private CheckBox instrumentalCheck;
    private int chosenLength = MAX_SECONDS;
    private int chosenSongLength = 180;
    private MusicJobApiClient musicJobClient;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
    }

    private int dp(float x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawableBuilder unused;

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(11,11,18));
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18),dp(20),dp(18),dp(32));
        scroll.addView(root); setContentView(scroll);

        TextView brand = text("SONORA", 30, true, 0xFFCD8BFF);
        root.addView(brand);
        root.addView(text("AI MUSIC  ×  MUSIC VIDEO STUDIO", 12, true, 0xFFB4B1C8));
        root.addView(text("Készíts teljes dalt és hozzá klipet egy alkalmazásban.", 15, false, 0xFFECEAF6));
        section("01  ·  ZENE LÉTREHOZÁSA");
        titleInput = edit("Dal címe", false); root.addView(titleInput);
        musicPrompt = edit("Írd le a zenét: pl. magyar trap, agresszív reggaeton refrén, 100 BPM…", true); root.addView(musicPrompt);
        lyricInput = edit("Dalszöveg (opcionális, saját szöveg)", true); root.addView(lyricInput);
        backendUrlInput = edit("SONORA backend HTTPS-cím (pl. https://api.sajatdomain.hu)", false);
        backendUrlInput.setSingleLine(true);
        backendUrlInput.setText(getPreferences(MODE_PRIVATE).getString("backend_url", ""));
        root.addView(backendUrlInput);
        genreSpinner = spinner(new String[]{"Trap / Rap", "Reggaeton", "Afrobeat", "Pop", "Rock", "Cinematic", "Lo-fi", "Elektronikus"}); root.addView(genreSpinner);
        songLengthLabel = text("Dal hossza: 3:00 perc", 15, true, 0xFFCD8BFF); root.addView(songLengthLabel);
        songLengthSeek = new SeekBar(this); songLengthSeek.setMax(290); songLengthSeek.setProgress(170); root.addView(songLengthSeek);
        songLengthSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                chosenSongLength = Math.max(10, Math.min(MAX_SECONDS, p + 10));
                songLengthLabel.setText(String.format(Locale.getDefault(), "Dal hossza: %d:%02d (legfeljebb 5:00)", chosenSongLength/60, chosenSongLength%60));
            }
            public void onStartTrackingTouch(SeekBar s) {} public void onStopTrackingTouch(SeekBar s) {}
        });
        instrumentalCheck = new CheckBox(this);
        instrumentalCheck.setText("Instrumentális dal (ének nélkül)");
        instrumentalCheck.setTextColor(0xFFECEAF6);
        root.addView(instrumentalCheck);
        Button generateMusic = button("TELJES DAL GENERÁLÁSA  ·  10 MP – 5 PERC"); root.addView(generateMusic);
        generateMusic.setOnClickListener(v -> generateFullSong());
        audioLabel = text("Nincs kiválasztott hangfájl", 13, false, 0xFFB5B1C7); root.addView(audioLabel);
        Button chooseAudio = button("SAJÁT ZENE BETÖLTÉSE"); root.addView(chooseAudio);
        chooseAudio.setOnClickListener(v -> pickAudio());

        section("02  ·  ANIMÁLT VIDEÓ");
        visualPrompt = edit("Videóötlet: füstből előtűnő felirat, városi éjszaka, filmszerű fények…", true); root.addView(visualPrompt);
        styleSpinner = spinner(new String[]{"Neon Trap", "Reggaeton Club", "Cinematic", "Smoke & Fire", "Anime Motion", "Dreamwave", "Minimal Lyric Video"}); root.addView(styleSpinner);
        imagesLabel = text("0 / 30 kép kiválasztva", 14, true, 0xFFDDD8EF); root.addView(imagesLabel);
        Button addImages = button("TÖBB KÉP HOZZÁADÁSA"); root.addView(addImages);
        addImages.setOnClickListener(v -> pickImages());
        imageList = new LinearLayout(this); imageList.setOrientation(LinearLayout.VERTICAL); root.addView(imageList);
        section("03  ·  KLIP HOSSZA");
        lengthLabel = text("Maximális hossz: 5:00 perc", 16, true, 0xFFCD8BFF); root.addView(lengthLabel);
        lengthSeek = new SeekBar(this); lengthSeek.setMax(MAX_SECONDS); lengthSeek.setProgress(MAX_SECONDS); root.addView(lengthSeek);
        lengthSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { chosenLength = Math.max(10, Math.min(MAX_SECONDS, p)); lengthLabel.setText(String.format(Locale.getDefault(), "Maximális hossz: %d:%02d (legfeljebb 5:00)", chosenLength/60, chosenLength%60)); }
            public void onStartTrackingTouch(SeekBar s) {} public void onStopTrackingTouch(SeekBar s) {}
        });
        section("04  ·  KIMENET");
        statusLabel = text("A teljes dalmotor ACE-Step szerverhez csatlakoztatható. A szervercímet a fejlesztői beállításnál kell megadni.", 13, false, 0xFFFFD38C); root.addView(statusLabel);
        Button makeVideo = button("KLIP PROJEKT ELŐKÉSZÍTÉSE"); root.addView(makeVideo);
        makeVideo.setOnClickListener(v -> buildProjectSummary());
        TextView foot = text("A teljes dalgenerálás külön, GPU-val rendelkező ACE-Step szervert igényel. A jelenlegi alkalmazás nem tartalmaz beépített felhőmotort.", 12, false, 0xFF9490A7); root.addView(foot);
    }

    private void generateFullSong() {
        String baseUrl = backendUrlInput.getText().toString().trim();
        if (!baseUrl.startsWith("https://")) {
            showProviderNotice("Előbb add meg a SONORA backend nyilvános HTTPS-címét. A privát ACE-Step API-kulcsot nem kell és nem szabad a telefonos alkalmazásba beírni.");
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("backend_url", baseUrl).apply();
        if (musicJobClient != null) musicJobClient.shutdown();
        try {
            musicJobClient = new MusicJobApiClient(baseUrl);
        } catch (IllegalArgumentException ex) {
            showProviderNotice(ex.getMessage());
            return;
        }
        String prompt = genreSpinner.getSelectedItem() + ", " + musicPrompt.getText().toString().trim();
        String lyrics = lyricInput.getText().toString();
        boolean instrumental = instrumentalCheck.isChecked();
        statusLabel.setText("A teljes dal generálása indul…");
        musicJobClient.generate(prompt, lyrics, chosenSongLength, "hu", -1, instrumental,
                new MusicJobApiClient.Callback() {
                    @Override public void onProgress(String message) { statusLabel.setText(message); }
                    @Override public void onSuccess(byte[] wavAudio) {
                        try {
                            String saved = saveGeneratedAudio(wavAudio);
                            statusLabel.setText("Elkészült és mentve: " + saved);
                            audioLabel.setText("Elkészült SONORA-dal: " + saved);
                            Toast.makeText(MainActivity.this, "A dal elmentve a SONORA zenetárba.", Toast.LENGTH_LONG).show();
                        } catch (Exception ex) {
                            statusLabel.setText("A dal elkészült, de a mentés nem sikerült: " + ex.getMessage());
                        }
                    }
                    @Override public void onError(String message) {
                        statusLabel.setText("Generálási hiba: " + message);
                        new android.app.AlertDialog.Builder(MainActivity.this)
                                .setTitle("SONORA Music Engine")
                                .setMessage(message)
                                .setPositiveButton("Rendben", null)
                                .show();
                    }
                });
    }

    private String saveGeneratedAudio(byte[] audio) throws Exception {
        String fileName = "SONORA_" + System.currentTimeMillis() + ".wav";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav");
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/SONORA AI Studio");
            values.put(MediaStore.Audio.Media.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("A zenetár nem hozta létre a fájlt.");
            try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Nem nyitható meg a mentési cél.");
                out.write(audio);
            } catch (Exception ex) {
                getContentResolver().delete(uri, null, null);
                throw ex;
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Audio.Media.IS_PENDING, 0);
            getContentResolver().update(uri, ready, null, null);
            return uri.toString();
        }
        File musicDir = new File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "SONORA AI Studio");
        if (!musicDir.exists() && !musicDir.mkdirs()) throw new IllegalStateException("Nem hozható létre a zenemappa.");
        File file = new File(musicDir, fileName);
        try (FileOutputStream out = new FileOutputStream(file)) { out.write(audio); }
        return file.getAbsolutePath();
    }

    private TextView text(String s, int size, boolean bold, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(0,dp(7),0,dp(7));
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private void section(String s) { TextView t=text(s,14,true,0xFFCD8BFF); t.setPadding(0,dp(24),0,dp(8)); root.addView(t); }
    private EditText edit(String hint, boolean multiline) {
        EditText e = new EditText(this); e.setTextColor(Color.WHITE); e.setHintTextColor(0xFF8E8AA3); e.setHint(hint); e.setTextSize(14);
        e.setPadding(dp(13),dp(12),dp(13),dp(12)); e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF76618C));
        if (multiline) { e.setMinLines(3); e.setGravity(Gravity.TOP); e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE); }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(8); e.setLayoutParams(lp); return e;
    }
    private Spinner spinner(String[] entries) {
        Spinner s=new Spinner(this); ArrayAdapter<String> a=new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, entries); s.setAdapter(a);
        s.setPadding(dp(6),dp(7),dp(6),dp(7)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48)); lp.bottomMargin=dp(7); s.setLayoutParams(lp); return s;
    }
    private Button button(String label) {
        Button b=new Button(this); b.setText(label); b.setTextSize(12); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF783BC1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52)); lp.bottomMargin=dp(8); b.setLayoutParams(lp); return b;
    }
    private void pickAudio() { Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("audio/*"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,11); }
    private void pickImages() { Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,12); }
    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req,result,data); if (result!=RESULT_OK || data==null) return;
        if(req==11 && data.getData()!=null) { audioUri=data.getData(); audioLabel.setText("Hang kiválasztva: "+audioUri.getLastPathSegment()); }
        if(req==12) {
            if(data.getClipData()!=null) { for(int k=0;k<data.getClipData().getItemCount() && imageUris.size()<30;k++) imageUris.add(data.getClipData().getItemAt(k).getUri()); }
            else if(data.getData()!=null && imageUris.size()<30) imageUris.add(data.getData());
            renderImages();
        }
    }
    private void renderImages() {
        imageList.removeAllViews(); imagesLabel.setText(imageUris.size()+" / 30 kép kiválasztva");
        for(int n=0;n<imageUris.size();n++) {
            final int idx=n; LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(8),dp(4),dp(8),dp(4));
            TextView name=text((n+1)+". "+imageUris.get(n).getLastPathSegment(),12,false,Color.WHITE); name.setMaxLines(1); row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            Button del=new Button(this); del.setText("×"); del.setOnClickListener(v->{imageUris.remove(idx);renderImages();}); row.addView(del); imageList.addView(row);
        }
    }
    private void showProviderNotice(String message) { new android.app.AlertDialog.Builder(this).setTitle("AI-motor csatlakoztatása").setMessage(message).setPositiveButton("Értem",null).show(); }
    private void buildProjectSummary() {
        String summary="SONORA klipprojekt\nDal: "+(titleInput.getText().toString().trim().isEmpty()?"Névtelen dal":titleInput.getText())+
            "\nMűfaj: "+genreSpinner.getSelectedItem()+"\nVideóstílus: "+styleSpinner.getSelectedItem()+"\nKépek: "+imageUris.size()+
            "\nMaximális hossz: "+chosenLength+" mp\n\nAz AI-videógenerálás és MP4-renderelés még nincs bekötve. Ez a funkció a projekt beállításait állítja össze.";
        statusLabel.setText(summary); new android.app.AlertDialog.Builder(this).setTitle("Projekt előkészítve").setMessage(summary).setPositiveButton("Rendben",null).show();
    }
    @Override protected void onDestroy() {
        if (musicJobClient != null) musicJobClient.shutdown();
        super.onDestroy();
    }
    // Placeholder to keep source dependency-free. Visual design uses Android widgets only.
    private static class GradientDrawableBuilder {}
}
