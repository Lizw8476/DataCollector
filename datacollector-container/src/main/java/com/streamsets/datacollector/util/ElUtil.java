package com.streamsets.datacollector.util;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.credential.ClearCredentialValue;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.el.StringEL;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class ElUtil {
   private static final String EL_PREFIX = "${";
   private static final String CONSTANTS = "constants";

   private ElUtil() {
   }

   public static Object evaluate(String errorDescription, Object value, ConfigDefinition configDefinition, Map constants) throws ELEvalException {
      ELEvaluator elEvaluator = createElEval(configDefinition.getName(), constants, getElDefs(configDefinition));
      Type genericType = configDefinition.getConfigField().getGenericType();
      Class klass;
      if (genericType instanceof ParameterizedType) {
         klass = String.class;
      } else if (genericType instanceof Enum) {
         klass = String.class;
      } else {
         klass = (Class)genericType;
      }

      if (configDefinition.getType() == com.streamsets.pipeline.api.ConfigDef.Type.CREDENTIAL) {
         value = elEvaluator.eval(new ELVariables(constants), (String)value, Object.class);
         if (value != null && !(value instanceof String)) {
            if (!(value instanceof CredentialValue)) {
               throw new ELEvalException(ContainerError.CONTAINER_01500, new Object[]{errorDescription, configDefinition.getName(), value.getClass()});
            }
         } else {
            value = new ClearCredentialValue((String)value);
         }
      } else {
         value = elEvaluator.eval(new ELVariables(constants), (String)value, klass);
      }

      return value;
   }

   public static boolean isElString(Object value) {
      return value instanceof String && ((String)value).contains("${");
   }

   public static Class[] getElDefs(ConfigDefinition configDefinition) {
      List elDefs = configDefinition.getElDefs();
      if (elDefs != null && elDefs.size() > 0) {
         return (Class[])elDefs.toArray(new Class[elDefs.size()]);
      } else {
         Class[] elDefClasses = new Class[]{RuntimeEL.class, StringEL.class};
         return elDefClasses;
      }
   }

   public static Class[] getElDefClassArray(List elDefs) {
      Class[] elDefClasses = new Class[elDefs.size() + 2];

      int i;
      for(i = 0; i < elDefs.size(); ++i) {
         elDefClasses[i] = (Class)elDefs.get(i);
      }

      elDefClasses[i++] = RuntimeEL.class;
      elDefClasses[i] = StringEL.class;
      return elDefClasses;
   }

   public static ELEvaluator createElEval(String name, Map constants, Class... elDefs) {
      return new ELEvaluator(name, false, constants, ConcreteELDefinitionExtractor.get(), elDefs);
   }

   public static Map getConstants(List pipelineConf) {
      return PipelineConfigurationUtil.getFlattenedMap("constants", pipelineConf);
   }
}
