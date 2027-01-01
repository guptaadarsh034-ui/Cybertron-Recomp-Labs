package com.winlator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.Toast;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.core.WineUtils;
import com.winlator.win32.MSLink;
import com.winlator.xenvironment.RootFS;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Imports a user-owned WFC PC installation through Android's Storage Access Framework.
 * Files are copied into the managed Winlator container; the game is never bundled.
 */
public final class WfcGameImportActivity extends Activity {
    private static final int REQUEST_GAME_FOLDER = 7301;
    private static final String CONTAINER_MARKER = "cybertronWfcOnly";
    private static final long MAX_IMPORT_BYTES = 20L * 1024L * 1024L * 1024L;
    private static final int MAX_IMPORT_FILES = 30000;
    private ProgressDialog progress;
    private long copiedBytes;
    private int copiedFiles;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        new AlertDialog.Builder(this)
            .setTitle("Import your WFC PC game")
            .setMessage("Select the folder containing your legally obtained Transformers: War for Cybertron PC installation. The files are copied into the private Cybertron WFC container on this device.")
            .setNegativeButton("Cancel", (d, w) -> finish())
            .setPositiveButton("Choose folder", (d, w) -> chooseFolder())
            .setOnCancelListener(d -> finish()).show();
    }

    private void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_GAME_FOLDER);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_GAME_FOLDER) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) { finish(); return; }
        Uri tree = data.getData();
        int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
        try { getContentResolver().takePersistableUriPermission(tree, flags); } catch (Exception ignored) {}
        importFolder(tree);
    }

    private void importFolder(Uri tree) {
        ContainerManager manager = new ContainerManager(this);
        Container target = null;
        for (Container c : manager.getContainers()) {
            if ("1".equals(c.getExtra(CONTAINER_MARKER))) { target = c; break; }
        }
        if (target == null) {
            Toast.makeText(this, "Cybertron WFC container is not ready. Reopen the app and wait for setup.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        final Container container = target;
        File destination = new File(container.getRootDir(), ".wine/drive_c/CybertronWFC");
        if (!destination.exists() && !destination.mkdirs()) {
            Toast.makeText(this, "Cannot create the WFC game folder. Check free storage.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        progress = new ProgressDialog(this);
        progress.setTitle("Importing WFC game files");
        progress.setMessage("Copying into the private container. Keep the app open.");
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();
        new Thread(() -> {
            try {
                copyDirectory(tree, destination);
                List<File> executables = new ArrayList<>();
                collectExecutables(destination, executables, 0);
                Collections.sort(executables, Comparator.comparingInt(WfcGameImportActivity::rankExecutable)
                    .thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
                runOnUiThread(() -> {
                    progress.dismiss();
                    if (executables.isEmpty()) {
                        Toast.makeText(this, "Files copied, but no Windows .exe was found. Select the correct game installation folder.", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    String[] names = new String[executables.size()];
                    for (int i = 0; i < executables.size(); i++) names[i] = executables.get(i).getName() + " — " + relativeTo(destination, executables.get(i));
                    new AlertDialog.Builder(this).setTitle("Choose the WFC game executable")
                        .setItems(names, (dialog, which) -> createShortcut(manager, container, executables.get(which)))
                        .setOnCancelListener(d -> finish()).show();
                });
            }
            catch (Exception error) {
                runOnUiThread(() -> {
                    if (progress != null && progress.isShowing()) progress.dismiss();
                    Toast.makeText(this, "Game import failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        }, "WfcGameImporter").start();
    }

    private void copyDirectory(Uri tree, File destination) throws Exception {
        String rootId = DocumentsContract.getTreeDocumentId(tree);
        Uri rootDoc = DocumentsContract.buildDocumentUriUsingTree(tree, rootId);
        copyChildren(tree, rootDoc, destination, 0);
    }

    private void copyChildren(Uri tree, Uri parent, File destination, int depth) throws Exception {
        if (depth > 32) throw new IllegalStateException("Folder nesting exceeds the import safety limit.");
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent));
        String[] columns = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor cursor = getContentResolver().query(children, columns, null, null, null)) {
            if (cursor == null) throw new IllegalStateException("Android could not read the selected folder.");
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                String name = safeName(cursor.getString(1));
                String mime = cursor.getString(2);
                Uri child = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                File out = new File(destination, name);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    if (!out.isDirectory() && !out.mkdirs()) throw new IllegalStateException("Cannot create folder " + name);
                    copyChildren(tree, child, out, depth + 1);
                } else {
                    if (++copiedFiles > MAX_IMPORT_FILES) throw new IllegalStateException("Game installation contains too many files.");
                    File parentDir = out.getParentFile();
                    if (parentDir != null && !parentDir.isDirectory() && !parentDir.mkdirs()) throw new IllegalStateException("Cannot create destination folder.");
                    File temp = new File(out.getPath() + ".cybertron-tmp");
                    try (InputStream in = getContentResolver().openInputStream(child);
                         FileOutputStream stream = new FileOutputStream(temp)) {
                        if (in == null) throw new IllegalStateException("Cannot read " + name);
                        byte[] buffer = new byte[128 * 1024];
                        int count;
                        while ((count = in.read(buffer)) != -1) {
                            copiedBytes += count;
                            if (copiedBytes > MAX_IMPORT_BYTES) throw new IllegalStateException("Import exceeds the 20 GiB safety limit.");
                            stream.write(buffer, 0, count);
                        }
                        stream.getFD().sync();
                    }
                    if (out.exists() && !out.delete()) throw new IllegalStateException("Cannot replace existing " + name);
                    if (!temp.renameTo(out)) throw new IllegalStateException("Cannot finish copying " + name);
                }
            }
        }
    }

    private static String safeName(String value) {
        if (value == null || value.isEmpty() || value.equals(".") || value.equals("..") ||
            value.contains("/") || value.contains("\\") || value.indexOf('\0') >= 0) {
            throw new IllegalStateException("The selected folder contains an invalid file name.");
        }
        return value;
    }

    private static void collectExecutables(File dir, List<File> out, int depth) {
        if (depth > 32 || out.size() >= 500) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) collectExecutables(f, out, depth + 1);
            else if (f.isFile() && f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".exe")) out.add(f);
        }
    }

    private static int rankExecutable(File file) {
        String n = file.getName().toLowerCase(java.util.Locale.ROOT);
        if (n.equals("twfc.exe")) return 0;
        if (n.contains("transformers") && n.endsWith(".exe")) return 1;
        if (n.contains("cybertron") && n.endsWith(".exe")) return 2;
        return 10;
    }

    private static String relativeTo(File root, File file) {
        return file.getAbsolutePath().substring(root.getAbsolutePath().length() + 1);
    }

    private void createShortcut(ContainerManager manager, Container container, File executable) {
        String dosPath = WineUtils.unixToDOSPath(executable.getPath(), container);
        if (dosPath == null || !dosPath.matches("^[A-Za-z]:\\\\.+")) {
            Toast.makeText(this, "Could not map the imported executable into the WFC container.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        File desktopDir = new File(container.getUserDir(), "Desktop");
        if (!desktopDir.isDirectory() && !desktopDir.mkdirs()) {
            Toast.makeText(this, "Could not create the WFC game shortcut folder.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        String shortcutName = "Transformers War for Cybertron";
        File desktopFile = new File(desktopDir, shortcutName + ".desktop");
        File linkFile = new File(desktopDir, shortcutName + ".lnk");
        if (desktopFile.exists()) desktopFile.delete();
        MSLink.LinkInfo link = new MSLink.LinkInfo();
        link.targetPath = dosPath;
        link.iconLocation = dosPath;
        link.fileSize = (int)Math.min(executable.length(), Integer.MAX_VALUE);
        link.isDirectory = false;
        if (!MSLink.createFile(link, linkFile)) {
            Toast.makeText(this, "Could not create the Windows shortcut link.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < dosPath.length(); i++) {
            char ch = dosPath.charAt(i);
            if (ch == '\\\\') escaped.append("\\\\\\\\\\\\\\\\");
            else if (ch == ' ' && (i == 0 || dosPath.charAt(i - 1) != '\\\\')) escaped.append("\\\\ ");
            else escaped.append(ch);
        }
        String entry = "[Desktop Entry]\\n" +
            "Name=" + shortcutName + "\\n" +
            "Exec=env WINEPREFIX=\\\"" + RootFS.WINEPREFIX + "\\\" wine " + escaped + "\\n" +
            "Type=Application\\nStartupNotify=true\\n" +
            "StartupWMClass=" + executable.getName().toLowerCase(java.util.Locale.ROOT) + "\\n";
        try (FileOutputStream output = new FileOutputStream(desktopFile)) {
            output.write(entry.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception error) {
            linkFile.delete();
            Toast.makeText(this, "Could not write the WFC launch shortcut: " + error.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        manager.activateContainer(container);
        Toast.makeText(this, "WFC game shortcut created. Open it from the game screen.", Toast.LENGTH_LONG).show();
        Intent home = new Intent(this, MainActivity.class);
        home.putExtra("selected_menu_item_id", R.id.menu_item_shortcuts);
        home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(home);
        finish();
    }
}
