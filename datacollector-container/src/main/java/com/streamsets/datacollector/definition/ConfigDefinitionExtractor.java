package com.streamsets.datacollector.definition;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Iterables;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.CompositeConfigDefinition;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.DependencyDescriptor;
import com.streamsets.datacollector.config.ExplorerConfigDefinition;
import com.streamsets.datacollector.config.ModelDefinition;
import com.streamsets.datacollector.config.ModelType;
import com.streamsets.datacollector.credential.CredentialEL;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.pipeline.api.CompositeConfigDef;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Constraint;
import com.streamsets.pipeline.api.ConstraintBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExplorerConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PlaceholderBean;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.VaultEL;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;

public class ConfigDefinitionExtractor {
   private static ThreadLocal<Set<String>> cyclesTL = ThreadLocal.withInitial(HashSet::new);
   private final Class stageClass;
   private static final Set<Type> TYPES_SUPPORTING_ELS;
   private static final Set<ModelType> MODELS_SUPPORTING_ELS;

   public static ConfigDefinitionExtractor get(Class stageClass) {
      return new ConfigDefinitionExtractor(stageClass) {
      };
   }

   public static ConfigDefinitionExtractor get() {
      return new ConfigDefinitionExtractor() {
      };
   }

   protected ConfigDefinitionExtractor() {
      this(null);
   }

   protected ConfigDefinitionExtractor(Class stageClass) {
      this.stageClass = stageClass;
   }

   public List<ErrorMessage> validate(Class klass, List<String> stageGroups, Object contextMsg) {
      return this.validate("", klass, stageGroups, true, false, false, contextMsg);
   }

   public List<ErrorMessage> validateComplexField(String configPrefix, Class klass, List<String> stageGroups, Object contextMsg) {
      return this.validate(configPrefix, klass, stageGroups, true, false, true, contextMsg);
   }

   @VisibleForTesting
   Set<String> getCycles() {
      return (Set)cyclesTL.get();
   }

   List<Field> removeShadowedProperties(Field[] fields) {
      Map map = new LinkedHashMap();
      Field[] var3 = fields;
      int var4 = fields.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Field field = var3[var5];
         map.putIfAbsent(field.getName(), field);
      }

