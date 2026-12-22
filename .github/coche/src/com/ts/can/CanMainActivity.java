package com.ts.can;
import android.app.Activity; import android.graphics.Color; import android.os.Bundle; import android.view.*; import android.widget.*;
/** Imitación, solo para las pruebas, de las pantallas «Driving data» fotografiadas en el coche. */
public class CanMainActivity extends Activity {
    static final String[][] P = {{"Long-term","262 km","Av. 22,0 km/h","95 km","11:45 h","Av. 7,0 L/100km"},{"Since start","59 km","Av. 31,0 km/h","95 km","01:55 h","Av. 5,9 L/100km"},{"Since refuelling","258 km","Av. 24,0 km/h","95 km","11:00 h","Av. 6,8 L/100km"}};
    int page;
    protected void onCreate(Bundle b) { super.onCreate(b);
        ListView l = new ListView(this); l.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new String[]{"Driving data","Conv.consumers","Estado del vehículo","Configuración del vehículo"}));
        l.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) { if (i == 0) data(); } });
        setContentView(l); }
    void put(FrameLayout f, String s, int x, int y, int size) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2); p.leftMargin = x; p.topMargin = y; f.addView(t, p); }
    void arrow(FrameLayout f, int x, final int d) { ImageButton b = new ImageButton(this); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(60, 60); p.leftMargin = x; p.topMargin = 90; b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { page = (page + d + 3) % 3; data(); } }); f.addView(b, p); }
    void data() { FrameLayout f = new FrameLayout(this); String[] s = P[page]; put(f, s[0], 420, 90, 32); put(f, s[1], 140, 220, 24); put(f, s[2], 430, 220, 24); put(f, s[3], 850, 220, 24); put(f, s[4], 140, 330, 24); put(f, s[5], 420, 330, 24); arrow(f, 40, -1); arrow(f, 920, 1); setContentView(f); }
}
