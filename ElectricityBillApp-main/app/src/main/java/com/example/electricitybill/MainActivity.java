package com.example.electricitybill;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    EditText etUnits, etMobile;
    Button btnCalculate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etUnits = findViewById(R.id.etUnits);
        etMobile = findViewById(R.id.etMobile);
        btnCalculate = findViewById(R.id.btnCalculate);

        // Request permission on start
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, 1);

        btnCalculate.setOnClickListener(v -> generateBill());
    }

    private void generateBill() {
        String unitsStr = etUnits.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();

        if (unitsStr.isEmpty() || mobile.isEmpty()) {
            Toast.makeText(this, "Please enter all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int units = Integer.parseInt(unitsStr);
        double billAmount;

        // Logic for slabs
        if (units <= 100) {
            billAmount = units * 2;
        } else if (units <= 300) {
            billAmount = (100 * 2) + (units - 100) * 3;
        } else {
            billAmount = (100 * 2) + (200 * 3) + (units - 300) * 5;
        }

        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

        String message = "******** ELECTRICITY BILL ********\n" +
                "Date: " + date + "\n" +
                "Phone: " + mobile + "\n" +
                "Units: " + units + "\n" +
                "----------------------------------\n" +
                "Total: ₹" + billAmount + "\n" +
                "Status: UNPAID\n" +
                "**********************************";

        new AlertDialog.Builder(this)
                .setTitle("Bill Generated")
                .setMessage(message)
                .setPositiveButton("Send SMS", (dialog, which) -> sendSMS(mobile, message))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendSMS(String mobile, String message) {
        String SENT_ACTION = "SMS_SENT";

        PendingIntent sentPI = PendingIntent.getBroadcast(this, 0, new Intent(SENT_ACTION),
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);

        BroadcastReceiver sentReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                switch (getResultCode()) {
                    case Activity.RESULT_OK:
                        Toast.makeText(getBaseContext(), "SMS Sent Successfully!", Toast.LENGTH_SHORT).show();
                        break;
                    case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                        Toast.makeText(getBaseContext(), "Failed: Generic Error (Check Balance)", Toast.LENGTH_SHORT).show();
                        break;
                    case SmsManager.RESULT_ERROR_NO_SERVICE:
                        Toast.makeText(getBaseContext(), "Failed: No Network", Toast.LENGTH_SHORT).show();
                        break;
                }
                unregisterReceiver(this);
            }
        };

        // Modern Android 14+ Exported Flag fix
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(sentReceiver, new IntentFilter(SENT_ACTION), Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(sentReceiver, new IntentFilter(SENT_ACTION));
        }

        try {
            SmsManager smsManager;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = this.getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            // Divide message if it exceeds 160 characters
            ArrayList<String> parts = smsManager.divideMessage(message);
            ArrayList<PendingIntent> sentIntents = new ArrayList<>();
            sentIntents.add(sentPI);

            smsManager.sendMultipartTextMessage(mobile, null, parts, sentIntents, null);

        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
}