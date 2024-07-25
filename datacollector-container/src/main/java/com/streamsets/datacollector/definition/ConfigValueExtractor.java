package com.streamsets.datacollector.definition;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.primitives.Primitives;
import com.streamsets.datacollector.credential.ClearCredentialValue;
import com.streamsets.datacollector.execution.store.FilePipelineStateStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class ConfigValueExtractor {
   private static final ConfigValueExtractor EXTRACTOR = new ConfigValueExtractor() {
   };
   public static final Set<Class> BOOLEAN_TYPES;
   public static final Set<Class> NUMBER_TYPES;
   public static final Set<Class> CHARACTER_TYPES;

   public static ConfigValueExtractor get() {
      return EXTRACTOR;
   }
   private static final Logger LOG = LoggerFactory.getLogger(ConfigValueExtractor.class);

   public static boolean isCredentialValueConfig(Class type) {
      return CredentialValue.class.isAssignableFrom(type);
   }

   public List<ErrorMessage> validate(Field field, ConfigDef.Type type, String valueStr, Object contextMsg, boolean isTrigger) {
      List<ErrorMessage> errors = new ArrayList();
      if (!valueStr.isEmpty()) {
         if (ElUtil.isElString(valueStr)) {
            if (isTrigger) {
               errors.add(new ErrorMessage(DefinitionError.DEF_000, new Object[]{contextMsg, valueStr}));
            }
         } else {
            List list;
            switch (type) {
               case BOOLEAN:
                  if (!BOOLEAN_TYPES.contains(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_001, new Object[]{contextMsg, field.getType()}));
                  }
                  break;
               case NUMBER:
                  if (!NUMBER_TYPES.contains(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_002, new Object[]{contextMsg}));
                  }

                  try {
                     Class wrapper;
                     if (Primitives.isWrapperType(field.getType())) {
                        wrapper = field.getType();
                     } else {
                        wrapper = Primitives.wrap(field.getType());
                     }

                     wrapper.getMethod("valueOf", String.class).invoke(null, valueStr);
                  } catch (Exception var16) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_013, new Object[]{contextMsg, valueStr}));
                  }
                  break;
               case STRING:
               case MODEL:
                  if (!String.class.isAssignableFrom(field.getType()) && !field.getType().isEnum() && !List.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_003, new Object[]{contextMsg, field.getType()}));
                  }

                  if (field.getType().isEnum()) {
                     try {
                        Enum.valueOf(((Class<Enum>) field.getType()), valueStr);
                     } catch (IllegalArgumentException var15) {
                        errors.add(new ErrorMessage(DefinitionError.DEF_004, new Object[]{contextMsg, field.getType(), valueStr}));
                     }
                  } else if (List.class.isAssignableFrom(field.getType())) {
                     try {
                        list = (List)ObjectMapperFactory.get().readValue(valueStr, List.class);

                        try {
                           this.convertElementsToEnum(field, list);
                        } catch (Exception var13) {
                           errors.add(new ErrorMessage(DefinitionError.DEF_012, new Object[]{contextMsg, this.getListType(field).getSimpleName(), var13.toString()}));
                        }
                     } catch (Exception var14) {
                        errors.add(new ErrorMessage(DefinitionError.DEF_006, new Object[]{contextMsg, valueStr, var14.toString()}));
                     }
                  }
                  break;
               case LIST:
                  if (!List.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_005, new Object[]{contextMsg, field.getType()}));
                  }

                  try {
                     list = (List)ObjectMapperFactory.get().readValue(valueStr, List.class);

                     try {
                        this.convertElementsToEnum(field, list);
                     } catch (Exception var11) {
                        errors.add(new ErrorMessage(DefinitionError.DEF_012, new Object[]{contextMsg, this.getListType(field).getSimpleName(), var11.toString()}));
                     }
                  } catch (Exception var12) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_006, new Object[]{contextMsg, valueStr, var12.toString()}));
                  }
                  break;
               case MAP:
                  if (!Map.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_007, new Object[]{contextMsg, field.getType()}));
                  }

                  try {
                     ObjectMapperFactory.get().readValue(valueStr, LinkedHashMap.class);
                  } catch (Exception var10) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_008, new Object[]{contextMsg, valueStr}));
                  }
                  break;
               case CHARACTER:
                  if (!CHARACTER_TYPES.contains(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_009, new Object[]{contextMsg}));
                  }

                  if (valueStr.length() > 1) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_010, new Object[]{contextMsg, valueStr}));
                  }
                  break;
               case TEXT:
                  if (!String.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_011, new Object[]{contextMsg, field.getType()}));
                  }
                  break;
               case CREDENTIAL:
                  if (!CredentialValue.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_014, new Object[]{contextMsg, field.getType()}));
                  }
                  break;
               case RUNTIME:
                  if (field.getType().isEnum()) {
                     try {
                        Enum.valueOf(((Class<Enum>) field.getType()), valueStr);
                     } catch (IllegalArgumentException var9) {
                        errors.add(new ErrorMessage(DefinitionError.DEF_004, new Object[]{contextMsg, field.getType(), valueStr}));
                     }
                  } else if (!NUMBER_TYPES.contains(field.getType()) && !String.class.isAssignableFrom(field.getType())) {
                     errors.add(new ErrorMessage(DefinitionError.DEF_015, new Object[]{contextMsg, field.getType()}));
                  }
            }

            if (StringUtils.isNotEmpty(((ConfigDef)field.getAnnotation(ConfigDef.class)).connectionType())) {
               if (type != Type.MODEL) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_016, new Object[]{contextMsg, field.getType()}));
               }

               if (!String.class.isAssignableFrom(field.getType())) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_017, new Object[]{contextMsg, field.getType()}));
               }

               ValueChooserModel chooser = (ValueChooserModel)field.getAnnotation(ValueChooserModel.class);
               if (chooser == null || !chooser.value().equals(ConnectionDef.Constants.ConnectionChooserValues.class)) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_018, new Object[]{contextMsg, field.getType()}));
               }
            }
         }
      }

      return errors;
   }

   public List<ErrorMessage> validate(Field field, ConfigDef def, Object contextMsg) {
      return this.validate(field, def.type(), def.defaultValue(), contextMsg, false);
   }

   public Object extract(Field field, ConfigDef def, Object contextMsg) {
      return this.extract(field, def.type(), def.defaultValue(), contextMsg, false);
   }

   public Object extract(Field field, ConfigDef.Type type, String valueStr, Object contextMsg, boolean isTrigger) {
      List<ErrorMessage> errors = this.validate(field, type, valueStr, contextMsg, isTrigger);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid configuration value: {}", new Object[]{errors}));
      } else {
         Object value = null;
         if (valueStr != null && !valueStr.isEmpty()) {
            if (ElUtil.isElString(valueStr)) {
               value = valueStr;
            } else {
               try {
                  switch (type) {
                     case BOOLEAN:
                        value = Boolean.parseBoolean(valueStr);
                        break;
                     case NUMBER:
                        value = this.extractAsNumber(field, valueStr);
                        break;
                     case STRING:
                     case MODEL:
                        if (field.getType() == String.class) {
                           value = valueStr;
                        } else if (field.getType().isEnum()) {
                           value = Enum.valueOf(((Class<Enum>)field.getType()), valueStr);
                        } else if (List.class.isAssignableFrom(field.getType())) {
                           value = ObjectMapperFactory.get().readValue(valueStr, List.class);
                           value = this.convertElementsToEnum(field, (List)value);
                        }
                        break;
                     case LIST:
                        value = this.extractAsList(field, valueStr);
                        break;
                     case MAP:
                        Map map = ObjectMapperFactory.get().readValue(valueStr, LinkedHashMap.class);
                        List list = new ArrayList();
                        Iterator var10 = map.entrySet().iterator();

                        while(var10.hasNext()) {
                           Map.Entry entry = (Map.Entry)var10.next();
                           list.add(ImmutableMap.of("key", entry.getKey(), "value", entry.getValue()));
                        }

                        value = list;
                        break;
                     case CHARACTER:
                        value = valueStr.charAt(0);
                        break;
                     case TEXT:
                        value = valueStr;
                        break;
                     case CREDENTIAL:
                        value = valueStr;
                        //value = new ClearCredentialValue(valueStr);
//                        LOG.info("yyyyyyy extract CREDENTIAL {}/{}", valueStr, value.toString());
                        LOG.info("yyyyyyy ommits CREDENTIAL {}", valueStr);
                        break;
                     case RUNTIME:
                        value = this.extractAsRuntime(field, valueStr);
                  }
               } catch (IOException var12) {
                  throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var12.toString()}), var12);
               }
            }
         } else {
            value = null;
         }

         return value;
      }
   }

   private Object extractAsRuntime(Field field, String valueStr) {
      if (field.getType() != Byte.TYPE && field.getType() != Byte.class && field.getType() != Short.TYPE && field.getType() != Short.class && field.getType() != Integer.TYPE && field.getType() != Integer.class && field.getType() != Long.TYPE && field.getType() != Long.class && field.getType() != Float.TYPE && field.getType() != Float.class && field.getType() != Double.TYPE && field.getType() != Double.class) {
         if (String.class.isAssignableFrom(field.getType())) {
            return valueStr;
         } else if (field.getType().isEnum()) {
            return Enum.valueOf((Class<Enum>)field.getType(), valueStr);
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid type for RUNTIME type: {}", new Object[]{field.getType()}));
         }
      } else {
         return this.extractAsNumber(field, valueStr);
      }
   }

   private Object extractAsList(Field field, String valueStr) throws IOException {
      Object value = ObjectMapperFactory.get().readValue(valueStr, List.class);
      value = this.convertElementsToEnum(field, (List)value);
      return value;
   }

   private Object extractAsNumber(Field field, String valueStr) {
      if (field.getType() != Byte.TYPE && field.getType() != Byte.class) {
         if (field.getType() != Short.TYPE && field.getType() != Short.class) {
            if (field.getType() != Integer.TYPE && field.getType() != Integer.class) {
               if (field.getType() != Long.TYPE && field.getType() != Long.class) {
                  if (field.getType() != Float.TYPE && field.getType() != Float.class) {
                     if (field.getType() != Double.TYPE && field.getType() != Double.class) {
                        throw new IllegalArgumentException(Utils.format("Invalid number type: ", new Object[]{field.getType()}));
                     } else {
                        return Double.parseDouble(valueStr);
                     }
                  } else {
                     return Float.parseFloat(valueStr);
                  }
               } else {
                  return Long.parseLong(valueStr);
               }
            } else {
               return Integer.parseInt(valueStr);
            }
         } else {
            return Short.parseShort(valueStr);
         }
      } else {
         return Byte.parseByte(valueStr);
      }
   }

   Class getListType(Field listField) {
      return (Class)((ParameterizedType)listField.getGenericType()).getActualTypeArguments()[0];
   }

   List convertElementsToEnum(Field listField, List list) {
      Class elementClass = this.getListType(listField);
      if (elementClass.isEnum()) {
         for(int i = 0; i < list.size(); ++i) {
            list.set(i, Enum.valueOf(elementClass, (String)list.get(i)));
         }
      }

      return list;
   }

   static {
      BOOLEAN_TYPES = ImmutableSet.of(Boolean.class, Boolean.TYPE);
      NUMBER_TYPES = ImmutableSet.of(Byte.class, Byte.TYPE, Short.class, Short.TYPE, Integer.class, Integer.TYPE, new Class[]{Long.class, Long.TYPE, Float.class, Float.TYPE, Double.class, Double.TYPE});
      CHARACTER_TYPES = ImmutableSet.of(Character.class, Character.TYPE);
   }
}
