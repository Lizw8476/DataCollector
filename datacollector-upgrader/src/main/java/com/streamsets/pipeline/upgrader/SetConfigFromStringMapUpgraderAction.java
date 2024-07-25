package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class SetConfigFromStringMapUpgraderAction extends UpgraderAction {
   private String mapName;
   private String key;

   public SetConfigFromStringMapUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getMapName() {
      return this.mapName;
   }

   public SetConfigFromStringMapUpgraderAction setMapName(String mapName) {
      this.mapName = mapName;
      return this;
   }

   public String getKey() {
      return this.key;
   }

   public SetConfigFromStringMapUpgraderAction setKey(String mapKey) {
      this.key = mapKey;
      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getMapName(), "mapName");
      Utils.checkNotNull(this.getKey(), "mapKey");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair configMapPair = configsAdapter.find(this.getMapName());
      if (configMapPair != null) {
         List entries = (List)configMapPair.getValue();
         entries = entries == null ? new ArrayList() : entries;
         Iterator var7 = entries.iterator();

         while(var7.hasNext()) {
            Map entry = (Map)var7.next();
            if (entry.get("key").equals(this.getKey())) {
               configsAdapter.set(this.getName(), entry.get("value"));
            }
         }
      }

   }

   protected UpgraderAction replica() {
      SetConfigFromStringMapUpgraderAction action = new SetConfigFromStringMapUpgraderAction(this.wrapper);
      action.name = this.name;
      action.mapName = this.mapName;
      action.key = this.key;
      return action;
   }
}
