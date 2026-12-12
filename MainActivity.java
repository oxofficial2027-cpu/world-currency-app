package com.oxbuilders.worldcurrency;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(12,12,12), GOLD = Color.rgb(220,174,75), MUTED = Color.rgb(170,170,170);
    private LinearLayout root, list;
    private EditText search, amount;
    private TextView status, result;
    private final Map<String, Double> rates = new LinkedHashMap<>();
    private final Map<String, String> names = new HashMap<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private String[] codes = {"USD","EUR","GBP","AED","SAR","KWD","QAR","JPY","CAD","AUD","CHF","SGD"};
    private double inrPerUnit = 92.40;
    private final DecimalFormat fmt = new DecimalFormat("#,##0.0000");

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        names.put("USD","US Dollar"); names.put("EUR","Euro"); names.put("GBP","British Pound");
        names.put("AED","UAE Dirham"); names.put("SAR","Saudi Riyal"); names.put("KWD","Kuwaiti Dinar");
        names.put("QAR","Qatari Riyal"); names.put("JPY","Japanese Yen"); names.put("CAD","Canadian Dollar");
        names.put("AUD","Australian Dollar"); names.put("CHF","Swiss Franc"); names.put("SGD","Singapore Dollar");
        buildUI(); loadRates();
    }

    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        return t;
    }
    private void buildUI() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(BG);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(22,28,22,24);
        scroll.addView(root); setContentView(scroll);
        TextView brand = label("WORLD CURRENCY", 23, GOLD); brand.setTypeface(null, Typeface.BOLD); root.addView(brand);
        TextView sub = label("LIVE EXCHANGE RATES  •  INR", 12, MUTED); sub.setPadding(0,5,0,22); root.addView(sub);
        TextView head = label("1 unit in Indian Rupees", 17, Color.WHITE); head.setTypeface(null,Typeface.BOLD); root.addView(head);
        status = label("Fetching latest rates…", 12, MUTED); status.setPadding(0,7,0,15); root.addView(status);
        TextView calcHead = label("QUICK CONVERTER", 12, GOLD); calcHead.setPadding(0,8,0,8); root.addView(calcHead);
        LinearLayout calc = new LinearLayout(this); calc.setOrientation(LinearLayout.VERTICAL);
        calc.setPadding(14,14,14,14); calc.setBackgroundColor(Color.rgb(28,26,22)); root.addView(calc);
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, codes);
        spinner.setAdapter(adapter); calc.addView(spinner);
        amount = new EditText(this); amount.setSingleLine(true); amount.setText("1"); amount.setTextColor(Color.WHITE);
        amount.setHintTextColor(MUTED); amount.setHint("Enter amount"); amount.setInputType(8194); calc.addView(amount);
        result = label("= ₹92.40", 22, GOLD); result.setPadding(0,8,0,0); calc.addView(result);
        Runnable update = () -> {
            String c = (String) spinner.getSelectedItem();
            try { double a = Double.parseDouble(amount.getText().toString()); result.setText("= ₹" + fmt.format(a * rates.getOrDefault(c, c.equals("USD") ? 92.40 : 0.0))); }
            catch(Exception e) { result.setText("Enter a valid amount"); }
        };
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
            public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) { update.run(); }
        });
        amount.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { update.run(); }
            public void afterTextChanged(Editable e) {}
        });
        TextView ratesHead = label("CURRENCIES", 13, GOLD); ratesHead.setPadding(0,22,0,10); root.addView(ratesHead);
        search = new EditText(this); search.setSingleLine(true); search.setTextColor(Color.WHITE);
        search.setHintTextColor(MUTED); search.setHint("Search currency (USD, Euro, Dirham…)"); root.addView(search);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { renderRates(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
        TextView note = label("Rates are indicative and may differ from bank/card exchange rates. Internet required for updates.", 11, MUTED);
        note.setPadding(0,18,0,0); root.addView(note);
    }

    private void loadRates() {
        worker.execute(() -> {
            try {
                URL url = new URL("https://api.frankfurter.app/latest?from=INR");
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setConnectTimeout(10000); con.setReadTimeout(10000);
                Scanner sc = new Scanner(con.getInputStream()).useDelimiter("\\A");
                String json = sc.hasNext() ? sc.next() : "";
                JSONObject obj = new JSONObject(json).getJSONObject("rates");
                Map<String,Double> fresh = new LinkedHashMap<>();
                fresh.put("INR",1.0);
                Iterator<String> it = obj.keys();
                while(it.hasNext()) { String code=it.next(); double oneInr=obj.getDouble(code); if(oneInr>0) fresh.put(code,1.0/oneInr); }
                runOnUiThread(() -> {
                    rates.clear(); rates.putAll(fresh);
                    for(String c: codes) if(!rates.containsKey(c)) rates.put(c, c.equals("USD")?92.40:0.0);
                    status.setText("Rates updated: " + new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(new Date()));
                    renderRates(search.getText().toString());
                    result.setText("= ₹" + fmt.format(rates.getOrDefault("USD",92.40)));
                });
                con.disconnect();
            } catch(Exception e) {
                runOnUiThread(() -> { status.setText("Could not update. Showing sample USD rate ₹92.40; check internet."); rates.put("USD",92.40); renderRates(""); });
            }
        });
    }

    private void renderRates(String query) {
        if(list==null) return; list.removeAllViews();
        String q=query.toLowerCase(Locale.ROOT).trim();
        ArrayList<String> all=new ArrayList<>(rates.keySet()); Collections.sort(all);
        for(String c: all) {
            String nm=names.containsKey(c)?names.get(c):c;
            if(!q.isEmpty() && !c.toLowerCase().contains(q) && !nm.toLowerCase().contains(q)) continue;
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12,13,12,13); row.setBackgroundColor(Color.rgb(24,24,24));
            LinearLayout left=new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
            TextView code=label(c,16,GOLD); code.setTypeface(null,Typeface.BOLD);
            TextView name=label(nm,12,MUTED); left.addView(code); left.addView(name);
            TextView value=label("₹ " + fmt.format(rates.get(c)),16,Color.WHITE); value.setTypeface(null,Typeface.BOLD);
            row.addView(left,new LinearLayout.LayoutParams(0,-2,1)); row.addView(value);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=5; list.addView(row,lp);
        }
    }
    @Override protected void onDestroy(){ super.onDestroy(); worker.shutdownNow(); }
}
