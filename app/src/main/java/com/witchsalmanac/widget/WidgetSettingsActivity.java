package com.witchsalmanac.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.ZoneId;

/** Opens when you long-press the widget and choose its settings: a preview and the see-through switch. */
public class WidgetSettingsActivity extends Activity {

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private ImageView preview;
    private Switch translucent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        setContentView(R.layout.activity_settings);
        MoonRenderer.loadFonts(this);

        Bundle extras = getIntent().getExtras();
        if (extras != null) widgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);

        TextView title = findViewById(R.id.title);
        try {
            title.setTypeface(new Typeface.Builder(getAssets(), "fonts/GrenzeGotisch.ttf").setFontVariationSettings("'wght' 500").build());
        } catch (Exception ignored) { }

        preview = findViewById(R.id.preview);
        translucent = findViewById(R.id.translucent);
        translucent.setChecked(new Prefs(this).translucent());
        translucent.setOnCheckedChangeListener((b, on) -> drawPreview());

        Button save = findViewById(R.id.save);
        save.setOnClickListener(v -> {
            new Prefs(this).setTranslucent(translucent.isChecked());
            MoonWidgetProvider.updateAll(this);
            Intent result = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
            setResult(RESULT_OK, result);
            finish();
        });
        drawPreview();
    }

    private void drawPreview() {
        ZoneId z = ZoneId.systemDefault();
        Prefs p = new Prefs(this);
        MoonRenderer.Reading r = MoonRenderer.read(LocalDate.now(z), z, p.south());
        float d = getResources().getDisplayMetrics().density;
        Bitmap bmp = MoonRenderer.render(this, r, Math.round(320 * d), Math.round(150 * d), d, p.south(), translucent.isChecked());
        preview.setImageBitmap(bmp);
        preview.setContentDescription(r.description);
    }
}
