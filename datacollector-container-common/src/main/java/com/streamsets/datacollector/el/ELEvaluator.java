package com.streamsets.datacollector.el;

import com.streamsets.datacollector.definition.ELDefinitionExtractor;
import com.streamsets.datacollector.util.ContainerCommonError;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.servlet.jsp.el.ELException;
import javax.servlet.jsp.el.FunctionMapper;
import javax.servlet.jsp.el.VariableResolver;
import org.apache.commons.el.LruExpressionEvaluatorImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ELEvaluator extends ELEval {
   private static final Logger LOG = LoggerFactory.getLogger(ELEvaluator.class);
   private final String configName;
   private final Map constants;
   private final Map functionsByNamespace;
   private final FunctionMapperImpl functionMapper;
   private final List elFunctionDefinitions;
   private final List elConstantDefinitions;
   private final ELDefinitionExtractor elDefinitionExtractor;
   private static final LruExpressionEvaluatorImpl EVALUATOR = new LruExpressionEvaluatorImpl();

   public ELEvaluator(String configName, boolean explicit, Map constants, ELDefinitionExtractor elDefinitionExtractor, List elFuncConstDefClasses) {
      this(configName, explicit, constants, elDefinitionExtractor, (Class[])elFuncConstDefClasses.toArray(new Class[elFuncConstDefClasses.size()]));
   }

   public ELEvaluator(String configName, boolean explicit, Map constants, ELDefinitionExtractor elDefinitionExtractor, Class... elFuncConstDefClasses) {
      this.configName = configName;
      this.constants = new HashMap(constants);
      this.functionsByNamespace = new HashMap();
      this.elFunctionDefinitions = new ArrayList();
      this.elConstantDefinitions = new ArrayList();
      this.elDefinitionExtractor = elDefinitionExtractor;
      this.populateConstantsAndFunctions(explicit, elFuncConstDefClasses);
      this.functionMapper = new FunctionMapperImpl();
   }

   public ELEvaluator(String configName, ELDefinitionExtractor elDefinitionExtractor, Class... elFuncConstDefClasses) {
      this(configName, true, elDefinitionExtractor, elFuncConstDefClasses);
   }

   public ELEvaluator(String configName, boolean explicit, ELDefinitionExtractor elDefinitionExtractor, Class... elFuncConstDefClasses) {
      this(configName, explicit, new HashMap(), elDefinitionExtractor, (Class[])elFuncConstDefClasses);
   }

   private void populateConstantsAndFunctions(boolean explicit, Class... elFuncConstDefClasses) {
      if (elFuncConstDefClasses != null) {
         Iterator var3 = this.elDefinitionExtractor.extractFunctions((Class[])elFuncConstDefClasses, "").iterator();

         label29:
         while(true) {
            ElFunctionDefinition function;
            do {
               if (!var3.hasNext()) {
                  var3 = this.elDefinitionExtractor.extractConstants((Class[])elFuncConstDefClasses, "").iterator();

                  while(var3.hasNext()) {
                     ElConstantDefinition constant = (ElConstantDefinition)var3.next();
                     this.elConstantDefinitions.add(constant);
                     this.constants.put(constant.getName(), constant.getValue());
                  }
                  break label29;
               }

               function = (ElFunctionDefinition)var3.next();
            } while(function.isImplicitOnly() && explicit);

            this.elFunctionDefinitions.add(function);
            this.registerFunction(function);
         }
      }

   }

   private void registerFunction(ElFunctionDefinition function) {
      String namespace;
      String functionName;
      if (function.getName().contains(":")) {
         String[] tokens = function.getName().split(":");
         namespace = tokens[0];
         functionName = tokens[1];
      } else {
         namespace = "";
         functionName = function.getName();
      }

      Map namespaceFunctions = (Map)this.functionsByNamespace.get(namespace);
      if (namespaceFunctions == null) {
         namespaceFunctions = new HashMap();
         this.functionsByNamespace.put(namespace, namespaceFunctions);
      }

      ((Map)namespaceFunctions).put(functionName, function.getMethod());
   }

   public String getConfigName() {
      return this.configName;
   }

   public ELVars createVariables() {
      return new ELVariables(this.constants);
   }

   public static void parseEL(String el) throws ELEvalException {
      try {
         EVALUATOR.parseExpressionString(el);
      } catch (ELException var2) {
         LOG.debug("Error parsering EL '{}': {}", new Object[]{el, var2.toString(), var2});
         throw new ELEvalException(ContainerCommonError.CTRCMN_0101, new Object[]{el, var2.toString(), var2});
      }
   }

   public Object evaluate(final ELVars vars, String expression, Class returnType) throws ELEvalException {
      VariableResolver variableResolver = new VariableResolver() {
         public Object resolveVariable(String name) throws ELException {
            Object value = ELEvaluator.this.constants.get(name);
            if (!vars.hasVariable(name)) {
               if (value == null && !ELEvaluator.this.constants.containsKey(name)) {
                  throw new ELException(Utils.format("Constants/Variable '{}' cannot be resolved", new Object[]{name}));
               }
            } else {
               value = vars.getVariable(name);
            }

            return value;
         }
      };

      try {
         return EVALUATOR.evaluate(expression, returnType, variableResolver, this.functionMapper);
      } catch (ELException var7) {
         Throwable t = var7;
         if (var7.getRootCause() != null) {
            t = var7.getRootCause();
            if (var7.getCause() == null) {
               var7.initCause((Throwable)t);
            }
         }

         LOG.debug("Error valuating EL '{}': {}", new Object[]{expression, var7.toString(), var7});
         throw new ELEvalException(ContainerCommonError.CTRCMN_0100, new Object[]{expression, ((Throwable)t).toString(), var7});
      }
   }

   public List getElFunctionDefinitions() {
      return this.elFunctionDefinitions;
   }

   public List getElConstantDefinitions() {
      return this.elConstantDefinitions;
   }

   private class FunctionMapperImpl implements FunctionMapper {
      private FunctionMapperImpl() {
      }

      public Method resolveFunction(String functionNamespace, String functionName) {
         Map namespaceFunctions = (Map)ELEvaluator.this.functionsByNamespace.get(functionNamespace);
         return namespaceFunctions == null ? null : (Method)namespaceFunctions.get(functionName);
      }

      // $FF: synthetic method
      FunctionMapperImpl(Object x1) {
         this();
      }
   }
}
