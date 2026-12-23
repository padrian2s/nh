package com.manuelmaly.hn.util;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Knows when HN accounts were created. HN shows the names of new accounts in
 * green, but not in the pages it sends to us, so we ask its API.
 */
public class AccountAges {

    private static final String TAG = "AccountAges";
    private static final String CREATED_URL = "https://hacker-news.firebaseio.com/v0/user/%s/created.json";
    private static final long NEW_ACCOUNT_MILLIS = 14L * 24 * 60 * 60 * 1000;
    private static final int TIMEOUT_MILLIS = 10000;

    // Creation dates never change, so they are kept as long as the app runs
    private static final Map<String, Long> createdAt = new ConcurrentHashMap<String, Long>();
    // Includes failed requests, which are not repeated
    private static final Set<String> requested = Collections.synchronizedSet(new HashSet<String>());
    private static final ExecutorService executor = Executors.newFixedThreadPool(4);
    private static final Handler uiHandler = new Handler(Looper.getMainLooper());

    /**
     * Whether the account was less than two weeks old at the given time; false
     * as long as its age is unknown.
     */
    public static boolean wasNewAt(String userName, long timeMillis) {
        Long created = createdAt.get(userName);
        return created != null && timeMillis > 0 && timeMillis - created < NEW_ACCOUNT_MILLIS;
    }

    /**
     * Finds out the age of an account unless that has been done before.
     *
     * @param onLoaded run on the main thread if the age has been found out
     */
    public static void request(final String userName, final Runnable onLoaded) {
        if (!requested.add(userName))
            return;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    createdAt.put(userName, download(userName));
                    uiHandler.post(onLoaded);
                } catch (Exception e) {
                    Log.w(TAG, "Could not get the age of an account", e);
                }
            }
        });
    }

    private static long download(String userName) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(
                String.format(CREATED_URL, userName)).openConnection();
        connection.setConnectTimeout(TIMEOUT_MILLIS);
        connection.setReadTimeout(TIMEOUT_MILLIS);
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"));
            return Long.parseLong(reader.readLine().trim()) * 1000;
        } finally {
            connection.disconnect();
        }
    }
}
