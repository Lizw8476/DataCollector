package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.ChooserValues;
import java.util.ArrayList;
import java.util.List;

public class RootTypeChooserValueProvider implements ChooserValues {
   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      List values = new ArrayList();
      RandomDataGeneratorSource.RootType[] var2 = RandomDataGeneratorSource.RootType.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         RandomDataGeneratorSource.RootType type = var2[var4];
         values.add(type.toString());
      }

      return values;
   }

   public List getLabels() {
      List labels = new ArrayList();
      RandomDataGeneratorSource.RootType[] var2 = RandomDataGeneratorSource.RootType.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         RandomDataGeneratorSource.RootType type = var2[var4];
         labels.add(type.toString());
      }

      return labels;
   }
}
