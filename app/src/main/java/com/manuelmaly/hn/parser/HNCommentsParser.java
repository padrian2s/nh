package com.manuelmaly.hn.parser;

import android.graphics.Color;

import com.manuelmaly.hn.App;
import com.manuelmaly.hn.Settings;
import com.manuelmaly.hn.model.HNComment;
import com.manuelmaly.hn.model.HNPostComments;
import com.manuelmaly.hn.util.HNHelper;

import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class HNCommentsParser extends BaseHTMLParser<HNPostComments> {

    @Override
    public HNPostComments parseDocument(Element doc) throws Exception {
        if (doc == null)
            return new HNPostComments();

        ArrayList<HNComment> comments = new ArrayList<HNComment>();

        Elements tableRows = doc.select("table tr table tr:has(table)");

        String currentUser = Settings.getUserName(App.getInstance());

        for (Element row : tableRows) {
            HNComment comment = parseComment(row, getLevel(row));
            if (comment != null)
                comments.add(comment);
        }

        // Just using table:eq(0) would return an extra table, so we use
        // get(0) instead, which only returns only the one we want
        Element header = doc.select("body table:eq(0)  tbody > tr:eq(2) > td:eq(0) > table").get(0);
        String headerHtml = null;

        // Five table rows is what it takes for the title, post information
        // And other boilerplate stuff.  More than five means we have something
        // Special
        if (header.select("tr").size() > 5) {
            HeaderParser headerParser = new HeaderParser();
            headerHtml = headerParser.parseDocument(header);
        }


        return new HNPostComments(comments, headerHtml, currentUser);
    }

    private int getLevel(Element row) {
        Element spacer = row.select("td:eq(0) img").first();
        return spacer == null ? 0 : Integer.parseInt(spacer.attr("width")) / 40;
    }

    /**
     * Parses a single comment
     * @param row The table row containing the comment
     * @param level The depth of the comment in its thread
     * @return null if the row contains no (visible) comment
     */
    protected HNComment parseComment(Element row, int level) {
        Element mainRowElement = row.select("td:eq(2)").first();
        if (mainRowElement == null)
            return null;

        Element mainCommentDiv = mainRowElement.select("div.commtext").first();
        if (mainCommentDiv == null)
            return null;

        // Parse the class attribute to get the comment color
        int commentColor = getCommentColor(mainCommentDiv.classNames());

        // In order to eliminate whitespace at the end of multi-line comments,
        // <p> tags are replaced with double <br/> tags.
        String text = mainCommentDiv.html()
                .replace("<span> </span>", "")
                .replace("<p>", "<br/><br/>")
                .replace("</p>", "");

        Element comHeadElement = mainRowElement.select("span.comhead").first();
        String author = comHeadElement.select("a[href*=user]").text();
        String timeAgo = comHeadElement.select("span.age").text();
        Element urlElement = comHeadElement.select("span.age a").first();
        String url = urlElement != null ? urlElement.attr("href") : null;

        Elements voteElements = row.select("td:eq(1) a");
        String upvoteUrl = getVoteUrl(voteElements.first());

        // We want to test for size because unlike first() calling .get(1)
        // Will throw an error if there are not two elements
        String downvoteUrl = voteElements.size() > 1 ? getVoteUrl(voteElements.get(1)) : null;

        HNComment comment = new HNComment(timeAgo, author, url, text, commentColor, level, false, upvoteUrl, downvoteUrl);
        comment.setCreatedAt(parseTime(comHeadElement.select("span.age").attr("title")));
        return comment;
    }

    /**
     * @param time UTC time like 2024-11-01T20:08:42, possibly followed by more
     * @return the time in milliseconds, or 0 if it cannot be parsed
     */
    private long parseTime(String time) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        Date date = format.parse(time, new ParsePosition(0));
        return date == null ? 0 : date.getTime();
    }

    /**
     * Parses out the url for voting from a given element
     * @param voteElement The element from which to parse out the voting url
     * @return The relative url to vote in the given direction for that comment
     */
    private String getVoteUrl(Element voteElement) {
        if (voteElement != null) {
            return voteElement.attr("href").contains("auth=") ?
                    HNHelper.resolveRelativeHNURL(voteElement.attr("href")) : null;
        }

        return null;
    }

    private int getCommentColor(Set<String> classNames) {
        if (classNames.contains("c00")) {
            return Color.BLACK;
        } else if (classNames.contains("c5a")) {
            return Color.rgb(0x5A, 0x5A, 0x5A);
        } else if (classNames.contains("c73")) {
            return Color.rgb(0x73, 0x73, 0x73);
        } else if (classNames.contains("c82")) {
            return Color.rgb(0x82, 0x82, 0x82);
        } else if (classNames.contains("c88")) {
            return Color.rgb(0x88, 0x88, 0x88);
        } else if (classNames.contains("c9c")) {
            return Color.rgb(0x9C, 0x9C, 0x9C);
        } else if (classNames.contains("cae")) {
            return Color.rgb(0xAE, 0xAE, 0xAE);
        } else if (classNames.contains("cbe")) {
            return Color.rgb(0xBE, 0xBE, 0xBE);
        } else if (classNames.contains("cce")) {
            return Color.rgb(0xCE, 0xCE, 0xCE);
        } else if (classNames.contains("cdd")) {
            return Color.rgb(0xDD, 0xDD, 0xDD);
        } else {
            return Color.BLACK;
        }
    }
}
