package com.streamsets.datacollector.config;

import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.StageType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class ErrorHandlingChooserValues implements ChooserValues {
   private static List values;
   private static List labels;

   private static List getOptions(List errorStageDefinitions, boolean value) {
      List list = new ArrayList();
      Iterator var3 = errorStageDefinitions.iterator();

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

   public static void setErrorHandlingOptions(StageLibraryTask stageLibraryTask) {
      List errorStageDefinitions = new ArrayList();
      Iterator var2 = stageLibraryTask.getStages().iterator();

      while(var2.hasNext()) {
         StageDefinition def = (StageDefinition)var2.next();
         if (def.getType() == StageType.TARGET && def.isErrorStage()) {
            errorStageDefinitions.add(def);
         }
      }

      Collections.sort(errorStageDefinitions, new Comparator<StageDefinition>() {
         public int compare(StageDefinition o1, StageDefinition o2) {
            return o1.getLabel().compareToIgnoreCase(o2.getLabel());
         }
      });
      values = getOptions(errorStageDefinitions, true);
      labels = getOptions(errorStageDefinitions, false);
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
