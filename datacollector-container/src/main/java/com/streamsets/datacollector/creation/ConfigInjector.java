package com.streamsets.datacollector.creation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.config.ModelType;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.configupgrade.ConnectionConfigurationUpgrader;
import com.streamsets.datacollector.credential.ClearCredentialValue;
import com.streamsets.datacollector.definition.ConfigValueExtractor;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.reflections.ReflectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.common.base.Predicate;

public class ConfigInjector {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineBeanCreator.class);
   public static final String ENABLE_LIST_CONFIG_EVAL_OPT = "enable.list.config.eval";
   public final boolean enableListConfigEval = System.getProperty("enable.list.config.eval") == null || Boolean.getBoolean("enable.list.config.eval");
   private static ConnectionRetriever connectionRetriever;
   private static final ConfigInjector INJECTOR = new ConfigInjector() {
   };
   private static final Map PRIMITIVE_WRAPPER_MAP;
   private static final Map WRAPPERS_VALUE_OF_MAP;

   public static ConfigInjector get() {
      return INJECTOR;
   }

   public static void prepareForConnections(Configuration configuration, RuntimeInfo runtimeInfo) {
      prepareForConnections(new ConnectionRetriever(configuration, runtimeInfo));
   }

   @VisibleForTesting
   static void prepareForConnections(ConnectionRetriever connectionRetriever) {
      ConfigInjector.connectionRetriever = connectionRetriever;
   }

   public void injectStage(Object stage, StageDefinition stageDef, StageConfiguration stageConf, Map constants, String user, Map connections, List issues) {
      this.injectConfigsToObject(stage, new StageInjectorContext(stageDef, stageConf, constants, user, connections, issues));
   }

   public void injectService(Object service, String stageName, ServiceDefinition def, ServiceConfiguration conf, Map constants, String user, Map connections, List issues) {
      this.injectConfigsToObject(service, new ServiceInjectorContext(stageName, def, conf, constants, user, connections, issues));
   }

   void injectConfigsToObject(Object object, Context context) {
      if (this.createConfigBeans(object, "", context)) {
         this.injectConfigs(object, "", context);
      }

   }

   public boolean createConfigBeans(Object obj, String configPrefix, Context context) {
      boolean ok = true;
      Class klass = obj.getClass();
      Field[] var6 = klass.getFields();
      int var7 = var6.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         Field field = var6[var8];
         String configName = configPrefix + field.getName();
         Object configValue;
         if (field.getAnnotation(ConfigDefBean.class) != null) {
            try {
               configValue = field.getType().newInstance();
               ok &= this.createConfigBeans(configValue, configName + ".", context);
               if (ok) {
                  field.set(obj, configValue);
               }
            } catch (IllegalAccessException | InstantiationException var15) {
               ok = false;
               context.createIssue(CreationError.CREATION_001, field.getType().getSimpleName(), var15.toString());
            }
         } else if (field.getAnnotation(ConfigDef.class) != null && StringUtils.isNotEmpty(((ConfigDef)field.getAnnotation(ConfigDef.class)).connectionType())) {
            configValue = context.getConfigValue(configName);
            ConfigDefinition configDef = context.getConfigDefinition(configName);
            if (configDef != null) {
               configValue = this.resolveIfImplicitEL(configValue, configDef, context, false);
            }

            if (context.getUser() != null && context.getConnections() != null && configValue != null && !((String)configValue).equalsIgnoreCase("MANUAL")) {
               String connectionId = (String)configValue;
               ConnectionConfiguration cc = (ConnectionConfiguration)context.getConnections().computeIfAbsent(connectionId, (cid) -> {
                  return connectionRetriever.get(cid, context);
               });
               if (cc == null) {
                  ok = false;
               }
            }
         }
      }

      return ok;
   }

   public void injectConfigs(Object obj, String configPrefix, Context context) {
      Field[] var4 = obj.getClass().getFields();
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         Field field = var4[var6];
         String configName = configPrefix + field.getName();
         if (field.getAnnotation(ConfigDef.class) != null) {
            ConfigDefinition configDef = context.getConfigDefinition(configName);
            if (configDef != null) {
               Object value = context.getConfigValue(configName);
               if (value == null) {
                  LOG.trace("{} missing configuration '{}', using default", context.errorDescription(), configDef.getName());
                  this.injectDefaultValue(obj, field, configDef, context);
               } else {
                  this.injectConfigValue(obj, field, value, configDef, context);
               }
            }
         } else if (field.getAnnotation(ConfigDefBean.class) != null) {
            boolean injected = false;
            ConnectionDef connectionDef = field.getType().getAnnotation(ConnectionDef.class);
            if (connectionDef == null) {
               Set<Annotation> connectionDefSet = ReflectionUtils.getAllAnnotations(field.getType(), (annotation) -> {
                  return annotation.annotationType().equals(ConnectionDef.class);
               });
               if (connectionDefSet.size() == 1) {
                  connectionDef = (ConnectionDef)connectionDefSet.iterator().next();
               }
            }

            if (connectionDef != null) {
               String connectionId = this.getConnectionId(obj, field, context);
               if (connectionId != null && context.getConnections() != null && !connectionId.equalsIgnoreCase("MANUAL")) {
                  ConnectionConfiguration cc = (ConnectionConfiguration)context.getConnections().get(connectionId);
                  if (cc != null) {
                     if (!cc.getType().equals(connectionDef.type())) {
                        context.createIssue(CreationError.CREATION_1102, cc.getType(), connectionDef.type());
                     } else {
                        List issues = new ArrayList();
                        ConnectionConfigurationUpgrader.get().upgradeIfNecessary(connectionDef, cc, connectionId, issues);
                        context.addIssues(issues);
                        if (issues.isEmpty()) {
                           String connConfigPrefix = configName + ".";
                           Context connContext = new ConnectionOverlayInjectorContext(context, connConfigPrefix, cc.getConfiguration());

                           try {
                              this.injectConfigs(field.get(obj), connConfigPrefix, connContext);
                              injected = true;
                           } catch (IllegalAccessException | IllegalArgumentException var18) {
                              context.createIssue(CreationError.CREATION_003, var18.toString());
                           }
                        }
                     }
                  }
               }
            }

            if (!injected) {
               try {
                  this.injectConfigs(field.get(obj), configName + ".", context);
               } catch (IllegalAccessException | IllegalArgumentException var17) {
                  context.createIssue(CreationError.CREATION_003, var17.toString());
               }
            }
         }
      }

   }

   private void injectDefaultValue(Object obj, Field field, ConfigDefinition configDef, Context context) {
      Object defaultValue = configDef.getDefaultValue();
      if (defaultValue != null) {
         this.injectConfigValue(obj, field, defaultValue, configDef, context);
      } else if (!this.hasJavaDefault(obj, field)) {
         defaultValue = configDef.getType().getDefault(field.getType());
         this.injectConfigValue(obj, field, defaultValue, configDef, context);
      }

   }

   private boolean hasJavaDefault(Object obj, Field field) {
      try {
         return field.get(obj) != null;
      } catch (Exception var4) {
         throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var4.toString()}), var4);
      }
   }

   Object toEnum(Class klass, Object value, String groupName, String configName, Context context) {
      try {
         value = Enum.valueOf(klass, value.toString());
      } catch (IllegalArgumentException var7) {
         context.createIssue(groupName, configName, CreationError.CREATION_010, value, klass.getSimpleName(), var7.toString());
         value = null;
      }

      return value;
   }

   Object toString(Object value, String groupName, String configName, Context context) {
      if (!(value instanceof String)) {
         context.createIssue(groupName, configName, CreationError.CREATION_011, value, value.getClass().getSimpleName());
         value = null;
      }

      return value;
   }

   Object toChar(Object value, String groupName, String configName, Context context) {
      String strValue;
      if (value instanceof String) {
         strValue = value.toString();
         if (!strValue.isEmpty() && strValue.startsWith("\\u") && strValue.length() > 5 && strValue.substring(2).matches("^[0-9a-fA-F]+$")) {
            value = (char)Integer.parseInt(strValue.substring(2), 16);
         } else if (!strValue.isEmpty() && strValue.length() <= 1) {
            value = strValue.charAt(0);
         } else {
            context.createIssue(groupName, configName, CreationError.CREATION_012, value, strValue);
            value = null;
         }
      } else if (!(value instanceof Character)) {
         strValue = value == null ? "null" : value.getClass().getName();
         context.createIssue(groupName, configName, CreationError.CREATION_012, value, strValue);
         value = null;
      }

      return value;
   }

   Object toBoolean(Object value, String groupName, String configName, Context context) {
      if (!(value instanceof Boolean)) {
         context.createIssue(groupName, configName, CreationError.CREATION_013, value, value.getClass().getName());
         value = null;
      }

      return value;
   }

   private static Method getValueOfMethod(Class klass) {
      try {
         return klass.getMethod("valueOf", String.class);
      } catch (Exception var2) {
         throw new RuntimeException(var2);
      }
   }

   Object toNumber(Class numberType, Object value, String groupName, String configName, Context context) {
      if (!ConfigValueExtractor.NUMBER_TYPES.contains(value.getClass())) {
         context.createIssue(groupName, configName, CreationError.CREATION_014, value, value.getClass());
         value = null;
      } else {
         try {
            if (PRIMITIVE_WRAPPER_MAP.containsKey(numberType)) {
               numberType = (Class)PRIMITIVE_WRAPPER_MAP.get(numberType);
            }

            value = ((Method)WRAPPERS_VALUE_OF_MAP.get(numberType)).invoke(null, value.toString());
         } catch (InvocationTargetException var7) {
            context.createIssue(groupName, configName, CreationError.CREATION_015, value, numberType.getSimpleName(), this.getNumberMinValue(numberType), this.getNumberMaxValue(numberType), var7.getTargetException() == null ? var7.toString() : var7.getTargetException().toString());
         } catch (Exception var8) {
            context.createIssue(groupName, configName, CreationError.CREATION_015, value, numberType.getSimpleName(), this.getNumberMinValue(numberType), this.getNumberMaxValue(numberType), ErrorInformationRetriever.retrieveErrorCause(var8));
            value = null;
         }
      }

      return value;
   }

   private Object getNumberMinValue(Class numberType) {
      Object minValue = null;
      if (numberType.equals(Byte.class)) {
         minValue = -128;
      } else if (numberType.equals(Short.class)) {
         minValue = Short.MIN_VALUE;
      } else if (numberType.equals(Integer.class)) {
         minValue = Integer.MIN_VALUE;
      } else if (numberType.equals(Long.class)) {
         minValue = Long.MIN_VALUE;
      } else if (numberType.equals(Double.class)) {
         minValue = Double.MIN_VALUE;
      } else if (numberType.equals(Float.class)) {
         minValue = Float.MIN_VALUE;
      }

      return minValue;
   }

   private Object getNumberMaxValue(Class numberType) {
      Object maxValue = null;
      if (numberType.equals(Byte.class)) {
         maxValue = 127;
      } else if (numberType.equals(Short.class)) {
         maxValue = 32767;
      } else if (numberType.equals(Integer.class)) {
         maxValue = Integer.MAX_VALUE;
      } else if (numberType.equals(Long.class)) {
         maxValue = Long.MAX_VALUE;
      } else if (numberType.equals(Double.class)) {
         maxValue = Double.MAX_VALUE;
      } else if (numberType.equals(Float.class)) {
         maxValue = Float.MAX_VALUE;
      }

      return maxValue;
   }

   Object toList(Object value, ConfigDefinition configDef, String groupName, String configName, Context context, Field field) {
      if (!(value instanceof List)) {
         context.createIssue(groupName, configName, CreationError.CREATION_020);
         value = null;
      } else {
         boolean error = false;
         List list = new ArrayList();
         Iterator var9 = ((List)value).iterator();

         while(true) {
            while(var9.hasNext()) {
               Object element = var9.next();
               if (element == null) {
                  context.createIssue(groupName, configName, CreationError.CREATION_021);
                  error = true;
               } else if (!(element instanceof Map)) {
                  element = this.resolveIfImplicitEL(element, configDef, context, false);
                  if (element != null) {
                     if (field != null) {
                        Type type = field.getGenericType();
                        if (type instanceof ParameterizedType) {
                           Type type1 = ((ParameterizedType)type).getActualTypeArguments()[0];
                           if (type1 instanceof Class && ((Class)type1).isEnum()) {
                              element = this.toEnum((Class)type1, element, groupName, configName, context);
                           }
                        }
                     }

                     list.add(element);
                  } else {
                     error = true;
                  }
               } else {
                  Map map = (Map)element;
                  Map newMap = new LinkedHashMap();
                  Iterator var13 = map.entrySet().iterator();

                  while(true) {
                     while(var13.hasNext()) {
                        Map.Entry entry = (Map.Entry)var13.next();
                        String k = (String)entry.getKey();
                        Object v = entry.getValue();
                        Object newValue = v;
                        if (k == null) {
                           context.createIssue(groupName, configName, CreationError.CREATION_032);
                        }

                        if (v == null) {
                           context.createIssue(groupName, configName, CreationError.CREATION_033);
                        } else {
                           newValue = this.resolveIfImplicitEL(v, configDef, context, false);
                        }

                        if (k != null && v != null) {
                           newMap.put(k, newValue);
                        } else {
                           error = true;
                        }
                     }

                     if (!newMap.isEmpty()) {
                        list.add(newMap);
                     }
                     break;
                  }
               }
            }

            value = error ? null : list;
            break;
         }
      }

      return value;
   }

   Object toMap(Object value, ConfigDefinition configDef, String groupName, String configName, Context context) {
      if (!(value instanceof List)) {
         context.createIssue(groupName, configName, CreationError.CREATION_030);
         value = null;
      } else {
         boolean error = false;
         Map map = new LinkedHashMap();
         Iterator var8 = ((List)value).iterator();

         while(true) {
            while(var8.hasNext()) {
               Object entry = var8.next();
               if (!(entry instanceof Map)) {
                  error = true;
                  context.createIssue(groupName, configName, CreationError.CREATION_031, entry.getClass().getSimpleName());
               } else {
                  Object k = ((Map)entry).get("key");
                  if (k == null) {
                     context.createIssue(groupName, configName, CreationError.CREATION_032);
                  }

                  Object v = ((Map)entry).get("value");
                  if (v == null) {
                     context.createIssue(groupName, configName, CreationError.CREATION_033);
                  } else {
                     v = this.resolveIfImplicitEL(v, configDef, context, false);
                  }

                  if (k != null && v != null) {
                     map.put(k, v);
                  } else {
                     error = true;
                  }
               }
            }

            value = error ? null : map;
            break;
         }
      }

      return value;
   }

   private Object toComplexField(Object value, ConfigDefinition configDef, Context context) {
      if (!(value instanceof List)) {
         context.createIssue(configDef.getGroup(), configDef.getName(), CreationError.CREATION_040, value != null ? value.getClass().getSimpleName() : "NULL");
         value = null;
      } else {
         boolean error = false;
         List list = new ArrayList();
         String className = configDef.getModel().getListBeanClass().getName();

         try {
            Class klass = Thread.currentThread().getContextClassLoader().loadClass(className);
            List listValue = (List)value;

            for(int i = 0; i < listValue.size(); ++i) {
               try {
                  Map configElement = (Map)listValue.get(i);

                  try {
                     Object element = klass.newInstance();
                     if (this.createConfigBeans(element, configDef.getName() + ".", context)) {
                        Context childContext = new OverrideContext(context, configElement, configDef.getModel().getConfigDefinitionsAsMap());
                        this.injectConfigs(element, "", childContext);
                        list.add(element);
                     }
                  } catch (IllegalAccessException | InstantiationException var13) {
                     context.createIssue(configDef.getGroup(), Utils.format("{}[{}]", new Object[]{configDef.getName(), i}), CreationError.CREATION_041, klass.getSimpleName(), var13.toString());
                     error = true;
                     break;
                  }
               } catch (ClassCastException var14) {
                  context.createIssue(configDef.getGroup(), Utils.format("{}[{}]", new Object[]{configDef.getName(), i}), CreationError.CREATION_042, var14.toString());
               }
            }

            value = error ? null : list;
         } catch (ClassNotFoundException var15) {
            value = null;
            LOG.debug("Can't load class {}", className, var15);
            context.createIssue(configDef.getGroup(), configDef.getName(), CreationError.CREATION_043, var15.toString(), Thread.currentThread().getContextClassLoader().toString());
         }
      }

      return value;
   }

   Object toCredentialValue(Object value, String groupName, String configName, Context context) {
      if (value instanceof String) {
         value = new ClearCredentialValue((String)value);
      } else if (!(value instanceof CredentialValue)) {
         context.createIssue(groupName, configName, CreationError.CREATION_012, value.getClass().getSimpleName());
      }

      return value;
   }

   private Object resolveIfImplicitEL(Object value, ConfigDefinition configDef, Context context, boolean parseList) {
      if ((configDef.getEvaluation() == Evaluation.IMPLICIT || this.isListConfigEvalEnabled(parseList)) && value instanceof String && ElUtil.isElString(value)) {
         try {
            value = ElUtil.evaluate(context.errorDescription(), value, configDef, context.getPipelineConstants());
            if (parseList) {
               value = ObjectMapperFactory.get().readValue((String)value, new TypeReference<Object>() {
               });
            }
         } catch (ELEvalException var7) {
            LOG.error(var7.getErrorCode().getMessage(), value, var7);
            Throwable cause = ExceptionUtils.getRootCause(var7);
            context.createIssue(configDef.getGroup(), configDef.getName(), var7.getErrorCode(), value, cause.getMessage());
            value = null;
         } catch (Exception var8) {
            LOG.error(CreationError.CREATION_005.getMessage(), new Object[]{value, var8, var8});
            context.createIssue(configDef.getGroup(), configDef.getName(), CreationError.CREATION_005, value, var8.toString());
            value = null;
         }
      }

      return value;
   }

   private boolean isListConfigEvalEnabled(boolean parseList) {
      return parseList && this.enableListConfigEval;
   }

   public void injectConfigValue(Object obj, Field field, Object value, ConfigDefinition configDef, Context context) {
      String groupName = configDef.getGroup();
      String configName = configDef.getName();
      if (value == null) {
         context.createIssue(groupName, configName, CreationError.CREATION_050);
      } else {
         if (configDef.getModel() != null && configDef.getModel().getModelType() == ModelType.LIST_BEAN) {
            value = this.resolveIfImplicitEL(value, configDef, context, true);
            value = this.toComplexField(value, configDef, context);
         } else if (List.class.isAssignableFrom(field.getType())) {
            value = this.resolveIfImplicitEL(value, configDef, context, true);
            value = this.toList(value, configDef, groupName, configName, context, field);
         } else if (Map.class.isAssignableFrom(field.getType())) {
            value = this.resolveIfImplicitEL(value, configDef, context, true);
            value = this.toMap(value, configDef, groupName, configName, context);
         } else {
            value = this.resolveIfImplicitEL(value, configDef, context, false);
            if (value != null) {
               if (field.getType().isEnum()) {
                  value = this.toEnum(field.getType(), value, groupName, configName, context);
               } else if (field.getType() == String.class) {
                  value = this.toString(value, groupName, configName, context);
               } else if (List.class.isAssignableFrom(field.getType())) {
                  value = this.toList(value, configDef, groupName, configName, context, field);
               } else if (Map.class.isAssignableFrom(field.getType())) {
                  value = this.toMap(value, configDef, groupName, configName, context);
               } else if (ConfigValueExtractor.CHARACTER_TYPES.contains(field.getType())) {
                  value = this.toChar(value, groupName, configName, context);
               } else if (ConfigValueExtractor.BOOLEAN_TYPES.contains(field.getType())) {
                  value = this.toBoolean(value, groupName, configName, context);
               } else if (ConfigValueExtractor.NUMBER_TYPES.contains(field.getType())) {
                  value = this.toNumber(field.getType(), value, groupName, configName, context);
               } else if (ConfigValueExtractor.isCredentialValueConfig(field.getType())) {
                  value = this.toCredentialValue(value, groupName, configName, context);
               } else {
                  context.createIssue(groupName, configName, CreationError.CREATION_051, field.getType().getSimpleName());
                  value = null;
               }
            }
         }

         if (value != null) {
            try {
               LOG.info("in injectConfigValue {}/{}", field.getType().toString(), value.getClass().toString());
               field.set(obj, value);
            } catch (IllegalAccessException var9) {
               context.createIssue(groupName, configName, CreationError.CREATION_060, value, var9.toString());
            }
         }
      }

   }

   String getConnectionId(Object obj, Field connectionField, Context context) {
      String connectionId = null;
      Dependency[] dependencies = ((ConfigDefBean)connectionField.getAnnotation(ConfigDefBean.class)).dependencies();
      if (dependencies.length == 0) {
         context.createIssue(CreationError.CREATION_1106, "Connection does not have a dependent selection field");
      } else {
         String connectionSelectionFieldName = dependencies[0].configName();

         try {
            Field connectionSelectionField = obj.getClass().getField(connectionSelectionFieldName);
            connectionId = (String)connectionSelectionField.get(obj);
         } catch (Exception var8) {
            context.createIssue(CreationError.CREATION_1106, "Encountered error when trying to extract ID: " + var8.toString());
         }
      }

      return connectionId;
   }

   static {
      PRIMITIVE_WRAPPER_MAP = (new ImmutableMap.Builder()).put(Byte.TYPE, Byte.class).put(Short.TYPE, Short.class).put(Integer.TYPE, Integer.class).put(Long.TYPE, Long.class).put(Float.TYPE, Float.class).put(Double.TYPE, Double.class).build();
      WRAPPERS_VALUE_OF_MAP = new HashMap();
      Iterator var0 = PRIMITIVE_WRAPPER_MAP.values().iterator();

      while(var0.hasNext()) {
         Class klass = (Class)var0.next();
         WRAPPERS_VALUE_OF_MAP.put(klass, getValueOfMethod(klass));
      }

   }

   public static class StageInjectorContext implements Context {
      private final StageDefinition definition;
      private final StageConfiguration configuration;
      private final IssueCreator issueCreator;
      private final Map pipelineConstants;
      private final String user;
      private final Map connections;
      private final List issues;

      public StageInjectorContext(StageDefinition definition, StageConfiguration configuration, Map pipelineConstants, String user, Map connections, List issues) {
         this.definition = definition;
         this.configuration = configuration;
         this.issueCreator = IssueCreator.getStage(configuration.getInstanceName());
         this.pipelineConstants = pipelineConstants;
         this.user = user;
         this.connections = connections;
         this.issues = issues;
      }

      public StageInjectorContext(StageInjectorContext old, Map pipelineConstantsOverride) {
         this.definition = old.definition;
         this.configuration = old.configuration;
         this.issueCreator = old.issueCreator;
         this.pipelineConstants = pipelineConstantsOverride;
         this.user = old.user;
         this.connections = old.connections;
         this.issues = old.issues;
      }

      public ConfigDefinition getConfigDefinition(String configName) {
         return this.definition.getConfigDefinition(configName);
      }

      public Object getConfigValue(String configName) {
         Config config = this.configuration.getConfig(configName);
         return config == null ? null : config.getValue();
      }

      public void createIssue(ErrorCode error, Object... args) {
         this.issues.add(this.issueCreator.create(error, args));
      }

      public void createIssue(String configGroup, String configName, ErrorCode error, Object... args) {
         this.issues.add(this.issueCreator.create(configGroup, configName, error, args));
      }

      public void addIssues(List issues) {
         this.issues.addAll(issues);
      }

      public String errorDescription() {
         return Utils.format("Stage '{}'", new Object[]{this.configuration.getInstanceName()});
      }

      public Map getPipelineConstants() {
         return this.pipelineConstants;
      }

      public Map getConnections() {
         return this.connections;
      }

      public String getUser() {
         return this.user;
      }
   }

   public interface Context {
      ConfigDefinition getConfigDefinition(String var1);

      Object getConfigValue(String var1);

      void createIssue(ErrorCode var1, Object... var2);

      void createIssue(String var1, String var2, ErrorCode var3, Object... var4);

      void addIssues(List var1);

      String errorDescription();


      /**
       * Pipeline constants.
       */
      Map<String, Object> getPipelineConstants();

      /**
       * Connections used by this pipeline.
       */
      Map<String, ConnectionConfiguration> getConnections();

      String getUser();
   }

   public static class ServiceInjectorContext implements Context {
      private final String stageName;
      private final ServiceDefinition definition;
      private final ServiceConfiguration configuration;
      private final Map pipelineConstants;
      private final String user;
      private final Map connections;
      private final IssueCreator issueCreator;
      private final List issues;

      public ServiceInjectorContext(String stageName, ServiceDefinition definition, ServiceConfiguration configuration, Map pipelineConstants, String user, Map connections, List issues) {
         this.stageName = stageName;
         this.definition = definition;
         this.configuration = configuration;
         this.pipelineConstants = pipelineConstants;
         this.user = user;
         this.connections = connections;
         this.issueCreator = IssueCreator.getService(stageName, definition.getKlass().getName());
         this.issues = issues;
      }

      public ConfigDefinition getConfigDefinition(String configName) {
         return (ConfigDefinition)this.definition.getConfigDefinitionsMap().get(configName);
      }

      public Object getConfigValue(String configName) {
         Config config = this.configuration.getConfig(configName);
         return config == null ? null : config.getValue();
      }

      public void createIssue(ErrorCode error, Object... args) {
         this.issues.add(this.issueCreator.create(error, args));
      }

      public void createIssue(String configGroup, String configName, ErrorCode error, Object... args) {
         this.issues.add(this.issueCreator.create(configGroup, configName, error, args));
      }

      public void addIssues(List issues) {
         this.issues.addAll(issues);
      }

      public String errorDescription() {
         return Utils.format("Stage '{}' Service '{}'", new Object[]{this.stageName, this.definition.getKlass().getName()});
      }

      public Map getPipelineConstants() {
         return this.pipelineConstants;
      }

      public Map getConnections() {
         return this.connections;
      }

      public String getUser() {
         return this.user;
      }
   }

   public static class ConnectionOverlayInjectorContext implements Context {
      private Context parentContext;
      private Map connConfigs;

      public ConnectionOverlayInjectorContext(Context parentContext, String connPrefix, List<Config> connConfigs) {
         this.parentContext = parentContext;
         this.connConfigs = (Map)connConfigs.stream().collect(Collectors.toMap((config) -> {
            return connPrefix + config.getName();
         }, (config) -> {
            return config;
         }));
      }

      public ConfigDefinition getConfigDefinition(String configName) {
         return this.parentContext.getConfigDefinition(configName);
      }

      public Object getConfigValue(String configName) {
         Config config = (Config)this.connConfigs.get(configName);
         return config == null ? null : config.getValue();
      }

      public void createIssue(ErrorCode error, Object... args) {
         this.parentContext.createIssue(error, args);
      }

      public void createIssue(String configGroup, String configName, ErrorCode error, Object... args) {
         this.parentContext.createIssue(configGroup, configName, error, args);
      }

      public void addIssues(List issues) {
         this.parentContext.addIssues(issues);
      }

      public String errorDescription() {
         return this.parentContext.errorDescription();
      }

      public Map getPipelineConstants() {
         return this.parentContext.getPipelineConstants();
      }

      public Map getConnections() {
         return this.parentContext.getConnections();
      }

      public String getUser() {
         return this.parentContext.getUser();
      }
   }

   private static class OverrideContext implements Context {
      private final Context parent;
      Map values;
      Map definitions;

      public OverrideContext(Context parent, Map values, Map definitions) {
         this.parent = parent;
         this.values = values;
         this.definitions = definitions;
      }

      public ConfigDefinition getConfigDefinition(String configName) {
         return (ConfigDefinition)this.definitions.get(configName);
      }

      public Object getConfigValue(String configName) {
         return this.values.get(configName);
      }

      public void createIssue(ErrorCode error, Object... args) {
         this.parent.createIssue(error, args);
      }

      public void createIssue(String configGroup, String configName, ErrorCode error, Object... args) {
         this.parent.createIssue(configGroup, configName, error, args);
      }

      public void addIssues(List issues) {
         this.parent.addIssues(issues);
      }

      public String errorDescription() {
         return this.parent.errorDescription();
      }

      public Map getPipelineConstants() {
         return this.parent.getPipelineConstants();
      }

      public Map getConnections() {
         return this.parent.getConnections();
      }

      public String getUser() {
         return this.parent.getUser();
      }
   }
}
