package com.streamsets.pipeline.lib.offset;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class OffsetChain {
   private String currentVersion;
   private final ArrayList chainedClassList = new ArrayList();
   private final BiMap versionDictionary = HashBiMap.create();
   private final Map offsetDescriptorDictionary = new HashMap();

   protected String getCurrentVersion() {
      return this.currentVersion;
   }

   protected OffsetChain setCurrentVersion(String currentVersion) {
      this.currentVersion = currentVersion;
      return this;
   }

   protected ArrayList getChainedClassList() {
      return this.chainedClassList;
   }

   protected BiMap getVersionDictionary() {
      return this.versionDictionary;
   }

   protected Map getOffsetDescriptorDictionary() {
      return this.offsetDescriptorDictionary;
   }
}
