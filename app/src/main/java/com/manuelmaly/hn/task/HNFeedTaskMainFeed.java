package com.manuelmaly.hn.task;

import android.app.Activity;

import com.manuelmaly.hn.model.HNFeed;
import com.manuelmaly.hn.util.HNHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Loads the first page of a feed. There is one task per feed path, each with
 * its own broadcast, so results of different feeds cannot be mixed up. The
 * feed path is passed to the finished handler as tag.
 */
public class HNFeedTaskMainFeed extends HNFeedTaskBase {

    public static final String PATH_FRONT_PAGE = "";
    public static final String BROADCAST_INTENT_ID = "HNFeedMain";

    private static final Map<String, HNFeedTaskMainFeed> instances = new HashMap<String, HNFeedTaskMainFeed>();

    private final String mFeedPath;

    private static HNFeedTaskMainFeed getInstance(String feedPath, int taskCode) {
        synchronized (instances) {
            HNFeedTaskMainFeed task = instances.get(feedPath);
            if (task == null) {
                task = new HNFeedTaskMainFeed(feedPath, taskCode);
                instances.put(feedPath, task);
            }
            return task;
        }
    }

    private HNFeedTaskMainFeed(String feedPath, int taskCode) {
        super(BROADCAST_INTENT_ID + ":" + feedPath, taskCode);
        mFeedPath = feedPath;
        setTag(feedPath);
    }

    @Override
    protected String getFeedURL() {
        return HNHelper.resolveRelativeHNURL(mFeedPath);
    }

    @Override
    protected boolean shouldCacheResult() {
        return PATH_FRONT_PAGE.equals(mFeedPath);
    }

    public static void startOrReattach(Activity activity, ITaskFinishedHandler<HNFeed> finishedHandler,
        String feedPath, int taskCode) {
        HNFeedTaskMainFeed task = getInstance(feedPath, taskCode);
        task.setOnFinishedHandler(activity, finishedHandler, HNFeed.class);
        if (!task.isRunning())
            task.startInBackground();
    }

}
