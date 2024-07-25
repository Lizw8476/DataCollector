package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class SetConfigFromConfigListAction extends UpgraderAction {
   private String elementName;
   private String listName;
   private boolean deleteFieldInList;
   private boolean elementMustExist;

   public SetConfigFromConfigListAction(Function wrapper) {
      super(wrapper);
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getListName(), "listName");
      Utils.checkNotNull(this.getElementName(), "elementName");
      Utils.checkNotNull(this.mustDeleteFieldInList(), "deleteFieldInList");
      Utils.checkNotNull(this.elementMustExist(), "elementMustExist");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair configListPair = configsAdapter.find(this.getListName());
      if (configListPair == null) {
         throw new StageException(Errors.YAML_UPGRADER_03, new Object[]{this.getListName()});
      } else {
         List configsInList = (List)configListPair.getValue();
         boolean found = false;
         Map mapContainingKey = null;
         Iterator var9 = configsInList.iterator();

         while(var9.hasNext()) {
            Map config = (Map)var9.next();
            found = this.getElementName().equalsIgnoreCase((String)config.get("key"));
            if (found) {
               mapContainingKey = config;
               configsAdapter.set(this.getName(), config.get("value"));
               break;
            }
         }

         if (!found && this.elementMustExist()) {
            throw new StageException(Errors.YAML_UPGRADER_03, new Object[]{Utils.format("{} within list {}", new Object[]{this.getElementName(), this.getListName()})});
         } else {
            if (found && this.mustDeleteFieldInList()) {
               configsInList.remove(mapContainingKey);
               configsAdapter.set(this.getListName(), configsInList);
            }

         }
      }
   }

   public String getElementName() {
      return this.elementName;
   }

   public SetConfigFromConfigListAction setElementName(String elementName) {
      this.elementName = elementName;
      return this;
   }

   public boolean mustDeleteFieldInList() {
      return this.deleteFieldInList;
   }

   public SetConfigFromConfigListAction setDeleteFieldInList(boolean deleteFieldInList) {
      this.deleteFieldInList = deleteFieldInList;
      return this;
   }

   public String getListName() {
      return this.listName;
   }

   public SetConfigFromConfigListAction setListName(String listName) {
      this.listName = listName;
      return this;
   }

   public boolean elementMustExist() {
      return this.elementMustExist;
   }

   public SetConfigFromConfigListAction setElementMustExist(boolean elementMustExist) {
      this.elementMustExist = elementMustExist;
      return this;
   }

   protected UpgraderAction replica() {
      SetConfigFromConfigListAction action = new SetConfigFromConfigListAction(this.wrapper);
      action.name = this.name;
      action.elementName = this.elementName;
      action.listName = this.listName;
      action.deleteFieldInList = this.deleteFieldInList;
      action.elementMustExist = this.elementMustExist;
      return action;
   }
}
