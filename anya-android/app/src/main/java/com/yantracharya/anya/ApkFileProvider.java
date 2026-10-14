package com.yantracharya.anya;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Zero-dependency ContentProvider to securely expose downloaded APKs to the Android PackageInstaller
 * via content:// URIs with read-only access.
 */
public class ApkFileProvider extends ContentProvider {

    private static String sAuthority = null;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public void attachInfo(Context context, ProviderInfo info) {
        super.attachInfo(context, info);
        sAuthority = info.authority;
    }

    /**
     * Build content URI for an update APK file.
     */
    public static Uri getUriForFile(Context context, File file) {
        String authority = sAuthority != null ? sAuthority : (context.getPackageName() + ".apkprovider");
        return new Uri.Builder()
                .scheme("content")
                .authority(authority)
                .path(file.getName())
                .build();
    }

    private File getFileForUri(Uri uri) throws FileNotFoundException {
        Context context = getContext();
        if (context == null) {
            throw new FileNotFoundException("ContentProvider context is null");
        }
        File updatesDir = new File(context.getExternalCacheDir(), "updates");
        if (!updatesDir.exists()) {
            updatesDir = new File(context.getCacheDir(), "updates");
        }
        String path = uri.getPath();
        if (path == null) {
            throw new FileNotFoundException("Invalid URI path");
        }
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        File target = new File(updatesDir, path);
        try {
            String targetPath = target.getCanonicalPath();
            String allowedPath = updatesDir.getCanonicalPath();
            if (!targetPath.startsWith(allowedPath)) {
                throw new SecurityException("Access denied: path traversal detected");
            }
        } catch (IOException e) {
            throw new FileNotFoundException("Cannot canonicalize path: " + e.getMessage());
        }
        if (!target.exists()) {
            throw new FileNotFoundException("File not found: " + target.getAbsolutePath());
        }
        return target;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = getFileForUri(uri);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        try {
            File file = getFileForUri(uri);
            if (projection == null) {
                projection = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            }
            MatrixCursor cursor = new MatrixCursor(projection, 1);
            MatrixCursor.RowBuilder row = cursor.newRow();
            for (String col : projection) {
                if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                    row.add(file.getName());
                } else if (OpenableColumns.SIZE.equals(col)) {
                    row.add(file.length());
                } else {
                    row.add(null);
                }
            }
            return cursor;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
