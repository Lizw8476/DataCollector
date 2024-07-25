package com.streamsets.datacollector.definition;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.config.ModelDefinition;
import com.streamsets.datacollector.config.ModelType;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.PredicateModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class ModelDefinitionExtractor {
   private static final Logger LOG = LoggerFactory.getLogger(ModelDefinitionExtractor.class);
   private static final ModelDefinitionExtractor EXTRACTOR = new Extractor();

   public abstract List validate(String var1, Field var2, Object var3, Class var4);

   public abstract ModelDefinition extract(String var1, Field var2, Object var3, Class var4);

   public static ModelDefinitionExtractor get() {
      return EXTRACTOR;
   }

   static class Extractor extends ModelDefinitionExtractor {
      private static final Map MODEL_EXTRACTOR = ImmutableMap.builder().put(FieldSelectorModel.class, new FieldSelectorExtractor()).put(ValueChooserModel.class, new ValueChooserExtractor()).put(MultiValueChooserModel.class, new MultiValueChooserExtractor()).put(PredicateModel.class, new PredicateExtractor()).put(ListBeanModel.class, new ListBeanExtractor()).build();

      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = new ArrayList();
         ConfigDef configAnnotation = (ConfigDef)field.getAnnotation(ConfigDef.class);
         if (configAnnotation != null && configAnnotation.type() == Type.MODEL) {
            List modelAnnotations = new ArrayList();
            Iterator var8 = MODEL_EXTRACTOR.keySet().iterator();

            while(var8.hasNext()) {
               Class modelAnnotationClass = (Class)var8.next();
               Annotation modelAnnotation = field.getAnnotation(modelAnnotationClass);
               if (modelAnnotation != null) {
                  modelAnnotations.add(modelAnnotation);
               }
            }

            if (modelAnnotations.isEmpty()) {
               errors.add(new ErrorMessage(DefinitionError.DEF_200, new Object[]{contextMsg}));
            }

            if (modelAnnotations.size() > 1) {
               errors.add(new ErrorMessage(DefinitionError.DEF_201, new Object[]{contextMsg, modelAnnotations}));
            }

            if (modelAnnotations.size() > 0) {
               Annotation modelAnnotation = (Annotation)modelAnnotations.get(0);
               ModelDefinitionExtractor extractor = (ModelDefinitionExtractor)MODEL_EXTRACTOR.get(modelAnnotation.annotationType());
               if (extractor == null) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_202, new Object[]{contextMsg, modelAnnotation}));
               } else {
                  errors.addAll(extractor.validate(configPrefix, field, contextMsg, stageClass));
               }
            }
         }

         return errors;
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (!errors.isEmpty()) {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         } else {
            ModelDefinition def = null;
            ConfigDef configAnnotation = (ConfigDef)field.getAnnotation(ConfigDef.class);
            if (configAnnotation != null && configAnnotation.type() == Type.MODEL) {
               Set modelAnnotations = new HashSet();
               Iterator var9 = MODEL_EXTRACTOR.keySet().iterator();

               while(var9.hasNext()) {
                  Class modelAnnotationClass = (Class)var9.next();
                  Annotation modelAnnotation = field.getAnnotation(modelAnnotationClass);
                  if (modelAnnotation != null) {
                     modelAnnotations.add(modelAnnotation);
                  }
               }

               Annotation modelAnnotation = (Annotation)modelAnnotations.iterator().next();
               ModelDefinitionExtractor extractor = (ModelDefinitionExtractor)MODEL_EXTRACTOR.get(modelAnnotation.annotationType());
               def = extractor.extract(configPrefix, field, contextMsg, stageClass);
            }

            return def;
         }
      }
   }

   static class ListBeanExtractor extends ModelDefinitionExtractor {
      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = new ArrayList();
         if (!List.class.isAssignableFrom(field.getType())) {
            errors.add(new ErrorMessage(DefinitionError.DEF_230, new Object[]{contextMsg}));
         } else {
            Class listBeanClass = (Class)((ParameterizedType)field.getGenericType()).getActualTypeArguments()[0];
            errors.addAll(ConfigDefinitionExtractor.get(stageClass).validateComplexField("", listBeanClass, Collections.emptyList(), contextMsg));
         }

         return errors;
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (errors.isEmpty()) {
            Class listBeanClass = (Class)((ParameterizedType)field.getGenericType()).getActualTypeArguments()[0];
            List configDefs = ConfigDefinitionExtractor.get(stageClass).extract("", listBeanClass, Collections.emptyList(), contextMsg);
            List beanGroups = StageDefinitionExtractor.getGroups(listBeanClass);
            return new ModelDefinition(ModelType.LIST_BEAN, null, null, null, listBeanClass, configDefs, ConfigDefinitionExtractor.get(stageClass).extractComposites("", listBeanClass, beanGroups, configDefs, contextMsg), null);
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         }
      }
   }

   static class PredicateExtractor extends ModelDefinitionExtractor {
      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         return new ArrayList();
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (errors.isEmpty()) {
            return new ModelDefinition(ModelType.PREDICATE, null, null, null, null, null, null, null);
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         }
      }
   }

   static class MultiValueChooserExtractor extends ModelDefinitionExtractor {
      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = new ArrayList();

         try {
            MultiValueChooserModel multiValueChooserModel = (MultiValueChooserModel)field.getAnnotation(MultiValueChooserModel.class);
            ChooserValues var7 = PipelineConfigurationUtil.getValues(multiValueChooserModel.value());
         } catch (Exception var8) {
            errors.add(new ErrorMessage(DefinitionError.DEF_220, new Object[]{contextMsg, var8.toString()}));
         }

         return errors;
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (errors.isEmpty()) {
            MultiValueChooserModel multiValueChooserModel = (MultiValueChooserModel)field.getAnnotation(MultiValueChooserModel.class);

            try {
               ChooserValues values = PipelineConfigurationUtil.getValues(multiValueChooserModel.value());
               return new ModelDefinition(ModelType.MULTI_VALUE_CHOOSER, values.getClass().getName(), values.getValues(), values.getLabels(), null, null, null, null);
            } catch (Exception var8) {
               throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var8.toString()}), var8);
            }
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         }
      }
   }

   static class ValueChooserExtractor extends ModelDefinitionExtractor {
      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = new ArrayList();

         try {
            ValueChooserModel valueChooserModel = (ValueChooserModel)field.getAnnotation(ValueChooserModel.class);
            ChooserValues var7 = PipelineConfigurationUtil.getValues(valueChooserModel.value());
         } catch (Exception var8) {
            ModelDefinitionExtractor.LOG.error("Cannot get value chooser values", var8);
            errors.add(new ErrorMessage(DefinitionError.DEF_220, new Object[]{contextMsg, var8.toString()}));
         }

         return errors;
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (errors.isEmpty()) {
            ValueChooserModel valueChooserModel = (ValueChooserModel)field.getAnnotation(ValueChooserModel.class);

            try {
               ChooserValues values = PipelineConfigurationUtil.getValues(valueChooserModel.value());
               return new ModelDefinition(ModelType.VALUE_CHOOSER, values.getClass().getName(), values.getValues(), values.getLabels(), null, null, null, valueChooserModel.filteringConfig());
            } catch (Exception var8) {
               throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var8.toString()}), var8);
            }
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         }
      }
   }

   static class FieldSelectorExtractor extends ModelDefinitionExtractor {
      public List validate(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         return new ArrayList();
      }

      public ModelDefinition extract(String configPrefix, Field field, Object contextMsg, Class stageClass) {
         List errors = this.validate(configPrefix, field, contextMsg, stageClass);
         if (errors.isEmpty()) {
            FieldSelectorModel fieldSelectorModel = (FieldSelectorModel)field.getAnnotation(FieldSelectorModel.class);
            ModelType modelType = fieldSelectorModel.singleValued() ? ModelType.FIELD_SELECTOR : ModelType.FIELD_SELECTOR_MULTI_VALUE;
            return new ModelDefinition(modelType, null, null, null, null, null, null, null);
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid ModelDefinition: {}", new Object[]{errors}));
         }
      }
   }
}
