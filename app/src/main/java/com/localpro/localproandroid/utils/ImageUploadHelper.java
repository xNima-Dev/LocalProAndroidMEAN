package com.localpro.localproandroid.utils;

import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.Buffer;
import okio.BufferedSink;
import okio.ForwardingSink;
import okio.Okio;
import okio.Sink;

/**
 * Validates, downsamples/compresses document images to <= 5 MB, and tracks multipart upload bytes.
 */
public final class ImageUploadHelper {

    private static final int MAX_DIMENSION_PX = 1600;

    private ImageUploadHelper() {}

    public static final class PreparedImage {
        public final File file;
        public final String mimeType;
        public final Uri fileUri;

        public PreparedImage(File file, String mimeType) {
            this.file = file;
            this.mimeType = mimeType;
            this.fileUri = Uri.fromFile(file);
        }
    }

    public static PreparedImage validateAndCompress(ContentResolver resolver,
                                                    File cacheDir,
                                                    String prefix,
                                                    Uri sourceUri) throws IOException {
        if (resolver == null || cacheDir == null || sourceUri == null) {
            throw new IOException("Invalid image source");
        }

        String mimeType = resolver.getType(sourceUri);
        String displayName = queryDisplayName(resolver, sourceUri);

        if (mimeType == null && displayName != null) {
            int dot = displayName.lastIndexOf('.');
            if (dot >= 0 && dot < displayName.length() - 1) {
                String ext = displayName.substring(dot + 1).toLowerCase();
                mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            }
        }

        boolean validMime = OnboardingValidator.isSupportedDocumentMimeType(mimeType);
        boolean validExt = OnboardingValidator.isSupportedDocumentExtension(displayName)
                || OnboardingValidator.isSupportedDocumentExtension(sourceUri.getPath());
        if (!validMime && !validExt) {
            throw new IOException("Only JPG or PNG images are allowed");
        }

        boolean isPng = (mimeType != null && mimeType.toLowerCase().contains("png"))
                || (displayName != null && displayName.toLowerCase().endsWith(".png"));

        byte[] rawBytes = readAllBytes(resolver, sourceUri);
        if (rawBytes.length == 0) {
            throw new IOException("Selected image is empty");
        }

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Could not decode the selected image");
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX);
        Bitmap bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length, decodeOpts);
        if (bitmap == null) {
            throw new IOException("Could not process the selected image");
        }

        Bitmap scaled = scaleDownIfNeeded(bitmap, MAX_DIMENSION_PX);
        if (scaled != bitmap) {
            bitmap.recycle();
        }

        File outDir = new File(cacheDir, "compressed");
        if (!outDir.exists()) {
            outDir.mkdirs();
        }

        byte[] compressedBytes;
        String outExt;
        String outMime;

        if (isPng && scaled.hasAlpha()) {
            ByteArrayOutputStream pngStream = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.PNG, 100, pngStream);
            compressedBytes = pngStream.toByteArray();
            if (OnboardingValidator.isWithinMaxFileSize(compressedBytes.length)) {
                outExt = ".png";
                outMime = "image/png";
            } else {
                compressedBytes = compressJpegUnderLimit(scaled);
                outExt = ".jpg";
                outMime = "image/jpeg";
            }
        } else {
            compressedBytes = compressJpegUnderLimit(scaled);
            outExt = ".jpg";
            outMime = "image/jpeg";
        }
        scaled.recycle();

        if (!OnboardingValidator.isWithinMaxFileSize(compressedBytes.length)) {
            throw new IOException("Compressed image exceeds 5 MB limit. Please choose a smaller photo.");
        }

        File outFile = new File(outDir, prefix + "_" + System.currentTimeMillis() + outExt);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(compressedBytes);
            fos.flush();
        }

        return new PreparedImage(outFile, outMime);
    }

    private static byte[] compressJpegUnderLimit(Bitmap bitmap) {
        int[] qualities = {85, 72, 58, 45};
        byte[] result = new byte[0];
        for (int q : qualities) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, baos);
            result = baos.toByteArray();
            if (OnboardingValidator.isWithinMaxFileSize(result.length)) {
                return result;
            }
        }
        return result;
    }

    private static int calculateInSampleSize(int width, int height, int maxDim) {
        int inSampleSize = 1;
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private static Bitmap scaleDownIfNeeded(Bitmap src, int maxDim) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) {
            return src;
        }
        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
        int targetW = Math.max(1, Math.round(w * ratio));
        int targetH = Math.max(1, Math.round(h * ratio));
        return Bitmap.createScaledBitmap(src, targetW, targetH, true);
    }

    private static String queryDisplayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx != -1 && cursor.moveToFirst()) {
                    return cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {}
        return uri.getLastPathSegment();
    }

    private static byte[] readAllBytes(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream is = resolver.openInputStream(uri);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (is == null) {
                throw new IOException("Unable to open image");
            }
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }

    public interface ByteProgressListener {
        void onBytesWritten(long deltaBytes);
    }

    /**
     * RequestBody wrapper that reports uploaded bytes for live upload progress bars.
     */
    public static final class CountingRequestBody extends RequestBody {
        private final RequestBody delegate;
        private final ByteProgressListener listener;

        public CountingRequestBody(RequestBody delegate, ByteProgressListener listener) {
            this.delegate = delegate;
            this.listener = listener;
        }

        @Override
        public MediaType contentType() {
            return delegate.contentType();
        }

        @Override
        public long contentLength() throws IOException {
            return delegate.contentLength();
        }

        @Override
        public void writeTo(BufferedSink sink) throws IOException {
            Sink countingSink = new ForwardingSink(sink) {
                @Override
                public void write(Buffer source, long byteCount) throws IOException {
                    super.write(source, byteCount);
                    if (listener != null && byteCount > 0) {
                        listener.onBytesWritten(byteCount);
                    }
                }
            };
            BufferedSink bufferedSink = Okio.buffer(countingSink);
            delegate.writeTo(bufferedSink);
            bufferedSink.flush();
        }
    }
}
