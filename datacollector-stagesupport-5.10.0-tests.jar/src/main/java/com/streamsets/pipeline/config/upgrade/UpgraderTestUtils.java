package com.streamsets.pipeline.config.upgrade;

import com.streamsets.pipeline.api.Config;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.hamcrest.Matchers;
import org.junit.Assert;

public class UpgraderTestUtils {
   public static void assertNoneExist(List configs, String... propertyNames) {
      Set allPropertyNames = new HashSet(Arrays.asList(propertyNames));
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (allPropertyNames.contains(config.getName())) {
            Assert.fail(String.format("Property name %s was contained in configs (with value %s) but should not have been", config.getName(), config.getValue().toString()));
         }
      }

   }

   public static void assertAllExist(List configs, String... propertyNames) {
      Set allPropertyNames = new HashSet(Arrays.asList(propertyNames));
      configs.forEach((config) -> {
         allPropertyNames.remove(config.getName());
      });
      Assert.assertThat(String.format("Expected all properties %s to exist in configs, but these were not present: %s", String.join(", ", propertyNames), String.join(", ", allPropertyNames)), allPropertyNames, Matchers.empty());
   }

   public static void assertExists(List configs, String propertyName, Object propertyValue) {
      Iterator var3 = configs.iterator();

      Config config;
      do {
         if (!var3.hasNext()) {
            Assert.fail(String.format("configs did not contain property %s", propertyName));
            return;
         }

         config = (Config)var3.next();
      } while(!config.getName().equals(propertyName));

      Assert.assertThat(config.getValue(), Matchers.equalTo(propertyValue));
   }

   public static void assertExists(List configs, String propertyName) {
      Iterator var2 = configs.iterator();

      Config config;
      do {
         if (!var2.hasNext()) {
            Assert.fail(String.format("configs did not contain property %s", propertyName));
            return;
         }

         config = (Config)var2.next();
      } while(!config.getName().equals(propertyName));

   }

   public static UpgradeMoveWatcher snapshot(List configs) {
      return new UpgradeMoveWatcher(configs);
   }

   public static class UpgradeMoveWatcher {
      private final Map oldNamesToValues;

      private UpgradeMoveWatcher(List configs) {
         this.oldNamesToValues = new HashMap();
         Iterator var2 = configs.iterator();

         while(var2.hasNext()) {
            Config config = (Config)var2.next();
            this.oldNamesToValues.put(config.getName(), config.getValue());
         }

      }

      public void assertAllMoved(List configs, Map oldToNewNames) {
         Set newNamesSeen = new HashSet(oldToNewNames.values());
         Map newToOld = (Map)oldToNewNames.entrySet().stream().collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
         Iterator var5 = configs.iterator();

         while(var5.hasNext()) {
            Config config = (Config)var5.next();
            String name = config.getName();
            if (oldToNewNames.containsKey(name)) {
               Assert.fail(String.format("configs contained %s, which should have been moved to %s", name, oldToNewNames.get(name)));
            }

            if (newNamesSeen.contains(name)) {
               Assert.assertEquals(String.format("config value %s not moved correctly to new name %s; new value is %s", this.oldNamesToValues.get(name), name, config.getValue()), this.oldNamesToValues.get(newToOld.get(name)), config.getValue());
               Assert.assertTrue(newNamesSeen.remove(name));
            }
         }

         Assert.assertEquals(String.format("new configs did not contain expected new names: %s", String.join(", ", newNamesSeen)), 0L, (long)newNamesSeen.size());
      }

      public void assertAllMoved(List configs, String... names) {
         Map nameMap = new HashMap();
         if (names.length % 2 == 1) {
            throw new IllegalArgumentException("names was of uneven length");
         } else {
            for(int i = 0; i < names.length; i += 2) {
               nameMap.put(names[i], names[i + 1]);
            }

            this.assertAllMoved(configs, (Map)nameMap);
         }
      }

      // $FF: synthetic method
      UpgradeMoveWatcher(List x0, Object x1) {
         this(x0);
      }
   }
}
