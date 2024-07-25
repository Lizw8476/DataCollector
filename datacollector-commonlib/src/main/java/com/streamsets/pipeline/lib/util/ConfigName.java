package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConfigName {
   private static final Logger LOG = LoggerFactory.getLogger(ConfigName.class);
   private static final String EMPTY_STRING = "";
   private static final String UNKNOWN_FIELD_NAME = "<unknown>";
   private static final String CONTEXT_MAP_KEY = "configName.map";
   private static final Node EMPTY_NODE = new Node("", "", null);
   private final Map map;

   public ConfigName(Object stageConfig, Stage stage) {
      this(stageConfig, getFieldName(stage, stageConfig));
   }

   public ConfigName(Object stageConfig, String configName) {
      this.map = new HashMap();
      this.add(stageConfig);
      this.map.put(stageConfig, new Node(configName, null, null));
   }

   private void add(Object config) {
      try {
         Field[] var2 = config.getClass().getFields();
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            Field field = var2[var4];
            if (field.isAnnotationPresent(ConfigDef.class)) {
               this.map.put(field.get(config), new Node(field.getName(), ((ConfigDef)field.getAnnotation(ConfigDef.class)).group(), config));
            } else if (field.isAnnotationPresent(ConfigDefBean.class)) {
               this.map.put(field.get(config), new Node(field.getName(), null, config));
               this.add(field.get(config));
            }
         }
      } catch (Exception var6) {
         LOG.warn("Error building internal map: {}", var6.getMessage());
      }

   }

   public String getName(Object config) {
      String result = "";
      if (this.map.containsKey(config)) {
         Node node = (Node)this.map.get(config);
         if (node.getConfigName() != null) {
            result = node.getConfigName();
         } else {
            String parentConfigName = this.getName(node.getParent());
            if (parentConfigName.isEmpty()) {
               result = node.getName();
            } else {
               result = parentConfigName + "." + node.getName();
               node.setConfigName(result);
            }
         }
      }

      return result;
   }

   public String getGroup(Object config) {
      return ((Node)this.map.getOrDefault(config, EMPTY_NODE)).getGroup();
   }

   public static void save(Stage.Context context, ConfigName configName) {
      context.getStageRunnerSharedMap().put("configName.map", configName);
   }

   public static String getName(Stage.Context context, Object config) {
      return getOrEmpty(context, (configName) -> {
         return configName.getName(config);
      });
   }

   public static String getGroup(Stage.Context context, Object config) {
      return getOrEmpty(context, (configName) -> {
         return configName.getGroup(config);
      });
   }

   private static String getOrEmpty(Stage.Context context, Function<ConfigName, String> function) {
      String result = "";
      ConfigName configName = (ConfigName)context.getStageRunnerSharedMap().get("configName.map");
      if (configName != null) {
         result = function.apply(configName);
      }

      return result;
   }

   public static String getFieldName(Object object, Object field) {
      return (String)Arrays.stream(object.getClass().getFields()).filter((f) -> {
         try {
            return f.get(object).equals(field);
         } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
         }
      }).map(Field::getName).findFirst().orElse("<unknown>");
   }

   static class Node {
      private final String name;
      private final String group;
      private final Object parent;
      private String configName;

      public Node(String name, String group, Object parent) {
         this.name = name;
         this.group = group;
         this.parent = parent;
      }

      public String getName() {
         return this.name;
      }

      public String getGroup() {
         return this.group;
      }

      public Object getParent() {
         return this.parent;
      }

      public String getConfigName() {
         return this.configName;
      }

      public void setConfigName(String configName) {
         this.configName = configName;
      }

      public boolean equals(Object o) {
         if (o == this) {
            return true;
         } else if (!(o instanceof Node)) {
            return false;
         } else {
            Node other = (Node)o;
            if (!other.canEqual(this)) {
               return false;
            } else {
               label59: {
                  Object this$name = this.getName();
                  Object other$name = other.getName();
                  if (this$name == null) {
                     if (other$name == null) {
                        break label59;
                     }
                  } else if (this$name.equals(other$name)) {
                     break label59;
                  }

                  return false;
               }

               Object this$group = this.getGroup();
               Object other$group = other.getGroup();
               if (this$group == null) {
                  if (other$group != null) {
                     return false;
                  }
               } else if (!this$group.equals(other$group)) {
                  return false;
               }

               Object this$parent = this.getParent();
               Object other$parent = other.getParent();
               if (this$parent == null) {
                  if (other$parent != null) {
                     return false;
                  }
               } else if (!this$parent.equals(other$parent)) {
                  return false;
               }

               Object this$configName = this.getConfigName();
               Object other$configName = other.getConfigName();
               if (this$configName == null) {
                  if (other$configName != null) {
                     return false;
                  }
               } else if (!this$configName.equals(other$configName)) {
                  return false;
               }

               return true;
            }
         }
      }

      protected boolean canEqual(Object other) {
         return other instanceof Node;
      }

      public int hashCode() {
         int result = 1;
         Object $name = this.getName();
         result = result * 59 + ($name == null ? 43 : $name.hashCode());
         Object $group = this.getGroup();
         result = result * 59 + ($group == null ? 43 : $group.hashCode());
         Object $parent = this.getParent();
         result = result * 59 + ($parent == null ? 43 : $parent.hashCode());
         Object $configName = this.getConfigName();
         result = result * 59 + ($configName == null ? 43 : $configName.hashCode());
         return result;
      }

      public String toString() {
         return "ConfigName.Node(name=" + this.getName() + ", group=" + this.getGroup() + ", parent=" + this.getParent() + ", configName=" + this.getConfigName() + ")";
      }
   }

//   @FunctionalInterface
   interface ThrowingPredicate extends Predicate<Object> {
      default boolean test(Object elem) {
         try {
            return this.testThrows(elem);
         } catch (Exception var3) {
            ConfigName.LOG.warn("Error testing predicate: {}", var3.getMessage());
            return false;
         }
      }

      boolean testThrows(Object var1) throws Exception;
   }
}
