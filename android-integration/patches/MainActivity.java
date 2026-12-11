package com.sonora.studio;

import android.app.Activity;
import android.content.ContentValues;
import android.content.ContentUris;
import android.database.Cursor;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int MAX_SECONDS = 300;
    private final ArrayList<Uri> imageUris = new ArrayList<>();
    private Uri audioUri;
    private LinearLayout root, imageList, songLibrary;
    private EditText titleInput, musicPrompt, lyricInput, visualPrompt, backendUrlInput;
    private TextView audioLabel, imagesLabel, lengthLabel, statusLabel;
    private SeekBar lengthSeek;
    private Spinner genreSpinner, styleSpinner, musicDurationSpinner;
    private int chosenLength = MAX_SECONDS;
    private MusicApiClient musicClient;
    private MediaPlayer mediaPlayer;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
    }

    private int dp(float x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(11,11,18));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(20),dp(18),dp(32));
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("SONORA AI Studio", 28, true, 0xFFCD8BFF);
        root.addView(brand);
        root.addView(text("AI MUSIC  ×  MUSIC VIDEO STUDIO", 12, true, 0xFFB4B1C8));
        root.addView(text("Készíts zenét és hozzá klipet egy alkalmazásban.", 15, false, 0xFFECEAF6));

        section("01  ·  ZENE LÉTREHOZÁSA");
        titleInput = edit("Dal címe", false);
        root.addView(titleInput);
        musicPrompt = edit("Írd le a zenét: pl. magyar trap, agresszív reggaeton refrén, 100 BPM…", true);
        root.addView(musicPrompt);
        genreSpinner = spinner(new String[]{"Trap / Rap", "Reggaeton", "Afrobeat", "Pop", "Rock", "Cinematic", "Lo-fi", "Elektronikus"});
        root.addView(genreSpinner);
        musicDurationSpinner = spinner(new String[]{"15 másodperc", "30 másodperc"});
        root.addView(musicDurationSpinner);

        backendUrlInput = edit("HTTPS Music Engine szerver címe (pl. https://api.example.com)", false);
        backendUrlInput.setSingleLine(true);
        backendUrlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(backendUrlInput);

        Button generateMusic = button("ZENE GENERÁLÁSA");
        root.addView(generateMusic);
        generateMusic.setOnClickListener(v -> generateMusic(generateMusic));

        audioLabel = text("Nincs kiválasztott vagy generált hangfájl", 13, false, 0xFFB5B1C7);
        root.addView(audioLabel);
        Button playAudio = button("GENERÁLT / BETÖLTÖTT ZENE LEJÁTSZÁSA");
        root.addView(playAudio);
        playAudio.setOnClickListener(v -> playAudio());
        Button chooseAudio = button("SAJÁT ZENE BETÖLTÉSE");
        root.addView(chooseAudio);
        chooseAudio.setOnClickListener(v -> pickAudio());

        section("02  ·  SONORA ZENETÁR");
        songLibrary = new LinearLayout(this);
        songLibrary.setOrientation(LinearLayout.VERTICAL);
        root.addView(songLibrary);
        refreshSongLibrary();

        section("03  ·  ANIMÁLT VIDEÓ");
        visualPrompt = edit("Videóötlet: füstből előtűnő felirat, városi éjszaka, filmszerű fények…", true);
        root.addView(visualPrompt);
        styleSpinner = spinner(new String[]{"Neon Trap", "Reggaeton Club", "Cinematic", "Smoke & Fire", "Anime Motion", "Dreamwave", "Minimal Lyric Video"});
        root.addView(styleSpinner);
        imagesLabel = text("0 / 30 kép kiválasztva", 14, true, 0xFFDDD8EF);
        root.addView(imagesLabel);
        Button addImages = button("TÖBB KÉP HOZZÁADÁSA");
        root.addView(addImages);
        addImages.setOnClickListener(v -> pickImages());
        imageList = new LinearLayout(this);
        imageList.setOrientation(LinearLayout.VERTICAL);
        root.addView(imageList);

        section("04  ·  KLIP HOSSZA");
        lengthLabel = text("Maximális hossz: 5:00 perc", 16, true, 0xFFCD8BFF);
        root.addView(lengthLabel);
        lengthSeek = new SeekBar(this);
        lengthSeek.setMax(MAX_SECONDS);
        lengthSeek.setProgress(MAX_SECONDS);
        root.addView(lengthSeek);
        lengthSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                chosenLength = Math.max(10, Math.min(MAX_SECONDS, p));
                lengthLabel.setText(String.format(Locale.getDefault(),
                    "Maximális hossz: %d:%02d (legfeljebb 5:00)", chosenLength/60, chosenLength%60));
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });

        section("05  ·  KIMENET");
        statusLabel = text("A Music Engine kapcsolódásra vár. Add meg a telepített HTTPS szerver címét.", 13, false, 0xFFFFD38C);
        root.addView(statusLabel);
        Button makeVideo = button("KLIP PROJEKT ELŐKÉSZÍTÉSE");
        root.addView(makeVideo);
        makeVideo.setOnClickListener(v -> buildProjectSummary());
        TextView foot = text("A zene API prototípus jelenleg legfeljebb 30 másodperces hangot készít. A videó- és voice-motor még nincs bekötve.", 12, false, 0xFF9490A7);
        root.addView(foot);
    }

    private void generateMusic(Button button) {
        String baseUrl = backendUrlInput.getText().toString().trim();
        String prompt = musicPrompt.getText().toString().trim();
        if (prompt.length() < 3) {
            showProviderNotice("Írj legalább 3 karakteres zenei leírást.");
            return;
        }
        if (!baseUrl.startsWith("https://")) {
            showProviderNotice("Előbb add meg a telepített Music Engine HTTPS szerver címét. A szerver jelenleg még nincs publikálva.");
            return;
        }

        int seconds = musicDurationSpinner.getSelectedItemPosition() == 1 ? 30 : 15;
        if (musicClient != null) musicClient.shutdown();
        try {
            musicClient = new MusicApiClient(baseUrl);
        } catch (IllegalArgumentException e) {
            showProviderNotice(e.getMessage());
            return;
        }

        button.setEnabled(false);
        statusLabel.setText("Kapcsolódás a Music Engine-hez…");
        String genre = String.valueOf(genreSpinner.getSelectedItem());
        musicClient.generate(prompt, seconds, genre, "energetic", true, new MusicApiClient.Callback() {
            @Override public void onSuccess(byte[] wavAudio) {
                try {
                    audioUri = saveGeneratedAudio(wavAudio);
                    audioLabel.setText("Elkészült hangfájl: " + audioUri.getLastPathSegment());
                    refreshSongLibrary();
                    statusLabel.setText("A zene elkészült és el lett mentve a telefonra.");
                } catch (Exception e) {
                    statusLabel.setText("A zene megérkezett, de a mentés nem sikerült: " + e.getMessage());
                } finally {
                    button.setEnabled(true);
                }
            }

            @Override public void onError(String message) {
                statusLabel.setText("Music Engine hiba: " + message);
                button.setEnabled(true);
            }
        });
    }

    private Uri saveGeneratedAudio(byte[] audio) throws Exception {
        String baseName = titleInput.getText().toString().trim();
        if (baseName.isEmpty()) baseName = "SONORA-generated";
        baseName = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        String fileName = baseName + "-" + System.currentTimeMillis() + ".wav";

        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav");
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/SONORA AI Studio");
            values.put(MediaStore.Audio.Media.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("A MediaStore nem tudta létrehozni a hangfájlt.");
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Nem nyitható meg a mentési cél.");
                out.write(audio);
            } catch (Exception e) {
                getContentResolver().delete(uri, null, null);
                throw e;
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Audio.Media.IS_PENDING, 0);
            getContentResolver().update(uri, ready, null, null);
            return uri;
        }

        File musicDir = new File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "SONORA AI Studio");
        if (!musicDir.exists() && !musicDir.mkdirs()) throw new IllegalStateException("A zene mappa nem hozható létre.");
        File file = new File(musicDir, fileName);
        try (FileOutputStream out = new FileOutputStream(file)) { out.write(audio); }
        return Uri.fromFile(file);
    }

    private void refreshSongLibrary() {
        if (songLibrary == null) return;
        songLibrary.removeAllViews();
        int count = 0;
        if (Build.VERSION.SDK_INT >= 29) {
            String relativePath = Environment.DIRECTORY_MUSIC + "/SONORA AI Studio/";
            String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME
            };
            try (Cursor cursor = getContentResolver().query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                    new String[]{relativePath},
                    MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
                if (cursor != null) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                    int nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME);
                    while (cursor.moveToNext()) {
                        long id = cursor.getLong(idColumn);
                        String name = cursor.getString(nameColumn);
                        Uri uri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                        addSongRow(name, uri);
                        count++;
                    }
                }
            } catch (Exception e) {
                if (statusLabel != null) {
                    statusLabel.setText("A SONORA zenetár betöltése nem sikerült: " + e.getMessage());
                }
            }
        } else {
            File directory = new File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "SONORA AI Studio");
            File[] files = directory.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".wav"));
            if (files != null) {
                java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
                for (File file : files) {
                    addSongRow(file.getName(), Uri.fromFile(file));
                    count++;
                }
            }
        }
        if (count == 0) {
            songLibrary.addView(text("Még nincs mentett SONORA zenéd.", 13, false, 0xFF9490A7));
        }
    }

    private void addSongRow(String name, Uri uri) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(3), dp(8), dp(3));
        TextView title = text(name, 12, false, Color.WHITE);
        title.setMaxLines(2);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button play = new Button(this);
        play.setText("LEJÁTSZÁS");
        play.setTextSize(10);
        play.setOnClickListener(v -> {
            audioUri = uri;
            audioLabel.setText("Zenetárból kiválasztva: " + name);
            playAudio();
        });
        row.addView(play, new LinearLayout.LayoutParams(-2, dp(44)));
        songLibrary.addView(row);
    }

    private void playAudio() {
        if (audioUri == null) {
            showProviderNotice("Előbb generálj vagy tölts be egy hangfájlt.");
            return;
        }
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(this, audioUri);
            mediaPlayer.setOnPreparedListener(MediaPlayer::start);
            mediaPlayer.setOnCompletionListener(mp -> {
                mp.release();
                if (mediaPlayer == mp) mediaPlayer = null;
            });
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                statusLabel.setText("A hangfájl lejátszása nem sikerült.");
                mp.release();
                mediaPlayer = null;
                return true;
            });
            mediaPlayer.prepareAsync();
            statusLabel.setText("Hangfájl betöltése…");
        } catch (Exception e) {
            statusLabel.setText("Lejátszási hiba: " + e.getMessage());
        }
    }

    private TextView text(String s, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(0,dp(7),0,dp(7));
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private void section(String s) {
        TextView t=text(s,14,true,0xFFCD8BFF);
        t.setPadding(0,dp(24),0,dp(8));
        root.addView(t);
    }
    private EditText edit(String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setTextColor(Color.WHITE); e.setHintTextColor(0xFF8E8AA3); e.setHint(hint); e.setTextSize(14);
        e.setPadding(dp(13),dp(12),dp(13),dp(12));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF76618C));
        if (multiline) {
            e.setMinLines(3); e.setGravity(Gravity.TOP);
            e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(8); e.setLayoutParams(lp);
        return e;
    }
    private Spinner spinner(String[] entries) {
        Spinner s=new Spinner(this);
        ArrayAdapter<String> a=new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, entries);
        s.setAdapter(a); s.setPadding(dp(6),dp(7),dp(6),dp(7));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));
        lp.bottomMargin=dp(7); s.setLayoutParams(lp);
        return s;
    }
    private Button button(String label) {
        Button b=new Button(this);
        b.setText(label); b.setTextSize(12); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF783BC1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));
        lp.bottomMargin=dp(8); b.setLayoutParams(lp);
        return b;
    }
    private void pickAudio() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("audio/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,11);
    }
    private void pickImages() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("image/*"); i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,12);
    }
    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req,result,data);
        if (result!=RESULT_OK || data==null) return;
        if(req==11 && data.getData()!=null) {
            audioUri=data.getData();
            audioLabel.setText("Hang kiválasztva: "+audioUri.getLastPathSegment());
        }
        if(req==12) {
            if(data.getClipData()!=null) {
                for(int k=0;k<data.getClipData().getItemCount() && imageUris.size()<30;k++)
                    imageUris.add(data.getClipData().getItemAt(k).getUri());
            } else if(data.getData()!=null && imageUris.size()<30) imageUris.add(data.getData());
            renderImages();
        }
    }
    private void renderImages() {
        imageList.removeAllViews();
        imagesLabel.setText(imageUris.size()+" / 30 kép kiválasztva");
        for(int n=0;n<imageUris.size();n++) {
            final int idx=n;
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(8),dp(4),dp(8),dp(4));
            TextView name=text((n+1)+". "+imageUris.get(n).getLastPathSegment(),12,false,Color.WHITE);
            name.setMaxLines(1); row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            Button del=new Button(this); del.setText("×");
            del.setOnClickListener(v->{imageUris.remove(idx);renderImages();});
            row.addView(del); imageList.addView(row);
        }
    }
    private void showProviderNotice(String message) {
        new android.app.AlertDialog.Builder(this).setTitle("Music Engine").setMessage(message).setPositiveButton("Értem",null).show();
    }
    private void buildProjectSummary() {
        String summary="SONORA AI Studio klipprojekt\nDal: "+
            (titleInput.getText().toString().trim().isEmpty()?"Névtelen dal":titleInput.getText())+
            "\nMűfaj: "+genreSpinner.getSelectedItem()+"\nVideóstílus: "+styleSpinner.getSelectedItem()+
            "\nKépek: "+imageUris.size()+"\nMaximális hossz: "+chosenLength+
            " mp\n\nA videó- és MP4-renderelő motor még nincs bekötve.";
        statusLabel.setText(summary);
        new android.app.AlertDialog.Builder(this).setTitle("Projekt előkészítve").setMessage(summary).setPositiveButton("Rendben",null).show();
    }

    @Override protected void onDestroy() {
        if (musicClient != null) musicClient.shutdown();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}
