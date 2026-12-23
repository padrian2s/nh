package com.manuelmaly.hn.task;

import android.app.Activity;

import com.manuelmaly.hn.model.HNFeed;

import java.util.HashMap;
import java.util.Map;

/**
 * Loads the next page of a feed. As in {@link HNFeedTaskMainFeed}, there is
 * one task per feed path, and the path is passed to the finished handler as
 * tag.
 */
public class HNFeedTaskLoadMore extends HNFeedTaskBase {

    public static final String BROADCAST_INTENT_ID = "HNFeedLoadMore";

    private static final Map<String, HNFeedTaskLoadMore> instances = new HashMap<String, HNFeedTaskLoadMore>();

    private HNFeed mFeedToAttachResultsTo;

    private static HNFeedTaskLoadMore getInstance(String feedPath, int taskCode) {
        synchronized (instances) {
            HNFeedTaskLoadMore task = instances.get(feedPath);
            if (task == null) {
                task = new HNFeedTaskLoadMore(feedPath, taskCode);
                instances.put(feedPath, task);
            }
            return task;
        }
    }

    private HNFeedTaskLoadMore(String feedPath, int taskCode) {
        super(BROADCAST_INTENT_ID + ":" + feedPath, taskCode);
        setTag(feedPath);
    }

    @Override
    protected String getFeedURL() {
        return mFeedToAttachResultsTo.getNextPageURL();
    }

    public static void start(Activity activity, ITaskFinishedHandler<HNFeed> finishedHandler,
        HNFeed feedToAttachResultsTo, String feedPath, int taskCode) {
        HNFeedTaskLoadMore task = getInstance(feedPath, taskCode);
        task.setOnFinishedHandler(activity, finishedHandler, HNFeed.class);
        task.setFeedToAttachResultsTo(feedToAttachResultsTo);
        if (task.isRunning())
            task.cancel();
        task.startInBackground();
    }

    public static boolean isRunning(String feedPath, int taskCode) {
        return getInstance(feedPath, taskCode).isRunning();
    }

    public void setFeedToAttachResultsTo(HNFeed feedToAttachResultsTo) {
        mFeedToAttachResultsTo = feedToAttachResultsTo;
    }

}
