package com.streamsets.pipeline.lib.xml.xpath;

import java.util.Map;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.events.XMLEvent;
import javax.xml.stream.util.EventReaderDelegate;

public class XPathMatchingEventReader extends EventReaderDelegate {
   private final XPathMatchingEventTracker eventTracker;
   private MatchStatus lastElementMatchResult;
   private XMLEvent lastMatchingEvent;

   public XPathMatchingEventReader(XMLEventReader delegate, String xPath, Map namespaces) {
      super(delegate);
      this.lastElementMatchResult = MatchStatus.UNDETERMINED;
      this.eventTracker = new XPathMatchingEventTracker(xPath, namespaces);
   }

   public XMLEvent nextEvent() throws XMLStreamException {
      XMLEvent event = super.nextEvent();
      MatchStatus result = this.eventTracker.isMatch(event);
      if (!result.equals(MatchStatus.UNDETERMINED)) {
         this.lastElementMatchResult = result;
         if (result.equals(MatchStatus.ELEMENT_MATCH)) {
            this.lastMatchingEvent = event;
         }
      }

      return event;
   }

   public MatchStatus getLastElementMatchResult() {
      return this.lastElementMatchResult;
   }

   public void clearLastMatch() {
      this.lastElementMatchResult = MatchStatus.UNDETERMINED;
      this.lastMatchingEvent = null;
   }

   public XMLEvent getLastMatchingEvent() {
      return this.lastMatchingEvent;
   }
}
