package com.streamsets.pipeline.lib.xml.xpath;

import javax.xml.stream.events.StartElement;

public interface ElementMatcher {
   boolean checkStartElement(StartElement var1);
}
