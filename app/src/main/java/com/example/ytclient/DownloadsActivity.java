package com.example.ytclient;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.text.format.Formatter;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.ytclient.download.Downloader;

import java.util.ArrayList;
import java.util.List;

public class DownloadsActivity extends Activity {

    private static class Row {
        long id;
        String title;
        int status;
        long done;
        long total;
    }

    private DownloadManager dm;
    private final List<Row> rows = new ArrayList<Row>();
    private BaseAdapter adapter;
    private final Handler handler = new Handler();
    private EditText input;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Paste a direct file link");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        Button go = new Button(this);
        go.setText("Download");
        bar.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(go, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = new TextView(this);
        hint.setText("Saved in this app's Downloads folder. Tap to open, long-press to delete.");
        hint.setTextSize(12);
        hint.setPadding(0, dp(6), 0, dp(6));
        root.addView(hint);

        ListView list = new ListView(this);
        TextView empty = new TextView(this);
        empty.setText("No downloads yet");
        empty.setPadding(0, dp(24), 0, 0);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(empty);
        list.setEmptyView(empty);
        setContentView(root);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return rows.size(); }
            @Override public Object getItem(int i) { return rows.get(i); }
            @Override public long getItemId(int i) { return rows.get(i).id; }

            @Override
            public View getView(int i, View convertView, ViewGroup parent) {
                Row r = rows.get(i);
                Context c = DownloadsActivity.this;
                LinearLayout l = new LinearLayout(c);
                l.setOrientation(LinearLayout.VERTICAL);
                l.setPadding(0, dp(8), 0, dp(8));
                TextView t = new TextView(c);
                t.setText(r.title);
                t.setTextSize(15);
                l.addView(t);
                TextView s = new TextView(c);
                s.setTextSize(12);
                s.setText(statusText(r));
                l.addView(s);
                if (r.status == DownloadManager.STATUS_RUNNING || r.status == DownloadManager.STATUS_PENDING
                        || r.status == DownloadManager.STATUS_PAUSED) {
                    ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
                    pb.setMax(100);
                    pb.setProgress(r.total > 0 ? (int) (r.done * 100 / r.total) : 0);
                    l.addView(pb, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                return l;
            }
        };
        list.setAdapter(adapter);

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                open(rows.get(position));
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                final Row r = rows.get(position);
                new AlertDialog.Builder(DownloadsActivity.this)
                        .setTitle("Delete this download?")
                        .setMessage(r.title)
                        .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                dm.remove(r.id);
                                refresh();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            }
        });

        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String url = input.getText().toString().trim();
                if (!(url.startsWith("http://") || url.startsWith("https://"))) {
                    Toast.makeText(DownloadsActivity.this, "Enter a link starting with http:// or https://",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                input.setText("");
                Downloader.start(DownloadsActivity.this, url, true, new Downloader.Callback() {
                    @Override public void onQueued(String fileName) {
                        Toast.makeText(DownloadsActivity.this, "Downloading " + fileName, Toast.LENGTH_SHORT).show();
                        refresh();
                    }
                    @Override public void onError(String message) {
                        Toast.makeText(DownloadsActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private String statusText(Row r) {
        switch (r.status) {
            case DownloadManager.STATUS_SUCCESSFUL:
                return "Completed (" + Formatter.formatShortFileSize(this, r.total > 0 ? r.total : r.done) + ")";
            case DownloadManager.STATUS_FAILED:
                return "Failed";
            case DownloadManager.STATUS_PAUSED:
                return "Paused";
            case DownloadManager.STATUS_PENDING:
                return "Waiting...";
            default:
                if (r.total > 0) {
                    return (r.done * 100 / r.total) + "%  " + Formatter.formatShortFileSize(this, r.done)
                            + " / " + Formatter.formatShortFileSize(this, r.total);
                }
                return Formatter.formatShortFileSize(this, r.done);
        }
    }

    private void open(Row r) {
        if (r.status != DownloadManager.STATUS_SUCCESSFUL) return;
        Uri u = dm.getUriForDownloadedFile(r.id);
        String mime = dm.getMimeTypeForDownloadedFile(r.id);
        if (u == null) return;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(u, mime);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "No app can open this file", Toast.LENGTH_SHORT).show();
        }
    }

    private void refresh() {
        rows.clear();
        Cursor c = null;
        try {
            DownloadManager.Query q = new DownloadManager.Query();
            q.orderBy(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP, DownloadManager.Query.ORDER_DESCENDING);
            c = dm.query(q);
            if (c != null) {
                while (c.moveToNext()) {
                    Row r = new Row();
                    r.id = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_ID));
                    r.title = c.getString(c.getColumnIndex(DownloadManager.COLUMN_TITLE));
                    r.status = c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));
                    r.done = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    r.total = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    rows.add(r);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        adapter.notifyDataSetChanged();
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
