package com.yantracharya.anya;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

/**
 * Minimal launcher activity for Anya. Displays 'Anya online'.
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TextView view = new TextView(this);
        view.setText("Anya online");
        view.setTextSize(28f);
        view.setGravity(Gravity.CENTER);

        setContentView(view);
    }
}
