package com.manuelmaly.hn.parser;

import com.manuelmaly.hn.App;
import com.manuelmaly.hn.Settings;
import com.manuelmaly.hn.model.HNComment;
import com.manuelmaly.hn.model.HNPostComments;
import com.manuelmaly.hn.util.HNHelper;

import org.jsoup.nodes.Element;

import java.util.ArrayList;

/**
 * Parses HN's /latest page: a flat, paged list of a post's comments, newest
 * first.
 */
public class HNLatestCommentsParser extends HNCommentsParser {

    @Override
    public HNPostComments parseDocument(Element doc) throws Exception {
        if (doc == null)
            return new HNPostComments();

        ArrayList<HNComment> comments = new ArrayList<HNComment>();
        for (Element row : doc.select("tr.athing")) {
            HNComment comment = parseComment(row, 0);
            if (comment == null)
                continue;
            Element parent = row.select("span.navs a:matches(^parent$)").first();
            if (parent != null)
                comment.setParentLink(parent.attr("href"));
            comments.add(comment);
        }

        HNPostComments result = new HNPostComments(comments, null, Settings.getUserName(App.getInstance()));
        Element more = doc.select("a.morelink").first();
        if (more != null)
            result.setNextPageURL(HNHelper.resolveRelativeHNURL(more.attr("href")));
        return result;
    }

}
