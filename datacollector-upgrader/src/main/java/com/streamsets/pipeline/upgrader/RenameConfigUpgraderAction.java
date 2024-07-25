package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RenameConfigUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String oldNamePattern;
   private String newNamePattern;

   public RenameConfigUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public RenameConfigUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public RenameConfigUpgraderAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   public String getOldNamePattern() {
      return this.oldNamePattern;
   }

   public RenameConfigUpgraderAction setOldNamePattern(String oldNamePattern) {
      this.oldNamePattern = oldNamePattern;
      return this;
   }

   public String getNewNamePattern() {
      return this.newNamePattern;
   }

   public RenameConfigUpgraderAction setNewNamePattern(String newNamePattern) {
      this.newNamePattern = newNamePattern;
      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      if (this.getLookForName() == null) {
         this.doUpgrade(configsAdapter);
      } else {
         boolean configFound = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
         if (configFound) {
            this.doUpgrade(configsAdapter);
         }
      }

   }

   private void doUpgrade(UpgraderAction.ConfigsAdapter configsAdapter) {
      Utils.checkNotNull(this.getOldNamePattern(), "oldNamePattern");
      Utils.checkNotNull(this.getNewNamePattern(), "newNamePattern");
      Pattern pattern = Pattern.compile(this.getOldNamePattern());
      Iterator var3 = configsAdapter.iterator();

      while(true) {
         UpgraderAction.ConfigsAdapter.Pair pair;
         Matcher matcher;
         do {
            if (!var3.hasNext()) {
               return;
            }

            pair = (UpgraderAction.ConfigsAdapter.Pair)var3.next();
            matcher = pattern.matcher(pair.getName());
         } while(!matcher.matches());

         String newName = this.getNewNamePattern();

         for(int gIdx = 0; gIdx < matcher.groupCount(); ++gIdx) {
            if (matcher.group(gIdx) == null) {
               throw new StageException(Errors.YAML_UPGRADER_02, new Object[]{pair.getName(), this.getOldNamePattern(), gIdx});
            }

            newName = newName.replace("(" + gIdx + ")", matcher.group(gIdx + 1));
         }

         configsAdapter.remove(pair.getName());
         configsAdapter.set(newName, pair.getValue());
      }
   }

   protected UpgraderAction replica() {
      RenameConfigUpgraderAction action = new RenameConfigUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.oldNamePattern = this.oldNamePattern;
      action.newNamePattern = this.newNamePattern;
      return action;
   }
}
