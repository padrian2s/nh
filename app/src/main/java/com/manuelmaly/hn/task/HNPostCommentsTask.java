package com.manuelmaly.hn.task;

import android.app.Activity;
import android.util.Log;

import com.manuelmaly.hn.App;
import com.manuelmaly.hn.model.HNPostComments;
import com.manuelmaly.hn.parser.HNCommentsParser;
import com.manuelmaly.hn.parser.HNLatestCommentsParser;
import com.manuelmaly.hn.reuse.CancelableRunnable;
import com.manuelmaly.hn.server.HNCredentials;
import com.manuelmaly.hn.server.IAPICommand;
import com.manuelmaly.hn.server.IAPICommand.RequestType;
import com.manuelmaly.hn.server.StringDownloadCommand;
import com.manuelmaly.hn.util.FileUtil;

import java.util.HashMap;

/**
 * Loads a page of comments. There is one task per URL, each with its own
 * broadcast, so comments of different posts or views cannot be mixed up. The
 * URL is passed to the finished handler as tag.
 */
public class HNPostCommentsTask extends BaseTask<HNPostComments> {

    public static final String BROADCAST_INTENT_ID = "HNPostComments";
    private static final String THREAD_URL = "https://news.ycombinator.com/item?id=";
    private static final String LATEST_URL = "https://news.ycombinator.com/latest?id=";

    private static HashMap<String, HNPostCommentsTask> runningInstances = new HashMap<String, HNPostCommentsTask>();

    private String mURL;

    private HNPostCommentsTask(String url, int taskCode) {
        super(BROADCAST_INTENT_ID + ":" + url, taskCode);
        mURL = url;
        setTag(url);
    }

    /** All comments of a post as threads. */
    public static String getThreadURL(String postID) {
        return THREAD_URL + postID;
    }

    /** First page of a post's comments, newest first. */
    public static String getLatestURL(String postID) {
        return LATEST_URL + postID;
    }

    /**
     * I know, Singleton is generally a no-no, but the only other option would
     * be to store the currently running HNPostCommentsTasks in the App object,
     * which I consider far worse. If you find a better solution, please tweet
     * me at @manuelmaly
     *
     * @return
     */
    private static HNPostCommentsTask getInstance(String url, int taskCode) {
        synchronized (HNPostCommentsTask.class) {
            if (!runningInstances.containsKey(url))
                runningInstances.put(url, new HNPostCommentsTask(url, taskCode));
            return runningInstances.get(url);
        }
    }

    public static void startOrReattach(Activity activity, ITaskFinishedHandler<HNPostComments> finishedHandler,
        String url, int taskCode) {
        HNPostCommentsTask task = getInstance(url, taskCode);
        task.setOnFinishedHandler(activity, finishedHandler, HNPostComments.class);
        if (!task.isRunning())
            task.startInBackground();
    }

    public static boolean isRunning(String url) {
        return getInstance(url, 0).isRunning();
    }

    @Override
    public CancelableRunnable getTask() {
        return new HNPostCommentsTaskRunnable();
    }

    class HNPostCommentsTaskRunnable extends CancelableRunnable {

        StringDownloadCommand mFeedDownload;

        @Override
        public void run() {
            mFeedDownload = new StringDownloadCommand(mURL, new HashMap<String, String>(),
                RequestType.GET, false, null, App.getInstance(), HNCredentials.getCookieStore(App.getInstance()));
            mFeedDownload.run();

            if (mCancelled)
                mErrorCode = IAPICommand.ERROR_CANCELLED_BY_USER;
            else
                mErrorCode = mFeedDownload.getErrorCode();

            if (!mCancelled && mErrorCode == IAPICommand.ERROR_NONE) {
                boolean isThread = mURL.startsWith(THREAD_URL);
                HNCommentsParser commentsParser = isThread ? new HNCommentsParser() : new HNLatestCommentsParser();
                try {
                    mResult = commentsParser.parse(mFeedDownload.getResponseContent());
                    if (isThread)
                        FileUtil.setLastHNPostComments(mResult, mURL.substring(THREAD_URL.length()));
                } catch (Exception e) {
                    Log.e("HNFeedTask", "Parse error!", e);
                }
            }

            if (mResult == null)
                mResult = new HNPostComments();
        }

        @Override
        public void onCancelled() {
            mFeedDownload.cancel();
        }

    }

}
