package com.streamsets.pipeline.stage.processor.jdbclookup;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class JdbcLookupProcessorUpgrader implements StageUpgrader {
   private static final String CACHE_CONFIG = "cacheConfig";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            break;
         case 2:
            upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      Joiner p = Joiner.on(".");
      configs.add(new Config(p.join("cacheConfig", "enabled", new Object[0]), false));
      configs.add(new Config(p.join("cacheConfig", "maxSize", new Object[0]), -1));
      configs.add(new Config(p.join("cacheConfig", "evictionPolicyType", new Object[0]), null));
      configs.add(new Config(p.join("cacheConfig", "expirationTime", new Object[0]), 1));
      configs.add(new Config(p.join("cacheConfig", "timeUnit", new Object[0]), TimeUnit.SECONDS));
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("missingValuesBehavior", MissingValuesBehavior.SEND_TO_ERROR));
   }
}
