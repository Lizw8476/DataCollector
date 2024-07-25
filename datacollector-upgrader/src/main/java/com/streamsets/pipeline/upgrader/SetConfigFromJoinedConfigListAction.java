package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class SetConfigFromJoinedConfigListAction extends UpgraderAction {
   private String listName;
   private String delimiter;

   public SetConfigFromJoinedConfigListAction(Function wrapper) {
      super(wrapper);
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getListName(), "listName");
      Utils.checkNotNull(this.getListName(), "delimiter");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair configListPair = configsAdapter.find(this.getListName());
      if (configListPair == null) {
         throw new StageException(Errors.YAML_UPGRADER_03, new Object[]{this.getListName()});
      } else {
         List configValues = (List)configListPair.getValue();
         configsAdapter.set(this.getName(), String.join(this.delimiter, configValues));
      }
   }

   public String getDelimiter() {
      return this.delimiter;
   }

   public SetConfigFromJoinedConfigListAction setDelimiter(String delimiter) {
      this.delimiter = delimiter;
      return this;
   }

   public String getListName() {
      return this.listName;
   }

   public SetConfigFromJoinedConfigListAction setListName(String listName) {
      this.listName = listName;
      return this;
   }

   protected UpgraderAction replica() {
      SetConfigFromJoinedConfigListAction action = new SetConfigFromJoinedConfigListAction(this.wrapper);
      action.name = this.name;
      action.listName = this.listName;
      action.delimiter = this.delimiter;
      return action;
   }
}
