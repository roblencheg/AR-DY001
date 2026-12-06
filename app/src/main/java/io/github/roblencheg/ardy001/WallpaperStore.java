package io.github.roblencheg.ardy001;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.util.AtomicFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

final class WallpaperStore {
    private static final int MAX_EDGE = 1920;
    private static final long MAX_PIXELS_LEGACY = 120_000_000L;
    private final AtomicFile file;

    WallpaperStore(Context context) {
        file = new AtomicFile(new File(context.getFilesDir(), "wallpaper.jpg"));
    }

    boolean hasImage() {
        return file.getBaseFile().isFile();
    }

    Bitmap load() throws IOException {
        try (InputStream input = file.openRead()) {
            return BitmapFactory.decodeStream(input);
        }
    }

    Bitmap importImage(ContentResolver resolver, Uri source) throws IOException {
        Bitmap bitmap = decode(resolver, source);
        FileOutputStream output = file.startWrite();
        boolean written = false;
        try {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 89, output)) {
                throw new IOException("Unable to encode wallpaper");
            }
            file.finishWrite(output);
            written = true;
            return bitmap;
        } finally {
            if (!written) {
                file.failWrite(output);
            }
        }
    }

    private Bitmap decode(ContentResolver resolver, Uri source) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source),
                    (decoder, info, ignored) -> {
                        int width = info.getSize().getWidth();
                        int height = info.getSize().getHeight();
                        float scale = Math.min(1f, (float) MAX_EDGE / Math.max(width, height));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                        decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                                Math.max(1, Math.round(height * scale)));
                    });
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = open(resolver, source)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth < 1 || options.outHeight < 1
                || (long) options.outWidth * options.outHeight > MAX_PIXELS_LEGACY) {
            throw new IOException("Unsupported wallpaper dimensions");
        }
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > MAX_EDGE) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        try (InputStream input = open(resolver, source)) {
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) {
                throw new IOException("Unsupported wallpaper format");
            }
            return bitmap;
        }
    }

    private InputStream open(ContentResolver resolver, Uri source) throws IOException {
        InputStream input = resolver.openInputStream(source);
        if (input == null) {
            throw new IOException("Unable to open wallpaper");
        }
        return input;
    }
}