      return new ArrayList(map.values());
   }

   private List<ErrorMessage> validate(String configPrefix, Class klass, List<String> stageGroups, boolean validateDependencies, boolean isBean, boolean isComplexField, Object contextMsg) {
      List<ErrorMessage> errors = new ArrayList<>();
      boolean noConfigs = true;
      Iterator var10 = this.removeShadowedProperties(klass.getFields()).iterator();

      while(true) {
         while(var10.hasNext()) {
            Field field = (Field)var10.next();
            if (field.getAnnotation(ConfigDef.class) != null && field.getAnnotation(ConfigDefBean.class) != null) {
               errors.add(new ErrorMessage(DefinitionError.DEF_152, new Object[]{contextMsg, field.getName()}));
            } else {
               if (field.getAnnotation(ConfigDef.class) != null || field.getAnnotation(ConfigDefBean.class) != null) {
                  if (Modifier.isStatic(field.getModifiers())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_151, new Object[]{contextMsg, klass.getSimpleName(), field.getName()}));
                  }

                  if (Modifier.isFinal(field.getModifiers())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_154, new Object[]{contextMsg, klass.getSimpleName(), field.getName()}));
                  }
               }

               List subErrors;
               if (field.getAnnotation(ConfigDef.class) != null) {
                  noConfigs = false;
                  subErrors = this.validateConfigDef(configPrefix, stageGroups, field, isComplexField, Utils.formatL("{} Field='{}'", new Object[]{contextMsg, field.getName()}));
                  errors.addAll(subErrors);
               } else if (field.getAnnotation(ConfigDefBean.class) != null) {
                  noConfigs = false;
                  subErrors = this.validateConfigDefBean(configPrefix + field.getName() + ".", field, stageGroups, isComplexField, Utils.formatL("{} BeanField='{}'", new Object[]{contextMsg, field.getName()}));
                  errors.addAll(subErrors);
               }
            }
         }

         if (isBean && noConfigs) {
            errors.add(new ErrorMessage(DefinitionError.DEF_160, new Object[]{contextMsg}));
         }

         if (errors.isEmpty() && validateDependencies) {
            errors.addAll(this.validateDependencies(this.getConfigDefinitions(configPrefix, klass, stageGroups, contextMsg, (Dependency[])null), contextMsg));
         }

         return errors;
      }
   }

   private static String resolveGroup(List<String> parentGroups, String group, Object contextMsg, List<ErrorMessage> errors) {
      if (group.startsWith("#")) {
         try {
            int pos = Integer.parseInt(group.substring(1).trim());
            if (pos >= 0 && pos < parentGroups.size()) {
               group = (String)parentGroups.get(pos);
            } else {
               errors.add(new ErrorMessage(DefinitionError.DEF_163, new Object[]{contextMsg, pos, parentGroups.size() - 1}));
            }
         } catch (NumberFormatException var5) {
            errors.add(new ErrorMessage(DefinitionError.DEF_164, new Object[]{contextMsg, var5.toString()}));
         }
      } else if (!parentGroups.contains(group)) {
         errors.add(new ErrorMessage(DefinitionError.DEF_165, new Object[]{contextMsg, group, parentGroups}));
      }

      return group;
   }

   public static List<String> getGroups(Field field, List<String> parentGroups, Object contextMsg,
                                        List<ErrorMessage> errors) {
      List list = new ArrayList();
      ConfigDefBean configDefBean = (ConfigDefBean)field.getAnnotation(ConfigDefBean.class);
      if (configDefBean == null) {
         throw new IllegalArgumentException(Utils.format("{} is not annotated with ConfigDefBean", new Object[]{contextMsg}));
      } else {
         String[] groups = configDefBean.groups();
         if (groups.length > 0) {
            String[] var7 = groups;
            int var8 = groups.length;

            for(int var9 = 0; var9 < var8; ++var9) {
               String group = var7[var9];
               list.add(resolveGroup(parentGroups, group, contextMsg, errors));
            }
         } else {
            list.addAll(parentGroups);
         }

         return list;
      }
   }

   Map<String, Field> getCompositeConfigFields(Class klass, String prefix) {
      Map map = new HashMap();
      Iterator var4 = this.removeShadowedProperties(klass.getFields()).iterator();

      while(var4.hasNext()) {
         Field field = (Field)var4.next();
         if (field.getAnnotation(CompositeConfigDef.class) != null) {
            map.put(prefix + field.getName(), field);
         } else if (field.getAnnotation(ConfigDefBean.class) != null) {
            map.putAll(this.getCompositeConfigFields(field.getType(), field.getName() + "."));
         }
      }

      return map;
   }

   private List<ConfigDefinition> getConfigDefinitions(String configPrefix, Class klass, List<String> stageGroups,
                                                       Object contextMsg, Dependency[] parentDependency) {
      List defs = new ArrayList();
      Iterator var7 = this.removeShadowedProperties(klass.getFields()).iterator();

      while(true) {
         while(var7.hasNext()) {
            Field field = (Field)var7.next();
            if (field.getAnnotation(ConfigDef.class) != null) {
               defs.add(this.extractConfigDef(configPrefix, stageGroups, field, Utils.formatL("{} Field='{}'", new Object[]{contextMsg, field.getName()}), parentDependency));
            } else if (field.getAnnotation(ConfigDefBean.class) != null) {
               List beanGroups = getGroups(field, stageGroups, contextMsg, new ArrayList());
               ConfigDefBean configDefBean = (ConfigDefBean)field.getAnnotation(ConfigDefBean.class);
               Dependency[] dependency = configDefBean.dependencies();
               if (parentDependency != null && parentDependency.length > 0) {
                  dependency = (Dependency[])Arrays.copyOf(dependency, dependency.length + parentDependency.length);

                  for(int i = 0; i < parentDependency.length; ++i) {
                     dependency[dependency.length - parentDependency.length + i] = this.createDependency(parentDependency[i].configName() + "^", parentDependency[i].triggeredByValues(), parentDependency[i].matchValues());
                  }
               }

               defs.addAll(this.extract(configPrefix + field.getName() + ".", field.getType(), beanGroups, true, Utils.formatL("{} BeanField='{}'", new Object[]{contextMsg, field.getName()}), dependency));
            }
         }

         return defs;
      }
   }

   public List<ConfigDefinition> extract(Class klass, List<String> stageGroups, Object contextMsg) {
      return this.extract("", klass, stageGroups, contextMsg);
   }

   public List<ConfigDefinition> extract(String configPrefix, Class klass, List<String> stageGroups, Object contextMsg) {
      List defs = this.extract(configPrefix, klass, stageGroups, false, contextMsg, (Dependency[])null);
      this.resolveDependencies("", defs, contextMsg);
      return defs;
   }

   public List<CompositeConfigDefinition> extractComposites(Class klass, List<String> stageGroups, List<ConfigDefinition> configs, Object contextMsg) {
      return this.extractComposites("", klass, stageGroups, configs, configs);
   }

   static String resolveConfig(String currentConfigPrefix, Set<String> allConfigNames, String configRef, Object contextMsg) {
      if (configRef.startsWith("P^")) {
         return configRef;
      } else {
         String fullConfig;
         if (configRef.startsWith("^")) {
            fullConfig = configRef.substring(1);
            if (!allConfigNames.contains(fullConfig)) {
               throw new IllegalArgumentException(Utils.format("{} - not found config '{}' from reference '{}'", new Object[]{contextMsg, configRef}));
            }
         } else if (configRef.endsWith("^")) {
            int backSteps = configRef.length() - configRef.indexOf("^");
            String[] prefixSegments = currentConfigPrefix.split("\\.");
            if (backSteps > prefixSegments.length) {
               throw new IllegalArgumentException(Utils.format("{} - invalid relative config reference '{}'", new Object[]{contextMsg, configRef}));
            }

            StringBuilder sb = new StringBuilder();

            for(int i = 0; i < prefixSegments.length - backSteps; ++i) {
               sb.append(prefixSegments[i]).append(".");
            }

            fullConfig = sb.append(configRef, 0, configRef.length() - backSteps).toString();
            if (!allConfigNames.contains(fullConfig)) {
               throw new IllegalArgumentException(Utils.format("{} - not found config '{}' from reference '{}'", new Object[]{contextMsg, configRef}));
            }
         } else {
            fullConfig = currentConfigPrefix + configRef;
         }

         return fullConfig;
      }
   }

   public List<CompositeConfigDefinition> extractComposites(String configPrefix, Class klass,
                                                            List<String> stageGroups, List<ConfigDefinition> configs, Object contextMsg) {
      List errors = new ArrayList();
      Map<String, Field> composites = this.getCompositeConfigFields(klass, configPrefix);
      List invalidComposites = (List)composites.values().stream().filter((f) -> {
         return f.getType() != Void.class;
      }).collect(Collectors.toList());
      if (!invalidComposites.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Field(s) '{}' invalid CompositeConfigDef(s), property(ies) type must be 'Void'", new Object[]{invalidComposites}));
      } else {
         Set<String> configNames = configs.stream().map(ConfigDefinition::getName).collect(Collectors.toSet());
         List<CompositeConfigDefinition> compositeDefs = new ArrayList<>();
         composites.entrySet().forEach((entry) -> {
            String name = (String)entry.getKey();
            String namePrefix = name.lastIndexOf(".") == -1 ? "" : name.substring(0, name.lastIndexOf(".") + 1);
            CompositeConfigDef compositeDef = (CompositeConfigDef)((Field)entry.getValue()).getAnnotation(CompositeConfigDef.class);
            List<String> compositeConfigNames = (List)Arrays.asList(compositeDef.configs()).stream().map((c) -> {
               return configPrefix + c.name();
            }).collect(Collectors.toList());
            if (compositeConfigNames.isEmpty()) {
               throw new IllegalArgumentException(Utils.format("Config '{}' CompositeConfigDef does not have any configs", new Object[]{name}));
            } else {
               List compositeConfigSeparators = (List)Arrays.asList(compositeDef.configs()).stream().map(CompositeConfigDef.Config::separator).collect(Collectors.toList());
               compositeConfigNames = (List)compositeConfigNames.stream().map((ref) -> {
                  return resolveConfig(namePrefix, configNames, ref, contextMsg);
               }).collect(Collectors.toList());
               String group = compositeDef.group();
               group = resolveGroup(stageGroups, group, contextMsg + ", CompositeConfig " + name, errors);
               if (!group.isEmpty() && !stageGroups.contains(group)) {
                  throw new IllegalArgumentException(Utils.format("Config '{}' CompositeConfigDef invalid group '{}'", new Object[]{name, group}));
               } else {
                  Set invalidConfigs = Sets.difference(new HashSet(compositeConfigNames), configNames);
                  if (!invalidConfigs.isEmpty()) {
                     throw new IllegalArgumentException(Utils.format("Config '{}' invalid CompositeConfigDef config(s) '{}'", new Object[]{name, invalidConfigs}));
                  } else {
                     List<CompositeConfigDefinition.Config> refs = new ArrayList();

                     for(int i = 0; i < compositeConfigNames.size(); ++i) {
                        refs.add(new CompositeConfigDefinition.Config((String)compositeConfigNames.get(i), (String)compositeConfigSeparators.get(i)));
                     }

                     CompositeConfigDefinition compositeConfigDefinition = new CompositeConfigDefinition(name, compositeDef.label(), compositeDef.description(), group, compositeDef.displayPosition(), refs);
                     compositeDefs.add(compositeConfigDefinition);
                  }
               }
            }
         });
         return compositeDefs;
      }
   }

   private List<ConfigDefinition> extract(String configPrefix, Class klass, List<String> stageGroups, boolean isBean, Object contextMsg, Dependency[] parentDependency) {
      List errors = this.validate(configPrefix, klass, stageGroups, false, isBean, false, contextMsg);
      if (errors.isEmpty()) {
         return this.getConfigDefinitions(configPrefix, klass, stageGroups, contextMsg, parentDependency);
      } else {
         throw new IllegalArgumentException(Utils.format("Invalid ConfigDefinition: {}", new Object[]{errors}));
      }
   }

   private List<ErrorMessage> validateDependencies(List<ConfigDefinition> defs, Object contextMsg) {
      List<ErrorMessage> errors = new ArrayList();
      Map<String, ConfigDefinition> definitionsMap = new HashMap<>();
      Iterator var5 = defs.iterator();

      ConfigDefinition def;
      while(var5.hasNext()) {
         def = (ConfigDefinition)var5.next();
         definitionsMap.put(def.getName(), def);
      }

      var5 = defs.iterator();

      label41:
      while(var5.hasNext()) {
         def = (ConfigDefinition)var5.next();
         Iterator<Map.Entry<String, DependencyDescriptor>> var7 = def.getFullDependsOnMap().entrySet().iterator();

         while(true) {
            while(true) {
               Map.Entry<String, DependencyDescriptor> dependency;
               String dependsOn;
               do {
                  if (!var7.hasNext()) {
                     continue label41;
                  }

                  dependency = var7.next();
                  dependsOn = dependency.getKey();
               } while(StringUtils.isEmpty(dependsOn));

               ConfigDefinition dependsOnDef = definitionsMap.get(dependsOn);
               if (dependsOnDef == null) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_153, new Object[]{contextMsg, def.getName(), dependsOn}));
               } else {
                  Iterator var11 = (dependency.getValue()).getValues().iterator();

                  while(var11.hasNext()) {
                     Object trigger = var11.next();
                     errors.addAll(ConfigValueExtractor.get().validate(dependsOnDef.getConfigField(), dependsOnDef.getType(), (String)trigger, contextMsg, true));
                  }
               }
            }
         }
      }

      return errors;
   }

   void resolveDependencies(String configPrefix, List<ConfigDefinition> defs, Object contextMsg) {
      Map<String, ConfigDefinition> definitionsMap = new HashMap<>();
      Map<String, Map<String, Set<Object>>> dependencyMap = new HashMap<>();
      Map<String, Boolean> isFullyProcessed = new HashMap<>();
      Iterator var7 = defs.iterator();

      ConfigDefinition def;
      while(var7.hasNext()) {
         def = (ConfigDefinition)var7.next();
         definitionsMap.put(def.getName(), def);
         dependencyMap.put(def.getName(), new HashMap());
         isFullyProcessed.put(def.getName(), false);
      }

      this.getCycles().clear();
      var7 = defs.iterator();

      label161:
      while(true) {
         String dependsOnKey;
         HashSet triggers;
         Iterator var22;
         Iterator var32;
         do {
            if (!var7.hasNext()) {
               var7 = defs.iterator();

               label122:
               while(true) {
                  do {
                     Map.Entry dependsOn;
                     if (!var7.hasNext()) {
                        Preconditions.checkState(this.getCycles().isEmpty(), "The following cycles were detected in the configuration dependencies:\n" + Joiner.on("\n").join(this.getCycles()));
                        var7 = dependencyMap.entrySet().iterator();

                        while(var7.hasNext()) {
                           Map.Entry entry = (Map.Entry)var7.next();
                           Map dependencies = new HashMap();
                           ((ConfigDefinition)definitionsMap.get(entry.getKey())).setFullDependsOnMap(dependencies);
                           var22 = ((Map)entry.getValue()).entrySet().iterator();

                           while(var22.hasNext()) {
                              dependsOn = (Map.Entry)var22.next();
                              List triggerValues = new ArrayList();
                              triggerValues.addAll(((DependencyDescriptor)dependsOn.getValue()).getValues());
                              dependencies.put((String)dependsOn.getKey(), new DependencyDescriptor(((DependencyDescriptor)dependsOn.getValue()).getMatch(), triggerValues));
                           }

                           ((ConfigDefinition)definitionsMap.get(entry.getKey())).setDependsOn("");
                        }

                        return;
                     }

                     def = (ConfigDefinition)var7.next();
                  } while((Boolean)isFullyProcessed.get(def.getName()));

                  Deque stack = new ArrayDeque();
                  stack.push(new StackNode(def, new LinkedHashSet()));

                  while(true) {
                     label103:
                     while(true) {
                        if (stack.isEmpty()) {
                           continue label122;
                        }

                        StackNode current = (StackNode)stack.peek();
                        if (current.childrenAddedToStack) {
                           stack.pop();
                           Map currentDependencies = (Map)dependencyMap.get(current.def.getName());
                           triggers = new HashSet(current.def.getFullDependsOnMap().keySet());
                           Iterator var31 = triggers.iterator();

                           while(true) {
                              String child;
                              do {
                                 if (!var31.hasNext()) {
                                    isFullyProcessed.put(current.def.getName(), true);
                                    continue label103;
                                 }

                                 child = (String)var31.next();
                              } while(StringUtils.isEmpty(child));

                              Map depsOfChild = (Map)dependencyMap.get(child);
                              Iterator var37 = depsOfChild.entrySet().iterator();

                              while(var37.hasNext()) {
                                 Map.Entry depOfChild = (Map.Entry)var37.next();
                                 if (currentDependencies.containsKey(depOfChild.getKey())) {
                                    DependencyDescriptor dependencyDescriptorResult = this.performDependencyDescriptionParentChild((DependencyDescriptor)currentDependencies.get(depOfChild.getKey()), (DependencyDescriptor)depOfChild.getValue());
                                    currentDependencies.put((String)depOfChild.getKey(), dependencyDescriptorResult);
                                 } else {
                                    currentDependencies.put((String)depOfChild.getKey(), new DependencyDescriptor(((DependencyDescriptor)depOfChild.getValue()).getMatch(), ((DependencyDescriptor)depOfChild.getValue()).getValues()));
                                 }
                              }
                           }
                        } else {
                           Set children = current.def.getFullDependsOnMap().keySet();
                           String dependsOn = current.def.getDependsOn();
                           LinkedHashSet dependencyAncestors = new LinkedHashSet(current.ancestors);
                           dependencyAncestors.add(current.def.getName());
                           if (!StringUtils.isEmpty(dependsOn) && !(Boolean)isFullyProcessed.get(current.def.getDependsOn()) && !this.detectCycle(dependencyAncestors, this.getCycles(), dependsOn)) {
                              stack.push(new StackNode((ConfigDefinition)definitionsMap.get(current.def.getDependsOn()), dependencyAncestors));
                           }

                           var32 = children.iterator();

                           while(var32.hasNext()) {
                              String child = (String)var32.next();
                              if (!StringUtils.isEmpty(child) && !(Boolean)isFullyProcessed.get(child) && !this.detectCycle(dependencyAncestors, this.getCycles(), child)) {
                                 stack.push(new StackNode((ConfigDefinition)definitionsMap.get(child), dependencyAncestors));
                              }
                           }

                           current.childrenAddedToStack = true;
                        }
                     }
                  }
               }
            }

            def = (ConfigDefinition)var7.next();
            dependsOnKey = def.getDependsOn();
            if (!StringUtils.isEmpty(dependsOnKey)) {
               this.verifyDependencyExists(definitionsMap, def, dependsOnKey, contextMsg);
               ConfigDefinition dependsOnDef = (ConfigDefinition)definitionsMap.get(dependsOnKey);
               ConfigDef annotation = (ConfigDef)def.getConfigField().getAnnotation(ConfigDef.class);
               triggers = new HashSet();
               String[] var13 = annotation.triggeredByValue();
               int var14 = var13.length;

               for(int var15 = 0; var15 < var14; ++var15) {
                  String trigger = var13[var15];
                  triggers.add(ConfigValueExtractor.get().extract(dependsOnDef.getConfigField(), dependsOnDef.getType(), trigger, contextMsg, true));
               }

               ((Map)dependencyMap.get(def.getName())).put(dependsOnDef.getName(), new DependencyDescriptor(true, new ArrayList(triggers)));
            }
         } while(def.getFullDependsOnMap().isEmpty());

         var22 = def.getFullDependsOnMap().entrySet().iterator();

         while(true) {
            while(true) {
               Map.Entry dependsOn;
               do {
                  if (!var22.hasNext()) {
                     continue label161;
                  }

                  dependsOn = (Map.Entry)var22.next();
                  dependsOnKey = (String)dependsOn.getKey();
               } while(StringUtils.isEmpty(dependsOnKey));

               this.verifyDependencyExists(definitionsMap, def, dependsOnKey, contextMsg);
               triggers = new HashSet();
               ConfigDefinition dependsOnDef = (ConfigDefinition)definitionsMap.get(dependsOnKey);
               var32 = ((DependencyDescriptor)dependsOn.getValue()).getValues().iterator();

               while(var32.hasNext()) {
                  Object trigger = var32.next();
                  triggers.add(ConfigValueExtractor.get().extract(dependsOnDef.getConfigField(), dependsOnDef.getType(), (String)trigger, contextMsg, true));
               }

               Map dependencies = (Map)dependencyMap.get(def.getName());
               if (dependencies.containsKey(dependsOnKey) && ((DependencyDescriptor)dependencies.get(dependsOnKey)).getMatch().equals(((DependencyDescriptor)dependsOn.getValue()).getMatch())) {
                  Set resultValues = new HashSet(((DependencyDescriptor)dependencies.get(dependsOnKey)).getValues());
                  resultValues.addAll(triggers);
                  dependencies.put(dependsOnKey, new DependencyDescriptor(((DependencyDescriptor)dependsOn.getValue()).getMatch(), new ArrayList(resultValues)));
               } else {
                  dependencies.put(dependsOnKey, new DependencyDescriptor(((DependencyDescriptor)dependsOn.getValue()).getMatch(), new ArrayList(triggers)));
               }
            }
         }
      }
   }

   private DependencyDescriptor performDependencyDescriptionParentChild(DependencyDescriptor parent, DependencyDescriptor child) {
      DependencyDescriptor result;
      if (parent.getMatch().equals(child.getMatch())) {
         Set parentTriggers = new HashSet(parent.getValues());
         Set childTriggers = new HashSet(child.getValues());
         if (parent.getMatch()) {
            result = new DependencyDescriptor(child.getMatch(), new ArrayList(Sets.intersection(parentTriggers, childTriggers)));
         } else {
            result = new DependencyDescriptor(child.getMatch(), new ArrayList(Sets.union(parentTriggers, childTriggers)));
         }
      } else {
         ArrayList newValues;
         if (parent.getMatch() && !child.getMatch()) {
            newValues = new ArrayList();
            newValues.addAll(parent.getValues());
            newValues.removeAll(child.getValues());
            result = new DependencyDescriptor(parent.getMatch(), newValues);
         } else {
            newValues = new ArrayList();
            newValues.addAll(child.getValues());
            newValues.removeAll(parent.getValues());
            result = new DependencyDescriptor(child.getMatch(), newValues);
         }
      }

      return result;
   }

   private void verifyDependencyExists(Map<String, ConfigDefinition> definitionsMap, ConfigDefinition def, String dependsOnKey, Object contextMsg) {
      Preconditions.checkState(definitionsMap.containsKey(dependsOnKey), Utils.format("Error while processing {} ConfigDef='{}'. Dependency='{}' does not exist.", new Object[]{contextMsg, def.getName(), dependsOnKey}));
   }

   private boolean detectCycle(LinkedHashSet<String> dependencyAncestors, Set<String> cycles, final String child) {
      if (!dependencyAncestors.contains(child)) {
         return false;
      } else {
         int index = -1;
         Iterator var5 = dependencyAncestors.iterator();

         while(var5.hasNext()) {
            String s = (String)var5.next();
            ++index;
            if (s.equals(child)) {
               break;
            }
         }

         cycles.add(Joiner.on(" -> ").join(Iterables.skip(dependencyAncestors, index)) + " -> " + child);
         return true;
      }
   }

   List<ErrorMessage> validateConfigDef(String configPrefix, List<String> stageGroups, Field field,
                                        boolean isComplexField, Object contextMsg) {
      List errors = new ArrayList();
      ConfigDef annotation = (ConfigDef)field.getAnnotation(ConfigDef.class);
      errors.addAll(ConfigValueExtractor.get().validate(field, annotation, contextMsg));
      if (annotation.type() == Type.MODEL && field.getAnnotation(ListBeanModel.class) != null && isComplexField) {
         errors.add(new ErrorMessage(DefinitionError.DEF_161, new Object[]{contextMsg, field.getName()}));
      } else {
         List modelErrors = ModelDefinitionExtractor.get().validate(configPrefix + field.getName() + ".", field, contextMsg, this.stageClass);
         if (modelErrors.isEmpty()) {
            ModelDefinition model = ModelDefinitionExtractor.get().extract(configPrefix + field.getName() + ".", field, contextMsg, this.stageClass);
            errors.addAll(this.validateELFunctions(annotation, model, contextMsg));
            errors.addAll(this.validateELConstants(annotation, model, contextMsg));
         } else {
            errors.addAll(modelErrors);
         }

         if (annotation.type() != Type.NUMBER && (annotation.min() != Long.MIN_VALUE || annotation.max() != Long.MAX_VALUE)) {
            errors.add(new ErrorMessage(DefinitionError.DEF_155, new Object[]{contextMsg, field.getName()}));
         }

         errors.addAll(this.validateDependsOnName(configPrefix, annotation.dependsOn(), Utils.formatL("{} Field='{}'", new Object[]{contextMsg, field.getName()})));
      }

      if (annotation.requiredForExplorerLoad() && !annotation.explorer().explorerId().equals("")) {
         errors.add(new ErrorMessage(DefinitionError.DEF_167, new Object[]{contextMsg, field.getName()}));
      }

      return errors;
   }

   List<ErrorMessage> validateConfigDefBean(String configPrefix, Field field, List<String> stageGroups,
                                            boolean isComplexField, Object contextMsg) {
      List errors = new ArrayList();
      Class klass = field.getType();

      try {
         if (klass.isPrimitive()) {
            errors.add(new ErrorMessage(DefinitionError.DEF_162, new Object[]{contextMsg, klass.getSimpleName()}));
         } else {
            klass.getConstructor();
            List beanGroups = getGroups(field, stageGroups, contextMsg, errors);
            errors.addAll(this.validate(configPrefix, klass, beanGroups, false, true, isComplexField, contextMsg));
         }
      } catch (NoSuchMethodException var9) {
         errors.add(new ErrorMessage(DefinitionError.DEF_156, new Object[]{contextMsg, klass.getSimpleName()}));
      }

      return errors;
   }

   ConfigDefinition extractConfigDef(String configPrefix, List<String> stageGroups, Field field, Object contextMsg, Dependency[] parentDependency) {
      List errors = this.validateConfigDef(configPrefix, stageGroups, field, false, contextMsg);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid ConfigDefinition: {}", new Object[]{errors}));
      } else {
         ConfigDefinition def = null;
         ConfigDef annotation = (ConfigDef)field.getAnnotation(ConfigDef.class);
         if (annotation != null) {
            String name = field.getName();
            ConfigDef.Type type = annotation.type();
            ConfigDef.Upload upload = annotation.upload();
            String label = annotation.label();
            PlaceholderBean placeholder = new PlaceholderBean(annotation.placeholder());
            String description = annotation.description();
            Object defaultValue = ConfigValueExtractor.get().extract(field, annotation, contextMsg);
            String defaultValueFromResource = annotation.defaultValueFromResource();
            boolean required = annotation.required();
            String group = annotation.group();
            group = resolveGroup(stageGroups, group, contextMsg, errors);
            String fieldName = field.getName();
            String dependsOn = this.resolveDependsOn(configPrefix, annotation.dependsOn());
            List triggeredByValues = null;
            Map dependsOnMap = new HashMap();
            dependsOnMap.put(dependsOn, this.parseDependencyDescriptors(true, annotation.triggeredByValue()));
            Dependency[] dependencies = annotation.dependencies();
            Dependency[] var24 = dependencies;
            int displayPosition = dependencies.length;

            int var26;
            Dependency parent;
            for(var26 = 0; var26 < displayPosition; ++var26) {
               parent = var24[var26];
               if (!StringUtils.isEmpty(parent.configName())) {
                  dependsOnMap.put(this.resolveDependsOn(configPrefix, parent.configName()), this.parseDependencyDescriptors(parent));
               }
            }

            if (parentDependency != null) {
               var24 = parentDependency;
               displayPosition = parentDependency.length;

               for(var26 = 0; var26 < displayPosition; ++var26) {
                  parent = var24[var26];
                  dependsOnMap.put(this.resolveDependsOn(configPrefix, parent.configName() + "^"), this.parseDependencyDescriptors(parent));
               }
            }

            ModelDefinition model = ModelDefinitionExtractor.get().extract(configPrefix + field.getName() + ".", field, contextMsg, this.stageClass);
            if (model != null) {
               defaultValue = model.getModelType().prepareDefault(defaultValue);
            }

            displayPosition = annotation.displayPosition();
            List elFunctionDefinitions = this.getELFunctions(annotation, model, contextMsg);
            List elConstantDefinitions = this.getELConstants(annotation, model, contextMsg);
            ImmutableList.Builder builder = (new ImmutableList.Builder()).add(annotation.elDefs()).add(ConcreteELDefinitionExtractor.DEFAULT_EL_DEFS);
            if (annotation.type() == Type.CREDENTIAL) {
               builder.add(CredentialEL.class);
            }

            List elDefs = builder.build();
            long min = annotation.min();
            long max = annotation.max();
            String mode = annotation.mode() != null ? this.getMimeString(annotation.mode()) : null;
            int lines = annotation.lines();
            ConfigDef.Evaluation evaluation = annotation.evaluation();
            String connectionType = annotation.connectionType();
            boolean requiredForExplorerLoad = annotation.requiredForExplorerLoad();
            boolean useForExplorerLoad = annotation.useForExplorerLoad();
            ExplorerConfigDef explorerConfigDef = this.extractExplorerConfig(annotation.explorer());
            List constraints = new ArrayList();
            Constraint[] var42 = annotation.constraints();
            int var43 = var42.length;

            for(int var44 = 0; var44 < var43; ++var44) {
               Constraint constrain = var42[var44];
               constraints.add(new ConstraintBean(constrain));
            }

            def = new ConfigDefinition(field, configPrefix + name, type, upload, label, placeholder, description, defaultValue, defaultValueFromResource, required, group, fieldName, model, dependsOn, (List)triggeredByValues, displayPosition, elFunctionDefinitions, elConstantDefinitions, min, max, mode, lines, elDefs, evaluation, dependsOnMap, annotation.displayMode(), connectionType, requiredForExplorerLoad, useForExplorerLoad, explorerConfigDef, null, constraints);
         }

         return def;
      }
   }

   private DependencyDescriptor parseDependencyDescriptors(boolean match, String[] values) {
      return new DependencyDescriptor(match, Arrays.asList(values));
   }

   private DependencyDescriptor parseDependencyDescriptors(Dependency dependency) {
      return this.parseDependencyDescriptors(dependency.matchValues(), dependency.triggeredByValues());
   }

   private List<ErrorMessage> validateDependsOnName(String configPrefix, String dependsOn, Object contextMsg) {
      List errors = new ArrayList();
      if (!dependsOn.isEmpty()) {
         if (dependsOn.startsWith("^")) {
            if (dependsOn.substring(1).contains("^")) {
               errors.add(new ErrorMessage(DefinitionError.DEF_157, new Object[]{contextMsg}));
            }
         } else if (dependsOn.endsWith("^")) {
            boolean gaps = false;

            int relativeCount;
            for(relativeCount = dependsOn.indexOf("^"); !gaps && relativeCount < dependsOn.length(); ++relativeCount) {
               gaps = dependsOn.charAt(relativeCount) != '^';
            }

            if (gaps) {
               errors.add(new ErrorMessage(DefinitionError.DEF_158, new Object[]{contextMsg}));
            } else {
               relativeCount = dependsOn.length() - dependsOn.indexOf("^");
               int dotCount = configPrefix.split("\\.").length;
               if (relativeCount > dotCount) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_159, new Object[]{contextMsg, relativeCount, dotCount, configPrefix}));
               }
            }
         }
      }

      return errors;
   }

   private String resolveDependsOn(String configPrefix, String dependsOn) {
      if (!dependsOn.isEmpty()) {
         if (dependsOn.startsWith("^")) {
            dependsOn = dependsOn.substring(1);
         } else if (dependsOn.endsWith("^")) {
            configPrefix = configPrefix.substring(0, configPrefix.length() - 1);

            for(int relativeCount = dependsOn.length() - dependsOn.indexOf("^"); relativeCount > 0; --relativeCount) {
               int pos = configPrefix.lastIndexOf(".");
               configPrefix = pos == -1 ? "" : configPrefix.substring(0, pos);
            }

            if (!configPrefix.isEmpty()) {
               configPrefix = configPrefix + ".";
            }

            dependsOn = configPrefix + dependsOn.substring(0, dependsOn.indexOf("^"));
         } else {
            dependsOn = configPrefix + dependsOn;
         }
      }

      return dependsOn;
   }

   private String getMimeString(ConfigDef.Mode mode) {
      switch (mode) {
         case JSON:
            return "application/json";
         case PLAIN_TEXT:
            return "text/plain";
         case PYTHON:
            return "text/x-python";
         case JAVASCRIPT:
            return "text/javascript";
         case RUBY:
            return "text/x-ruby";
         case JAVA:
            return "text/x-java";
         case GROOVY:
            return "text/x-groovy";
         case SCALA:
            return "text/x-scala";
         case SQL:
            return "text/x-sql";
         case SHELL:
            return "text/x-sh";
         default:
            return null;
      }
   }

   private List<ErrorMessage> validateELFunctions(ConfigDef annotation, ModelDefinition model, Object contextMsg) {
      List<ErrorMessage> errors;
      if (!TYPES_SUPPORTING_ELS.contains(annotation.type()) && (annotation.type() != Type.MODEL || !MODELS_SUPPORTING_ELS.contains(model.getModelType()))) {
         errors = new ArrayList();
      } else {
         errors = ConcreteELDefinitionExtractor.get().validateFunctions(annotation.elDefs(), contextMsg);
         if (((List)errors).isEmpty() && annotation.evaluation() == Evaluation.EXPLICIT) {
            List elFunctionDefinitions = this.getELFunctions(annotation, model, contextMsg);
            Iterator var6 = elFunctionDefinitions.iterator();

            while(var6.hasNext()) {
               ElFunctionDefinition def = (ElFunctionDefinition)var6.next();
               if (def.isImplicitOnly()) {
                  (errors).add(new ErrorMessage(DefinitionError.DEF_166, new Object[]{contextMsg, def.getName()}));
               }
            }
         }
      }

      return errors;
   }

   private List<ElFunctionDefinition> getELFunctions(ConfigDef annotation, ModelDefinition model, Object contextMsg) {
      List<ElFunctionDefinition> functions = Collections.emptyList();
      if (TYPES_SUPPORTING_ELS.contains(annotation.type()) || annotation.type() == Type.MODEL && MODELS_SUPPORTING_ELS.contains(model.getModelType())) {
         List elClasses = ImmutableList.copyOf(annotation.elDefs());
         if (annotation.type() == Type.CREDENTIAL) {
            elClasses = ImmutableList.builder().addAll(elClasses).add(CredentialEL.class).add(VaultEL.class).build();
         }

         functions = ConcreteELDefinitionExtractor.get().extractFunctions((Class[])elClasses.toArray(new Class[elClasses.size()]), contextMsg);
      }

      return functions;
   }

   private List<ErrorMessage> validateELConstants(ConfigDef annotation, ModelDefinition model, Object contextMsg) {
      List<ErrorMessage> errors;
      if (!TYPES_SUPPORTING_ELS.contains(annotation.type()) && (annotation.type() != Type.MODEL || !MODELS_SUPPORTING_ELS.contains(model.getModelType()))) {
         errors = new ArrayList();
      } else {
         errors = ConcreteELDefinitionExtractor.get().validateConstants(annotation.elDefs(), contextMsg);
      }

      return errors;
   }

   private List<ElConstantDefinition> getELConstants(ConfigDef annotation, ModelDefinition model, Object contextMsg) {
      List<ElConstantDefinition> functions = Collections.emptyList();
      if (TYPES_SUPPORTING_ELS.contains(annotation.type()) || annotation.type() == Type.MODEL && MODELS_SUPPORTING_ELS.contains(model.getModelType())) {
         functions = ConcreteELDefinitionExtractor.get().extractConstants(annotation.elDefs(), contextMsg);
      }

      return functions;
   }

   private Dependency createDependency(final String name, final String[] triggeredByValues, final boolean matchValues) {
      return new Dependency() {
         public String configName() {
            return name;
         }

         public String[] triggeredByValues() {
            return triggeredByValues;
         }

         public boolean matchValues() {
            return matchValues;
         }

         public Class annotationType() {
            return Dependency.class;
         }
      };
   }

   private ExplorerConfigDef extractExplorerConfig(ExplorerConfigDef configDef) {
      return !"".equals(configDef.explorerId()) ? configDef : null;
   }

   static {
      TYPES_SUPPORTING_ELS = ImmutableSet.of(Type.LIST, Type.MAP, Type.NUMBER, Type.STRING, Type.TEXT, Type.CREDENTIAL, new ConfigDef.Type[0]);
      MODELS_SUPPORTING_ELS = ImmutableSet.of(ModelType.PREDICATE);
   }

   private class StackNode {
      final ConfigDefinition def;
      boolean childrenAddedToStack;
      final LinkedHashSet ancestors;

      StackNode(ConfigDefinition def, LinkedHashSet ancestors) {
         this.def = def;
         this.childrenAddedToStack = false;
         this.ancestors = ancestors;
      }
   }
}
