package io.github.roblencheg.ardhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import android.widget.Toast;

import java.io.IOException;

public final class FireplacePickerActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent request = getIntent();
        if (!Intent.ACTION_GET_CONTENT.equals(request.getAction()) || getCallingPackage() == null) {
            finish();
            return;
        }

        try (AssetFileDescriptor descriptor = getAssets().openFd(FireplaceProvider.ASSET)) {
            if (descriptor.getLength() <= 0) {
                finish();
                return;
            }
        } catch (IOException error) {
            Toast.makeText(this, "В этой сборке видео камина недоступно", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        new AlertDialog.Builder(this).setTitle("Камин")
                .setMessage("Видеообои · 720p · без звука")
                .setPositiveButton("Установить обои", (dialog, button) -> {
                    Intent result = new Intent().setDataAndType(FireplaceProvider.CLIP, FireplaceProvider.MIME)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    result.setClipData(ClipData.newRawUri("Камин", FireplaceProvider.CLIP));
                    setResult(RESULT_OK, result);
                    finish();
                })
                .setNegativeButton("Отмена", (dialog, button) -> finish())
                .setOnCancelListener(dialog -> finish()).show();
    }
}
