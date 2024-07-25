package com.streamsets.pipeline.config.upgrade;

import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class UpgraderUtils {
   private static final Logger LOG = LoggerFactory.getLogger(UpgraderUtils.class);

   public static int moveAllTo(List configs, String... names) {
      Map nameMap = new HashMap();
      if (names.length % 2 == 1) {
         throw new IllegalArgumentException("names was of uneven length");
      } else {
         for(int i = 0; i < names.length; i += 2) {
            nameMap.put(names[i], names[i + 1]);
         }

         return moveAllTo(configs, (Map)nameMap);
      }
   }

   public static int prependToAll(List configs, String prefix, String... exceptProperties) {
      Set except = new HashSet(Arrays.asList(exceptProperties));
      Map nameMap = new HashMap();
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         String name = config.getName();
         if (!except.contains(name)) {
            nameMap.put(name, prefix + name);
         }
      }

      return moveAllTo(configs, (Map)nameMap);
   }

   public static int insertAfterPrefix(List configs, String afterPrefix, Set suffixes, String insertStr) {
      Map nameMap = new HashMap();
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         String name = config.getName();
         if (StringUtils.startsWith(name, afterPrefix)) {
            int index = afterPrefix.length();
            String remaining = StringUtils.substring(name, index);
            if (suffixes.contains(remaining)) {
               nameMap.put(name, afterPrefix + insertStr + remaining);
            }
         }
      }

      return moveAllTo(configs, (Map)nameMap);
   }

   public static int moveAllTo(List configs, Map oldToNewNames) {
      List configsToAdd = new ArrayList();
      List configsToRemove = new ArrayList();
      int numMoved = 0;
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         String oldName = config.getName();
         if (oldToNewNames.containsKey(oldName)) {
            configsToRemove.add(config);
            Object value = config.getValue();
            String newName = (String)oldToNewNames.get(oldName);
            configsToAdd.add(new Config(newName, value));
            LOG.info(String.format("Moving config value %s from old name %s to new name %s", value, oldName, newName));
            ++numMoved;
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      return numMoved;
   }

   public static Config getConfigWithName(List configs, String name) {
      Iterator var2 = configs.iterator();

      Config config;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         config = (Config)var2.next();
      } while(!config.getName().equals(name));

      return config;
   }

   public static Config getAndRemoveConfigWithName(List configs, String name) {
      Config config = getConfigWithName(configs, name);
      if (config != null) {
         configs.remove(config);
      }

      return config;
   }
}
