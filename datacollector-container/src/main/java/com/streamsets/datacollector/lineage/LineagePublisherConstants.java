package com.streamsets.datacollector.lineage;

import com.google.common.base.Joiner;

public class LineagePublisherConstants {
   public static final String CONFIG_LINEAGE_PUBLISHERS = "lineage.publishers";
   public static final String CONFIG_LINEAGE_QUEUE_SIZE = "lineage.queue.size";
   public static final int DEFAULT_LINEAGE_QUEUE_SIZE = 100;
   private static final String CONFIG_LINEAGE_PUBLISHER_PREFIX = "lineage.publisher";
   private static final String CONFIG_LINEAGE_PUBSLIHER_DEF = "def";
   private static final String CONFIG_LINEAGE_PUBSLIHER_CONFIG = "config.";
   private static Joiner dot = Joiner.on(".");

   public static String configDef(String name) {
      return dot.join("lineage.publisher", name, new Object[]{"def"});
   }

   public static String configConfig(String name) {
      return dot.join("lineage.publisher", name, new Object[]{"config."});
   }

   private LineagePublisherConstants() {
   }
}
