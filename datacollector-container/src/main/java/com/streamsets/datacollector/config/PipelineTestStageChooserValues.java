package com.streamsets.datacollector.config;

import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.StageType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PipelineTestStageChooserValues implements ChooserValues {
   private static List values;
   private static List labels;

   private static List getOptions(List stageDefinitions, boolean value) {
      List list = new ArrayList();
      Iterator var3 = stageDefinitions.iterator();

      while(var3.hasNext()) {
         StageDefinition def = (StageDefinition)var3.next();
         if (value) {
            list.add(def.getLibrary() + "::" + def.getName() + "::" + def.getVersion());
         } else {
            list.add(def.getLabel() + " (Library: " + def.getLibraryLabel() + ")");
         }
      }

      return list;
   }

   public static void setHandlingOptions(StageLibraryTask stageLibraryTask) {
      List<StageDefinition> stageDefinitions = new ArrayList();
      Iterator var2 = stageLibraryTask.getStages().iterator();

      while(var2.hasNext()) {
         StageDefinition def = (StageDefinition)var2.next();
         if (def.getType().equals(StageType.SOURCE)) {
            stageDefinitions.add(def);
         }
      }

      stageDefinitions.sort((o1, o2) -> {
         return o1.getLabel().compareToIgnoreCase(o2.getLabel());
      });
      values = getOptions(stageDefinitions, true);
      labels = getOptions(stageDefinitions, false);
   }

   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      return values;
   }

   public List getLabels() {
      return labels;
   }
}
