package com.streamsets.pipeline.lib.xml.xpath;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.impl.XMLChar;
import com.streamsets.pipeline.lib.xml.Constants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.xml.stream.events.XMLEvent;

public class XPathMatchingEventTracker {
   private final Map namespaces = new HashMap();
   private final ArrayList matchersByDepth = new ArrayList();
   private int depth = 0;
   private int matchesThroughDepth = 0;

   public XPathMatchingEventTracker(String xPath, Map namespaces) {
      if (namespaces != null) {
         this.namespaces.putAll(namespaces);
      }

      if (xPath != null) {
         boolean ignoreNamespaces;
         if (xPath != null && XMLChar.isValidName(xPath)) {
            xPath = "*[1]" + Constants.PATH_SEPARATOR + xPath;
            ignoreNamespaces = true;
         } else {
            ignoreNamespaces = false;
         }

         String[] var4 = xPath.split(Constants.PATH_SEPARATOR);
         int var5 = var4.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            String xPathPart = var4[var6];
            if (!Strings.isNullOrEmpty(xPathPart)) {
               this.matchersByDepth.add(new ElementMatcherImpl(xPathPart, namespaces, ignoreNamespaces));
            }
         }
      }

   }

   public MatchStatus isMatch(XMLEvent event) {
      if (event.isStartElement()) {
         ++this.depth;
         if (this.depth > this.matchersByDepth.size()) {
            return MatchStatus.ELEMENT_NOT_MATCH;
         } else if (this.depth - 1 > this.matchesThroughDepth) {
            return MatchStatus.ELEMENT_NOT_MATCH;
         } else {
            ElementMatcher matcher = (ElementMatcher)this.matchersByDepth.get(this.depth - 1);
            if (matcher.checkStartElement(event.asStartElement())) {
               this.matchesThroughDepth = this.depth;
               return this.matchesThroughDepth == this.matchersByDepth.size() ? MatchStatus.ELEMENT_MATCH : MatchStatus.UNDETERMINED;
            } else {
               return MatchStatus.ELEMENT_NOT_MATCH;
            }
         }
      } else if (event.isEndElement()) {
         --this.depth;
         if (this.matchesThroughDepth > this.depth) {
            this.matchesThroughDepth = this.depth;
         }

         return MatchStatus.UNDETERMINED;
      } else {
         return MatchStatus.UNDETERMINED;
      }
   }
}
