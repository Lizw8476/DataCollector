package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

public class FieldHasherProcessorUpgrader implements StageUpgrader {
   private static final Joiner JOINER = Joiner.on(".");
   private static final String FIELD_HASHER_CONFIGS = "fieldHasherConfigs";
   private static final String FIELDS_TO_HASH = "fieldsToHash";
   private static final String HASHER_CONFIG = "hasherConfig";
   private static final String RECORD_HASHER_CONFIG = "recordHasherConfig";
   private static final String TARGET_FIELD_HASHER_CONFIGS = "targetFieldHasherConfigs";
   private static final String INPLACE_FIELD_HASHER_CONFIGS = "inPlaceFieldHasherConfigs";
   private static final String SOURCE_FIELDS_TO_HASH = "sourceFieldsToHash";
   private static final String HASH_ENTIRE_RECORD = "hashEntireRecord";
   private static final String INCLUDE_RECORD_HEADER = "includeRecordHeaderForHashing";
   private static final String HASH_TYPE = "hashType";
   private static final String TARGET_FIELD = "targetField";
   private static final String HEADER_ATTRIBUTE = "headerAttribute";
   private static final String USE_SEPARATOR = "useSeparator";
   private static final String SHA2 = "SHA2";
   private static final String RECORD_HASHER_CONFIG_TYPE = "hasherConfig.recordHasherConfig.hashType";
   private static final String HASHER_CONFIG_IN_PLACE_FIELD = "hasherConfig.inPlaceFieldHasherConfigs";
   private static final String HASHER_CONFIG_TARGET_FIELD = "hasherConfig.targetFieldHasherConfigs";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
         case 2:
            this.upgradeV2ToV3(configs);
         case 3:
            this.upgradeV3ToV4(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(true) {
         while(var4.hasNext()) {
            Config config = (Config)var4.next();
            switch (config.getName()) {
               case "fieldHasherConfigs":
                  configsToRemove.add(config);
                  List fieldHasherConfigs = (List)config.getValue();
                  Iterator var9 = fieldHasherConfigs.iterator();

                  while(var9.hasNext()) {
                     LinkedHashMap fieldHasherConfig = (LinkedHashMap)var9.next();
                     List fieldsToHash = (List)fieldHasherConfig.get("fieldsToHash");
                     fieldHasherConfig.remove("fieldsToHash");
                     fieldHasherConfig.put("sourceFieldsToHash", fieldsToHash);
                  }

                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "inPlaceFieldHasherConfigs", new Object[0]), fieldHasherConfigs));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"hashEntireRecord"}), false));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"includeRecordHeaderForHashing"}), false));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"hashType"}), HashType.MD5));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"targetField"}), ""));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"headerAttribute"}), ""));
                  configsToAdd.add(new Config(JOINER.join("hasherConfig", "targetFieldHasherConfigs", new Object[0]), new ArrayList()));
            }
         }

         configs.removeAll(configsToRemove);
         configs.addAll(configsToAdd);
         return;
      }
   }

   private void upgradeV2ToV3(List configs) {
      List configsToAdd = new ArrayList();
      configsToAdd.add(new Config(JOINER.join("hasherConfig", "useSeparator", new Object[0]), true));
      configsToAdd.add(new Config(JOINER.join("hasherConfig", "recordHasherConfig", new Object[]{"useSeparator"}), true));
      configs.addAll(configsToAdd);
   }

   private void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(true) {
         while(var4.hasNext()) {
            Config config = (Config)var4.next();
            switch (config.getName()) {
               case "hasherConfig.recordHasherConfig.hashType":
                  if (config.getValue().equals("SHA2")) {
                     configsToRemove.add(config);
                     configsToAdd.add(new Config("hasherConfig.recordHasherConfig.hashType", HashType.SHA256.name()));
                  }
                  break;
               case "hasherConfig.inPlaceFieldHasherConfigs":
               case "hasherConfig.targetFieldHasherConfigs":
                  List fieldHasherConfigs = (List)config.getValue();
                  Iterator var9 = fieldHasherConfigs.iterator();

                  while(var9.hasNext()) {
                     LinkedHashMap fieldHasherConfig = (LinkedHashMap)var9.next();
                     if (fieldHasherConfig.get("hashType").equals("SHA2")) {
                        fieldHasherConfig.replace("hashType", HashType.SHA256.name());
                     }
                  }
            }
         }

         configs.removeAll(configsToRemove);
         configs.addAll(configsToAdd);
         return;
      }
   }
}
