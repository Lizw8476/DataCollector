package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

public class FieldValueReplacerUpgrader implements StageUpgrader {
   static final String NULL_REPLACER_CONFIGS = "nullReplacerConditionalConfigs";
   static final String FIELDS_TO_NULL = "fieldsToNull";
   static final String FIELDS_TO_CONDITIONALLY_REPLACE = "fieldsToConditionallyReplace";
   static final String NULL_REPLACER_CONFIG_CONDITION = "condition";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      boolean shouldAdd = true;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("fieldsToConditionallyReplace") && config.getValue() != null) {
            shouldAdd = false;
         }
      }

      if (shouldAdd) {
         configs.add(new Config("fieldsToConditionallyReplace", new ArrayList()));
      }

   }

   private void upgradeV2ToV3(List configs) {
      List configsToAdd = new ArrayList();
      List configsToRemove = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals("fieldsToNull") && config.getValue() != null) {
            List fieldsToNull = (List)config.getValue();
            List nullFieldValueReplacerConfigs = new ArrayList();
            LinkedHashMap nullFieldValueReplacerConfig = new LinkedHashMap();
            nullFieldValueReplacerConfig.put("fieldsToNull", fieldsToNull);
            nullFieldValueReplacerConfig.put("condition", "");
            nullFieldValueReplacerConfigs.add(nullFieldValueReplacerConfig);
            configsToAdd.add(new Config("nullReplacerConditionalConfigs", nullFieldValueReplacerConfigs));
            configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
