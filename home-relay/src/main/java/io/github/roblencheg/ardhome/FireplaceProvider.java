package io.github.roblencheg.ardhome;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.FileNotFoundException;
import java.io.IOException;

public final class FireplaceProvider extends ContentProvider {
    static final Uri CLIP = Uri.parse("content://io.github.roblencheg.ardhome.wallpaper/fireplace.mp4");
    static final String MIME = "video/mp4";
    static final String ASSET = "fireplace.mp4";
    private static final String NAME = "Fireplace-AR-DY001.mp4";

    @Override public boolean onCreate() {
        return true;
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode) throws FileNotFoundException {
        if (!CLIP.equals(uri) || !"r".equals(mode) || getContext() == null) {
            throw new FileNotFoundException("The selected video is read-only");
        }
        try {
            return getContext().getAssets().openFd(ASSET);
        } catch (IOException error) {
            FileNotFoundException missing = new FileNotFoundException("Fireplace video is unavailable");
            missing.initCause(error);
            throw missing;
        }
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        String[] columns = projection != null ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(columns, 1);
        try (AssetFileDescriptor descriptor = openAssetFile(uri, "r")) {
            MatrixCursor.RowBuilder row = cursor.newRow();
            for (String column : columns) {
                if (OpenableColumns.DISPLAY_NAME.equals(column)) {
                    row.add(NAME);
                } else if (OpenableColumns.SIZE.equals(column)) {
                    row.add(descriptor.getLength());
                } else {
                    row.add(null);
                }
            }
        } catch (IOException ignored) {
            return cursor;
        }
        return cursor;
    }

    @Override public String getType(Uri uri) {
        return CLIP.equals(uri) ? MIME : null;
    }

    @Override public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override public int delete(Uri uri, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }

    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }
}
