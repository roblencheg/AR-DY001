package io.github.roblencheg.ardy001;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.view.Surface;
import android.view.TextureView;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

final class VideoWallpaperView extends TextureView implements TextureView.SurfaceTextureListener {
    private final File file;
    private final Consumer<Boolean> onFrame;
    private MediaPlayer player;
    private Surface surface;
    private boolean running;
    private boolean prepared;
    private int videoWidth;
    private int videoHeight;

    VideoWallpaperView(Context context, File file, Consumer<Boolean> onFrame) {
        super(context);
        this.file = file;
        this.onFrame = onFrame;
        setSurfaceTextureListener(this);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setRunning(boolean running) {
        this.running = running;
        if (player == null && running && isAvailable()) {
            prepare(getSurfaceTexture());
        } else if (prepared && player != null) {
            if (running) {
                player.start();
            } else {
                player.pause();
            }
        }
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
        if (running) {
            prepare(texture);
        }
    }

    private void prepare(SurfaceTexture texture) {
        if (texture == null || player != null) {
            return;
        }
        surface = new Surface(texture);
        MediaPlayer candidate = new MediaPlayer();
        player = candidate;
        try {
            candidate.setDataSource(file.getAbsolutePath());
            candidate.setSurface(surface);
            candidate.setVolume(0f, 0f);
            candidate.setOnPreparedListener(ready -> {
                if (ready != player) {
                    return;
                }
                ready.setLooping(true);
                prepared = true;
                if (running) {
                    ready.start();
                }
            });
            candidate.setOnVideoSizeChangedListener((source, width, height) -> {
                if (source == player) {
                    videoWidth = width;
                    videoHeight = height;
                    centerCrop();
                }
            });
            candidate.setOnInfoListener((source, what, extra) -> {
                if (source == player && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    centerCrop();
                    onFrame.accept(true);
                }
                return false;
            });
            candidate.setOnErrorListener((source, what, extra) -> {
                if (source == player) {
                    release();
                }
                return true;
            });
            candidate.prepareAsync();
        } catch (IOException | RuntimeException error) {
            release();
        }
    }

    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {
        centerCrop();
    }

    private void centerCrop() {
        int width = getWidth();
        int height = getHeight();
        if (videoWidth <= 0 || videoHeight <= 0 || width <= 0 || height <= 0) {
            return;
        }
        float scale = Math.max((float) width / videoWidth, (float) height / videoHeight);
        Matrix matrix = new Matrix();
        matrix.setScale(videoWidth * scale / width, videoHeight * scale / height,
                width / 2f, height / 2f);
        setTransform(matrix);
    }

    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
        release();
        return true;
    }

    @Override public void onSurfaceTextureUpdated(SurfaceTexture texture) {}

    private void release() {
        onFrame.accept(false);
        prepared = false;
        MediaPlayer oldPlayer = player;
        player = null;
        if (oldPlayer != null) {
            oldPlayer.release();
        }
        if (surface != null) {
            surface.release();
            surface = null;
        }
    }
}
