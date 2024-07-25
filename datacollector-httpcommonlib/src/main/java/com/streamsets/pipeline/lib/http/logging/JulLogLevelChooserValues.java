package com.streamsets.pipeline.lib.http.logging;

import com.streamsets.pipeline.api.ChooserValues;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Level;

public class JulLogLevelChooserValues implements ChooserValues {
   public static final String DEFAULT_LEVEL = "FINE";
   private final List values;
   private final List labels;

   public JulLogLevelChooserValues() {
      List allValues = new LinkedList();
      List allLabels = new LinkedList();
      Level[] var3 = new Level[]{Level.OFF, Level.SEVERE, Level.WARNING, Level.INFO, Level.CONFIG, Level.FINE, Level.FINER, Level.FINEST, Level.ALL};
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Level level = var3[var5];
         allValues.add(level.getName());
         allLabels.add(level.getLocalizedName());
      }

      this.values = Collections.unmodifiableList(allValues);
      this.labels = Collections.unmodifiableList(allLabels);
   }

   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      return this.values;
   }

   public List getLabels() {
      return this.labels;
   }
}
