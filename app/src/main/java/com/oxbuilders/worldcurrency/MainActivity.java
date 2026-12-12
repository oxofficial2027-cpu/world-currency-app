package com.oxbuilders.worldcurrency;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.net.*;
import java.io.*;

public class MainActivity extends Activity {

    LinearLayout layout;
    EditText amount;
    Spinner currency;
    TextView result;

    String[] currencies = {
        "USD", "EUR", "GBP", "AED", "SAR",
        "KWD", "QAR", "JPY", "CAD", "AUD",
        "CHF", "SGD"
    };

    double rate = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(30, 40, 30, 30);
        layout.setBackgroundColor(Color.rgb(10, 10, 10));

        TextView title = new TextView(this);
        title.setText("WORLD CURRENCY");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(212, 175, 55));
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("LIVE EXCHANGE RATES");
        subtitle.setTextColor(Color.WHITE);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        currency = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_dropdown_item, currencies);
        currency.setAdapter(adapter);
        layout.addView(currency);

        amount = new EditText(this);
        amount.setHint("Enter amount");
        amount.setTextColor(Color.WHITE);
        amount.setHintTextColor(Color.GRAY);
        amount.setInputType(8194);
        layout.addView(amount);

        Button convert = new Button(this);
        convert.setText("CONVERT TO INR");
        layout.addView(convert);

        result = new TextView(this);
        result.setTextColor(Color.rgb(212, 175, 55));
        result.setTextSize(22);
        result.setPadding(0, 25, 0, 25);
        layout.addView(result);

        convert.setOnClickListener(v -> convertCurrency());

        setContentView(layout);
    }

    void convertCurrency() {
        String code = currency.getSelectedItem().toString();
        String value = amount.getText().toString();

        if (value.isEmpty()) {
            result.setText("Enter an amount");
            return;
        }

        result.setText("Loading live rate...");

        new Thread(() -> {
            try {
                URL url = new URL(
                    "https://api.frankfurter.app/latest?from=" + code + "&to=INR");

                HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()));

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject json = new JSONObject(response.toString());
                rate = json.getJSONObject("rates").getDouble("INR");

                double input = Double.parseDouble(value);
                double converted = input * rate;

                runOnUiThread(() -> result.setText(
                    "1 " + code + " = ₹" + rate +
                    "\n\n" + input + " " + code +
                    " = ₹" + String.format("%.2f", converted)));

                connection.disconnect();

            } catch (Exception e) {
                runOnUiThread(() ->
                    result.setText("Rate unavailable. Check internet."));
            }
        }).start();
    }
    }
