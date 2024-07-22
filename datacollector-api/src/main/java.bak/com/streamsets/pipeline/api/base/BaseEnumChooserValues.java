package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class BaseEnumChooserValues implements ChooserValues {
   private String resourceBundle;
   private List values;
   private List labels;

   public BaseEnumChooserValues(Class klass) {
      this((Enum[])klass.getEnumConstants());
   }

   public BaseEnumChooserValues(Enum... enums) {
      Utils.checkNotNull(enums, "enums");
      Utils.checkArgument(enums.length > 0, "array enum cannot have zero elements");
      this.resourceBundle = enums[0].getClass().getName() + "-bundle";
      boolean isEnumWithLabels = enums[0] instanceof Label;
      this.values = new ArrayList(enums.length);
      this.labels = new ArrayList(enums.length);
      Enum[] var3 = enums;
      int var4 = enums.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Enum e = var3[var5];
         String value = e.name();
         this.values.add(value);
         String label = isEnumWithLabels ? ((Label)e).getLabel() : value;
         this.labels.add(label);
      }

      this.values = Collections.unmodifiableList(this.values);
      this.labels = Collections.unmodifiableList(this.labels);
   }

   public String getResourceBundle() {
      return this.resourceBundle;
   }

   public List getValues() {
      return this.values;
   }

   public List getLabels() {
      return this.labels;
   }
}
