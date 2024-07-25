package com.streamsets.pipeline.upgrader;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.streamsets.pipeline.api.StageException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class YamlStageUpgraderLoader {
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper(new YAMLFactory());
   private final String stageName;
   private final URL resource;

   public YamlStageUpgraderLoader(String stageName, URL resource) {
      this.stageName = stageName;
      this.resource = resource;
   }

   public YamlStageUpgrader get() {
      try {
         InputStream is = this.resource.openStream();

         YamlStageUpgrader var5;
         try {
            Map yaml = (Map)OBJECT_MAPPER.readValue(is, Map.class);
            Integer upgraderVersion = (Integer)yaml.get("upgraderVersion");
            if (upgraderVersion == null || upgraderVersion != 1) {
               throw new StageException(Errors.YAML_UPGRADER_10, new Object[]{upgraderVersion});
            }

            YamlStageUpgrader upgrader = new YamlStageUpgrader();
            upgrader.setStageName(this.stageName);
            upgrader.setUpgraderVersion(upgraderVersion);
            upgrader.setToVersionMap(this.parseToVersions((List)yaml.get("upgrades")));
            var5 = upgrader;
         } catch (Throwable var7) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (is != null) {
            is.close();
         }

         return var5;
      } catch (Exception var8) {
         throw new StageException(Errors.YAML_UPGRADER_07, new Object[]{this.resource, var8});
      }
   }

   Map parseToVersions(List list) {
      Map toVersions = new LinkedHashMap();
      if (list != null) {
         Iterator var3 = list.iterator();

         while(var3.hasNext()) {
            Map map = (Map)var3.next();
            if (map.containsKey("toVersion")) {
               Integer toVersion = (Integer)map.get("toVersion");
               List actions = (List)map.get("actions");
               toVersions.put(toVersion, this.parseConfigActions(toVersion, actions));
            }
         }
      }

      return toVersions;
   }

   UpgradeToVersion parseConfigActions(Integer version, List list) {
      UpgradeToVersion toVersion = new UpgradeToVersion();
      List upgraderActions = new ArrayList();
      Iterator var5 = list.iterator();

      while(var5.hasNext()) {
         Map action = (Map)var5.next();
         upgraderActions.add(this.parseConfigAction(UpgraderAction.CONFIGS_WRAPPER, version, action));
      }

      toVersion.setActions(upgraderActions);
      return toVersion;
   }

   UpgraderAction parseConfigAction(Function wrapper, Integer toVersion, Map map) {
      Object action;
      if (map.containsKey("setConfig")) {
         action = this.parseSetConfigAction(wrapper, map);
      } else if (map.containsKey("renameConfig")) {
         action = this.parseRenameConfigAction(wrapper, map);
      } else if (map.containsKey("removeConfigs")) {
         action = this.parseRemoveConfigs(wrapper, map);
      } else if (map.containsKey("replaceConfig")) {
         action = this.parseReplaceConfig(wrapper, map);
      } else if (map.containsKey("iterateListConfig")) {
         action = this.parseIterateListConfig(wrapper, toVersion, map);
      } else if (map.containsKey("configStringMapPut")) {
         action = this.parseConfigStringMapPutConfig(wrapper, map);
      } else if (map.containsKey("configStringMapRemove")) {
         action = this.parseConfigStringMapRemoveConfig(wrapper, map);
      } else if (map.containsKey("configStringListAdd")) {
         action = this.parseConfigStringListAddConfig(wrapper, map);
      } else if (map.containsKey("configStringListRemove")) {
         action = this.parseConfigStringListRemoveConfig(wrapper, map);
      } else if (map.containsKey("registerService")) {
         action = this.parseRegisterService(wrapper, map);
      } else if (map.containsKey("setConfigFromStringMap")) {
         action = this.parseSetConfigFromStringMapAction(wrapper, map);
      } else if (map.containsKey("setConfigFromConfigList")) {
         action = this.parseSetConfigFromConfigListAction(wrapper, map);
      } else if (map.containsKey("setConfigFromJoinedConfigList")) {
         action = this.parseSetConfigFromJoinedConfigListAction(wrapper, map);
      } else {
         if (!map.containsKey("setConfigInListMap")) {
            throw new StageException(Errors.YAML_UPGRADER_08, new Object[]{toVersion, this.stageName, this.resource});
         }

         action = this.parseSetConfigInListFromConfigAction(wrapper, map);
      }

      return (UpgraderAction)action;
   }

   private RegisterServiceAction parseRegisterService(Function wrapper, Map map) {
      Map registerService = (Map)map.get("registerService");
      String service = (String)registerService.get("service");
      String existingConfigPattern = (String)registerService.get("existingConfigsPattern");
      RegisterServiceAction serviceAction = new RegisterServiceAction(wrapper);
      serviceAction.setService(service);
      serviceAction.setExistingConfigsPattern(existingConfigPattern);
      return serviceAction;
   }

   SetConfigUpgraderAction parseSetConfigAction(Function wrapper, Map map) {
      map = (Map)map.get("setConfig");
      SetConfigUpgraderAction action = new SetConfigUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setValue(map.get("value"));
      action.setElseName((String)map.get("elseName"));
      action.setElseValue(map.get("elseValue"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      action.setConvertToInt((Boolean)map.get("convertToInt"));
      action.setConvertToString((Boolean)map.get("convertToString"));
      action.setConvertToBoolean((Boolean)map.get("convertToBoolean"));
      return action;
   }

   RenameConfigUpgraderAction parseRenameConfigAction(Function wrapper, Map map) {
      map = (Map)map.get("renameConfig");
      RenameConfigUpgraderAction action = new RenameConfigUpgraderAction(wrapper);
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      action.setOldNamePattern((String)map.get("oldNamePattern"));
      action.setNewNamePattern((String)map.get("newNamePattern"));
      return action;
   }

   RemoveConfigUpgraderAction parseRemoveConfigs(Function wrapper, Map map) {
      map = (Map)map.get("removeConfigs");
      RemoveConfigUpgraderAction action = new RemoveConfigUpgraderAction(wrapper);
      action.setNamePattern((String)map.get("namePattern"));
      return action;
   }

   ReplaceConfigUpgraderAction parseReplaceConfig(Function wrapper, Map map) {
      map = (Map)map.get("replaceConfig");
      ReplaceConfigUpgraderAction action = new ReplaceConfigUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setNewValue(map.get("newValue"));
      action.setElseNewValue(map.get("elseNewValue"));
      if (map.containsKey("ifOldValueMatches")) {
         action.setIfOldValueMatches(map.get("ifOldValueMatches"));
      }

      action.setTokenForOldValue((String)map.get("tokenForOldValue"));
      if (map.containsKey("newValueFromMatchIndex")) {
         action.setNewValueFromMatchIndex(map.get("newValueFromMatchIndex"));
      }

      return action;
   }

   StringMapConfigPutUpgraderAction parseConfigStringMapPutConfig(Function wrapper, Map map) {
      map = (Map)map.get("configStringMapPut");
      StringMapConfigPutUpgraderAction action = new StringMapConfigPutUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setKey((String)map.get("key"));
      action.setValue(map.get("value"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      return action;
   }

   StringMapConfigRemoveUpgraderAction parseConfigStringMapRemoveConfig(Function wrapper, Map map) {
      map = (Map)map.get("configStringMapRemove");
      StringMapConfigRemoveUpgraderAction action = new StringMapConfigRemoveUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setKey((String)map.get("key"));
      action.setValue(map.get("value"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      return action;
   }

   StringListConfigAddUpgraderAction parseConfigStringListAddConfig(Function wrapper, Map map) {
      map = (Map)map.get("configStringListAdd");
      StringListConfigAddUpgraderAction action = new StringListConfigAddUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setValue((String)map.get("value"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      return action;
   }

   StringListConfigRemoveUpgraderAction parseConfigStringListRemoveConfig(Function wrapper, Map map) {
      map = (Map)map.get("configStringListRemove");
      StringListConfigRemoveUpgraderAction action = new StringListConfigRemoveUpgraderAction(wrapper);
      action.setName((String)map.get("name"));
      action.setValue((String)map.get("value"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      return action;
   }

   IterateConfigListUpgraderAction parseIterateListConfig(Function wrapper, int toVersion, Map map) {
      if (wrapper != UpgraderAction.CONFIGS_WRAPPER) {
         throw new StageException(Errors.YAML_UPGRADER_11, new Object[]{toVersion, this.stageName, this.resource});
      } else {
         map = (Map)map.get("iterateListConfig");
         String name = (String)map.get("name");
         IterateConfigListUpgraderAction iterateAction = new IterateConfigListUpgraderAction();
         iterateAction.setName(name);
         List actions = (List)map.get("actions");
         List upgraderActions = new ArrayList();
         Iterator var8 = actions.iterator();

         while(var8.hasNext()) {
            Map action = (Map)var8.next();
            upgraderActions.add(this.parseConfigAction(UpgraderAction.MAP_WRAPPER, toVersion, action));
         }

         iterateAction.setActions(upgraderActions);
         return iterateAction;
      }
   }

   SetConfigFromStringMapUpgraderAction parseSetConfigFromStringMapAction(Function wrapper, Map map) {
      map = (Map)map.get("setConfigFromStringMap");
      String name = (String)map.get("name");
      String mapName = (String)map.get("mapName");
      String key = (String)map.get("key");
      SetConfigFromStringMapUpgraderAction action = new SetConfigFromStringMapUpgraderAction(wrapper);
      action.setName(name);
      action.setMapName(mapName);
      action.setKey(key);
      return action;
   }

   SetConfigFromConfigListAction parseSetConfigFromConfigListAction(Function wrapper, Map map) {
      map = (Map)map.get("setConfigFromConfigList");
      String name = (String)map.get("name");
      String listName = (String)map.get("listName");
      String elementName = (String)map.get("elementName");
      boolean deleteFieldInList = (Boolean)map.get("deleteFieldInList");
      boolean elementMustExist = (Boolean)map.get("elementMustExist");
      SetConfigFromConfigListAction action = new SetConfigFromConfigListAction(wrapper);
      action.setName(name);
      action.setListName(listName);
      action.setElementName(elementName);
      action.setDeleteFieldInList(deleteFieldInList);
      action.setElementMustExist(elementMustExist);
      return action;
   }

   SetConfigFromJoinedConfigListAction parseSetConfigFromJoinedConfigListAction(Function wrapper, Map map) {
      map = (Map)map.get("setConfigFromJoinedConfigList");
      String name = (String)map.get("name");
      String listName = (String)map.get("listName");
      String delimiter = (String)map.get("delimiter");
      SetConfigFromJoinedConfigListAction action = new SetConfigFromJoinedConfigListAction(wrapper);
      action.setName(name);
      action.setListName(listName);
      action.setDelimiter(delimiter);
      return action;
   }

   SetConfigInListMapAction parseSetConfigInListFromConfigAction(Function wrapper, Map map) {
      map = (Map)map.get("setConfigInListMap");
      SetConfigInListMapAction action = new SetConfigInListMapAction(wrapper);
      action.setName((String)map.get("name"));
      action.setListName((String)map.get("listName"));
      action.setValue((String)map.get("value"));
      action.setLookForName((String)map.get("lookForName"));
      action.setIfValueMatches(map.get("ifValueMatches"));
      return action;
   }
}
