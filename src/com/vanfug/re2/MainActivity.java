package com.vanfug.re2;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity {

    private static final int REQ_FOLDER = 1001;
    private TextView tvStatus;
    private Button btnPermission, btnSelectFolder, btnLaunch;
    private String selectedGamePath = "";

    static {
        System.loadLibrary("re2port");
    }

    public native String startRE2Engine(String gameFolderPath);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        btnPermission = findViewById(R.id.btnPermission);
        btnSelectFolder = findViewById(R.id.btnSelectFolder);
        btnLaunch = findViewById(R.id.btnLaunch);

        checkPermissionsUI();

        btnPermission.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestStoragePermission();
            }
        });

        btnSelectFolder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(intent, REQ_FOLDER);
            }
        });

        btnLaunch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!selectedGamePath.isEmpty()) {
                    String engineResponse = startRE2Engine(selectedGamePath);
                    Toast.makeText(MainActivity.this, engineResponse, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                }
            } else {
                Toast.makeText(this, "Full Storage Access Already Granted!", Toast.LENGTH_SHORT).show();
            }
        } else {
            requestPermissions(new String[]{
                android.Manifest.permission.READ_EXTERNAL_STORAGE,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            }, 100);
        }
    }

    private void checkPermissionsUI() {
        if (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()) {
            btnPermission.setText("1. FILE ACCESS GRANTED [OK]");
            btnPermission.setBackgroundColor(0xFF1B5E20);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissionsUI();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FOLDER && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            String path = getFullPathFromTreeUri(treeUri);
            verifyGameFiles(path);
        }
    }

    private String getFullPathFromTreeUri(Uri uri) {
        String docId = uri.getLastPathSegment();
        if (docId != null && docId.contains(":")) {
            int colonIdx = docId.indexOf(':');
            String type = docId.substring(0, colonIdx);
            String relPath = docId.substring(colonIdx + 1);
            String subPath = relPath.isEmpty() ? "" : "/" + relPath;

            if ("primary".equalsIgnoreCase(type)) {
                return Environment.getExternalStorageDirectory() + subPath;
            } else {
                File storageDir = new File("/storage/" + type + subPath);
                if (storageDir.exists()) return storageDir.getAbsolutePath();

                File mntDir = new File("/mnt/media_rw/" + type + subPath);
                if (mntDir.exists()) return mntDir.getAbsolutePath();

                return "/storage/" + type + subPath;
            }
        }
        return "";
    }

    private void verifyGameFiles(String path) {
        if (path.isEmpty()) {
            tvStatus.setText("ERROR: COULD NOT RESOLVE STORAGE PATH");
            return;
        }

        File dir = new File(path);
        File leonExe = new File(dir, "LeonP.exe");
        File claireExe = new File(dir, "ClaireP.exe");
        File bio2Exe = new File(dir, "bio2.exe");
        File dataDir = new File(dir, "Data");
        File pl0Dir = new File(dir, "Pl0");

        if (dir.exists() && (leonExe.exists() || claireExe.exists() || bio2Exe.exists() || dataDir.exists() || pl0Dir.exists())) {
            selectedGamePath = path;
            tvStatus.setText("READY: " + path);
            tvStatus.setTextColor(0xFF81C784);
            btnLaunch.setEnabled(true);
            btnLaunch.setAlpha(1.0f);
            Toast.makeText(this, "RE2 PC Files Verified!", Toast.LENGTH_SHORT).show();
        } else {
            selectedGamePath = "";
            tvStatus.setText("NOT FOUND IN: " + path);
            tvStatus.setTextColor(0xFFE57373);
            btnLaunch.setEnabled(false);
            btnLaunch.setAlpha(0.4f);
        }
    }
}
