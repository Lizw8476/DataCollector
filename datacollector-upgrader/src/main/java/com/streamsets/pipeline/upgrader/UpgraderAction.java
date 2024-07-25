package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.el.ELEvalException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.servlet.jsp.el.ELException;
import org.apache.commons.el.ExpressionEvaluatorImpl;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class UpgraderAction {
   private static final Logger LOG = LoggerFactory.getLogger(UpgraderAction.class);
   private static final ExpressionEvaluatorImpl EVALUATOR = new ExpressionEvaluatorImpl();
   private static final ThreadLocal CONFIGS_TL = new ThreadLocal();
   private static Method CONFIG_VALUE_FUNCTION = null;
   protected static final String MATCHES_ALL = ".*";
   public static final Function CONFIGS_WRAPPER;
   public static final Function MAP_WRAPPER;
   protected final Function wrapper;
   protected String name;

   public static Object valueElFunction(String configName) {
      return ((Map)CONFIGS_TL.get()).get(configName);
   }

   private String evaluate(Map configs, String expression) throws ELEvalException {
      String var3;
      try {
         CONFIGS_TL.set(configs);
         var3 = (String)EVALUATOR.evaluate(expression, String.class, (name) -> {
            return null;
         }, (prefix, name) -> {
            return prefix.equals("") && name.equals("value") ? CONFIG_VALUE_FUNCTION : null;
         });
      } catch (ELException var8) {
         Throwable t = var8;
         if (var8.getRootCause() != null) {
            t = var8.getRootCause();
            if (var8.getCause() == null) {
               var8.initCause((Throwable)t);
            }
         }

         LOG.debug(Errors.YAML_UPGRADER_12.getMessage(), new Object[]{this.getName(), expression, ((Throwable)t).toString(), var8});
         throw new ELEvalException(Errors.YAML_UPGRADER_12, new Object[]{this.getName(), expression, ((Throwable)t).toString()});
      } finally {
         CONFIGS_TL.remove();
      }

      return var3;
   }

   public UpgraderAction(Function wrapper) {
      this.wrapper = wrapper;
   }

   protected ConfigsAdapter wrap(Object configs) {
      return (ConfigsAdapter)this.wrapper.apply(configs);
   }

   protected Object resolveValueIfEL(Map originalConfigs, Object value) {
      if (value instanceof String) {
         value = this.evaluate(originalConfigs, (String)value);
      } else if (value instanceof List) {
         value = ((List)value).stream().map((v) -> {
            return this.resolveValueIfEL(originalConfigs, v);
         }).collect(Collectors.toList());
      } else if (value instanceof Map) {
         ((Map)value).replaceAll((k, v) -> {
            return this.resolveValueIfEL(originalConfigs, v);
         });
      }

      return value;
   }

   public abstract void upgrade(StageUpgrader.Context var1, Map var2, Object var3);

   public String getName() {
      return this.name;
   }

   public UpgraderAction setName(String name) {
      this.name = name;
      return this;
   }

   protected boolean existsConfigWithValue(String name, Object value, ConfigsAdapter adapter) {
      boolean exists = false;
      ConfigsAdapter.Pair config = adapter.find(name);
      if (config != null) {
         if (".*".equals(value)) {
            exists = true;
         } else {
            Object configValue = config.getValue() != null ? config.getValue() : "";
            boolean matches;
            if (configValue instanceof String) {
               Pattern pattern = Pattern.compile(value.toString());
               matches = pattern.matcher(configValue.toString()).matches();
            } else {
               matches = configValue.equals(value);
            }

            exists = matches;
         }
      }

      return exists;
   }

   protected abstract UpgraderAction replica();

   static {
      try {
         CONFIG_VALUE_FUNCTION = UpgraderAction.class.getMethod("valueElFunction", String.class);
      } catch (Exception var1) {
         throw new RuntimeException("Should never happen: " + var1.toString(), var1);
      }

      CONFIGS_WRAPPER = ListConfigConfigsAdapter::new;
      MAP_WRAPPER = MapConfigsAdapter::new;
   }

   protected interface ConfigsAdapter extends Iterable {
      Pair find(String var1);

      Pair set(String var1, Object var2);

      Pair remove(String var1);

      @NotNull Iterator iterator();

      Map toConfigMap();

      public interface Pair {
         String getName();

         Object getValue();
      }
   }

   private static class MapConfigsAdapter implements ConfigsAdapter {
      private final Map<String, Object> configs;

      public MapConfigsAdapter(Object configs) {
         this.configs = (Map)configs;
      }

      public ConfigsAdapter.Pair find(String name) {
         Object value = this.configs.get(name);
         return this.configs.containsKey(name) ? new PairImpl(name, value) : null;
      }

      public ConfigsAdapter.Pair set(String name, Object value) {
         this.configs.put(name, value);
         return new PairImpl(name, value);
      }

      public ConfigsAdapter.Pair remove(String name) {
         Object value = this.configs.remove(name);
         return this.configs.containsKey(name) ? new PairImpl(name, value) : null;
      }

      public @NotNull Iterator iterator() {
         return ((List)this.configs.entrySet().stream().map((e) -> {
            return new PairImpl(e.getKey(), e.getValue());
         }).collect(Collectors.toList())).iterator();
      }

      public Map toConfigMap() {
         return this.configs;
      }

      private static class PairImpl implements ConfigsAdapter.Pair {
         private final String name;
         private final Object value;

         public PairImpl(String name, Object value) {
            this.name = name;
            this.value = value;
         }

         public String getName() {
            return this.name;
         }

         public Object getValue() {
            return this.value;
         }
      }
   }

   private static class ListConfigConfigsAdapter implements ConfigsAdapter {
      private final List<Config> configs;

      public ListConfigConfigsAdapter(Object configs) {
         this.configs = (List)configs;
      }

      protected int findIndexOf(List configs, String name) {
         for(int i = 0; i < configs.size(); ++i) {
            if (name.equals(((Config)configs.get(i)).getName())) {
               return i;
            }
         }

         return -1;
      }

      public ConfigsAdapter.Pair find(String name) {
         int configIdx = this.findIndexOf(this.configs, name);
         return configIdx == -1 ? null : new PairImpl((Config)this.configs.get(configIdx));
      }

      public ConfigsAdapter.Pair set(String name, Object value) {
         int configIdx = this.findIndexOf(this.configs, name);
         Config config = new Config(name, value);
         if (configIdx == -1) {
            this.configs.add(config);
         } else {
            this.configs.set(configIdx, config);
         }

         return new PairImpl(config);
      }

      public ConfigsAdapter.Pair remove(String name) {
         int configIdx = this.findIndexOf(this.configs, name);
         Config config = configIdx == -1 ? null : (Config)this.configs.remove(configIdx);
         return config == null ? null : new PairImpl(config);
      }

      public @NotNull Iterator iterator() {
         return ((List)this.configs.stream().map((c) -> {
            return new PairImpl(c);
         }).collect(Collectors.toList())).iterator();
      }

      public Map toConfigMap() {
         Map map = new HashMap();
         Iterator var2 = this.configs.iterator();

         while(var2.hasNext()) {
            Config config = (Config)var2.next();
            map.put(config.getName(), config.getValue());
         }

         return map;
      }

      private static class PairImpl implements ConfigsAdapter.Pair {
         private final Config config;

         public PairImpl(Config config) {
            this.config = config;
         }

         public String getName() {
            return this.config.getName();
         }

         public Object getValue() {
            return this.config.getValue();
         }
      }
   }
}
