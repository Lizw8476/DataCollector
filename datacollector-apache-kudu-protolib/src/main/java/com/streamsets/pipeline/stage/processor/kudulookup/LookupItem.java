package com.streamsets.pipeline.stage.processor.kudulookup;

import java.util.Map;

public class LookupItem {
   public final Map values;
   public final boolean defaultItem;

   public LookupItem(Map values, boolean defaultItem) {
      this.values = values;
      this.defaultItem = defaultItem;
   }
}
