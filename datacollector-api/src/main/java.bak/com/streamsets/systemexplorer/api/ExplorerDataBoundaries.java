package com.streamsets.systemexplorer.api;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class ExplorerDataBoundaries {
   public static final ExplorerDataBoundaries NONE = new ExplorerDataBoundaries("", Collections.emptyMap());
   private final String element;
   private final Map fixedElements;

   public ExplorerDataBoundaries(String element, Map fixedElements) {
      Utils.checkNotNull(element, "element");
      Utils.checkNotNull(fixedElements, "fixedElements");
      this.element = element;
      this.fixedElements = Collections.unmodifiableMap(new HashMap(fixedElements));
   }

   public String getElement() {
      return this.element;
   }

   public Map getFixedElements() {
      return this.fixedElements;
   }
}
