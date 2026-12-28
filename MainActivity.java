package com.pedal.expressao;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 96, 48, 48);
        TextView text = new TextView(this);
        text.setTextSize(18);
        text.setText("1. Ative \"Pedal de Expressão\" em Acessibilidade.\n"
                + "2. Abra o BandLab no Pitch Shifter, em pé.\n"
                + "3. Use a barra que aparece na parte de baixo.\n\n"
                + "Para esconder a barra, desative o serviço.");
        Button button = new Button(this);
        button.setText("Abrir Acessibilidade");
        button.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        layout.addView(text);
        layout.addView(button);
        setContentView(layout);
    }
}
