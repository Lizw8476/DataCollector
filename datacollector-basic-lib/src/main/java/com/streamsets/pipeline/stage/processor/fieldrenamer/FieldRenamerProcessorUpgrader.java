package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

public final class FieldRenamerProcessorUpgrader implements StageUpgrader {
   private static final Joiner JOINER = Joiner.on(".");
   private static final String FIELD_RENAMER_CONFIGS = "renameMapping";
   private static final String FROM_FIELD = "fromField";
   private static final String TO_FIELD = "toField";
   private static final String FROM_FIELD_EXP = "fromFieldExpression";
   private static final String TO_FIELD_EXP = "toFieldExpression";
   private static final String OVERWRITE_EXISTING = "overwriteExisting";
   private static final String EXISTING_FIELD_HANDLING = "existingToFieldHandling";
   private static final String ONSTAGE_PRECONDITION_FAILURE = "onStagePreConditionFailure";
   private static final String NON_EXISTING_FROM_FIELD_HANDLING = "nonExistingFromFieldHandling";
   private static final String MULTIPLE_FROM_FIELDS_MATHCHING = "multipleFromFieldsMatching";
   private static final String ERROR_HANDLER = "errorHandler";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToAdd = new ArrayList();
      List configsToRemove = new ArrayList();
      Iterator var4 = configs.iterator();

      while(true) {
         label45:
         while(var4.hasNext()) {
            Config config = (Config)var4.next();
            switch (config.getName()) {
               case "renameMapping":
                  List renameMapping = (List)config.getValue();
                  Iterator renamingMappingIterator = renameMapping.iterator();

                  while(true) {
                     if (!renamingMappingIterator.hasNext()) {
                        continue label45;
                     }

                     LinkedHashMap renameMappingEntry = (LinkedHashMap)renamingMappingIterator.next();
                     renameMappingEntry.put("fromFieldExpression", renameMappingEntry.get("fromField"));
                     renameMappingEntry.remove("fromField");
                     renameMappingEntry.put("toFieldExpression", renameMappingEntry.get("toField"));
                     renameMappingEntry.remove("toField");
                  }
               case "overwriteExisting":
                  configsToRemove.add(config);
                  ExistingToFieldHandling existingToFieldHandling = (Boolean)config.getValue() ? ExistingToFieldHandling.REPLACE : ExistingToFieldHandling.TO_ERROR;
                  configsToAdd.add(new Config(JOINER.join("errorHandler", "existingToFieldHandling", new Object[0]), existingToFieldHandling));
                  break;
               case "onStagePreConditionFailure":
                  configsToRemove.add(config);
                  configsToAdd.add(new Config(JOINER.join("errorHandler", "nonExistingFromFieldHandling", new Object[0]), config.getValue()));
            }
         }

         configsToAdd.add(new Config(JOINER.join("errorHandler", "multipleFromFieldsMatching", new Object[0]), OnStagePreConditionFailure.TO_ERROR));
         configs.removeAll(configsToRemove);
         configs.addAll(configsToAdd);
         return;
      }
   }
}
