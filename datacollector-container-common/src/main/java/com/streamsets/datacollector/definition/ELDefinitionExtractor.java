package com.streamsets.datacollector.definition;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionArgumentDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

public abstract class ELDefinitionExtractor {
   private final Class[] defaultElDefs;
   private AtomicInteger indexCounter;
   private final Map elFunctions;
   private final Map elConstants;
   private final Map elFunctionsIdx;
   private final Map elConstantsIdx;
   private static final Pattern VALID_NAME = Pattern.compile("\\w*");

   public List validateConstants(Class[] classes, Object contextMsg) {
      return this.validateConstants((Set)ImmutableSet.builder().add(this.defaultElDefs).add(classes).build(), contextMsg);
   }

   public List<ElConstantDefinition> extractConstants(Class[] classes, Object contextMsg) {
      return this.extractConstants((Set)ImmutableSet.builder().add(this.defaultElDefs).add(classes).build(), contextMsg);
   }

   public List<ErrorMessage> validateFunctions(Class[] classes, Object contextMsg) {
      return this.validateFunctions((Set)ImmutableSet.builder().add(this.defaultElDefs).add(classes).build(), contextMsg);
   }

   public List<ElFunctionDefinition> extractFunctions(Class[] classes, Object contextMsg) {
      return this.extractFunctions((Set)ImmutableSet.builder().add(this.defaultElDefs).add(classes).build(), contextMsg);
   }

   public Map getElFunctionsCatalog() {
      return this.elFunctionsIdx;
   }

   public Map getELConstantsCatalog() {
      return this.elConstantsIdx;
   }

   protected ELDefinitionExtractor(Class[] defaultElDefs) {
      this.defaultElDefs = defaultElDefs;
      this.indexCounter = new AtomicInteger();
      this.elFunctions = new ConcurrentHashMap();
      this.elConstants = new ConcurrentHashMap();
      this.elFunctionsIdx = new ConcurrentHashMap();
      this.elConstantsIdx = new ConcurrentHashMap();
   }

   private List<ErrorMessage> validateFunctions(Set augmentedClasses, Object contextMsg) {
      List errors = new ArrayList();
      Iterator var4 = augmentedClasses.iterator();

      while(var4.hasNext()) {
         Class klass = (Class)var4.next();
         Method[] var6 = klass.getDeclaredMethods();
         int var7 = var6.length;

         int var8;
         Method method;
         for(var8 = 0; var8 < var7; ++var8) {
            method = var6[var8];
            if (method.getAnnotation(ElFunction.class) != null && !Modifier.isPublic(method.getModifiers())) {
               errors.add(new ErrorMessage(ELDefinitionError.ELDEF_000, new Object[]{contextMsg, klass.getSimpleName(), method.getName()}));
            }
         }

         var6 = klass.getMethods();
         var7 = var6.length;

         for(var8 = 0; var8 < var7; ++var8) {
            method = var6[var8];
            ElFunctionDefinition fDef = (ElFunctionDefinition)this.elFunctions.get(method);
            if (fDef == null) {
               ElFunction fAnnotation = (ElFunction)method.getAnnotation(ElFunction.class);
               if (fAnnotation != null) {
                  String fName = fAnnotation.name();
                  if (fName.isEmpty()) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_001, new Object[]{contextMsg, klass.getSimpleName(), method.getName()}));
                  }

                  if (!VALID_NAME.matcher(fName).matches()) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_003, new Object[]{contextMsg, klass.getSimpleName(), method.getName(), fName}));
                  }

                  String fPrefix = fAnnotation.prefix();
                  if (!VALID_NAME.matcher(fPrefix).matches()) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_004, new Object[]{contextMsg, klass.getSimpleName(), method.getName(), fPrefix}));
                  }

                  if (!fPrefix.isEmpty()) {
                     fName = fPrefix + ":" + fName;
                  }

                  if (!Modifier.isStatic(method.getModifiers())) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_002, new Object[]{contextMsg, klass.getSimpleName(), fName}));
                  }

                  Annotation[][] pAnnotations = method.getParameterAnnotations();
                  Class[] pTypes = method.getParameterTypes();

                  for(int i = 0; i < pTypes.length; ++i) {
                     if (this.getParamAnnotation(pAnnotations[i]) == null) {
                        errors.add(new ErrorMessage(ELDefinitionError.ELDEF_005, new Object[]{contextMsg, klass.getSimpleName(), fName, i}));
                     }
                  }
               }
            }
         }
      }

      return errors;
   }

   private ElParam getParamAnnotation(Annotation[] paramAnnotations) {
      Annotation[] var2 = paramAnnotations;
      int var3 = paramAnnotations.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         Annotation annotation = var2[var4];
         if (annotation instanceof ElParam) {
            return (ElParam)annotation;
         }
      }

      return null;
   }

   List<ElFunctionDefinition> extractFunctions(Set augmentedClasses, Object contextMsg) {
      List errors = this.validateFunctions(augmentedClasses, contextMsg);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid EL functions definition: {}", new Object[]{errors}));
      } else {
         List fDefs = new ArrayList();
         Iterator var5 = augmentedClasses.iterator();

         while(var5.hasNext()) {
            Class klass = (Class)var5.next();
            Method[] var7 = klass.getMethods();
            int var8 = var7.length;

            for(int var9 = 0; var9 < var8; ++var9) {
               Method method = var7[var9];
               ElFunctionDefinition fDef = (ElFunctionDefinition)this.elFunctions.get(method);
               if (fDef == null) {
                  ElFunction fAnnotation = (ElFunction)method.getAnnotation(ElFunction.class);
                  if (fAnnotation != null) {
                     String fName = fAnnotation.name();
                     if (!fAnnotation.prefix().isEmpty()) {
                        fName = fAnnotation.prefix() + ":" + fName;
                     }

                     Annotation[][] pAnnotations = method.getParameterAnnotations();
                     Class[] pTypes = method.getParameterTypes();
                     List fArgDefs = new ArrayList(pTypes.length);

                     for(int i = 0; i < pTypes.length; ++i) {
                        fArgDefs.add(new ElFunctionArgumentDefinition(this.getParamAnnotation(pAnnotations[i]).value(), pTypes[i].getSimpleName()));
                     }

                     fDef = new ElFunctionDefinition(Integer.toString(this.indexCounter.incrementAndGet()), fAnnotation.prefix(), fName, fAnnotation.description(), fAnnotation.implicitOnly(), fArgDefs, method.getReturnType().getSimpleName(), method);
                     this.elFunctionsIdx.put(fDef.getIndex(), fDef);
                     this.elFunctions.put(method, fDef);
                  }
               }

               if (fDef != null) {
                  fDefs.add(fDef);
               }
            }
         }

         return fDefs;
      }
   }

   private List validateConstants(Set<Class> augmentedClasses, Object contextMsg) {
      List errors = new ArrayList();
      Iterator<Class> var4 = augmentedClasses.iterator();

      while(var4.hasNext()) {
         Class klass = var4.next();
         Field[] var6 = klass.getDeclaredFields();
         int var7 = var6.length;

         int var8;
         Field field;
         for(var8 = 0; var8 < var7; ++var8) {
            field = var6[var8];
            if (field.getAnnotation(ElConstant.class) != null && !Modifier.isPublic(field.getModifiers())) {
               errors.add(new ErrorMessage(ELDefinitionError.ELDEF_010, new Object[]{contextMsg, klass.getSimpleName(), field.getName()}));
            }
         }

         var6 = klass.getFields();
         var7 = var6.length;

         for(var8 = 0; var8 < var7; ++var8) {
            field = var6[var8];
            ElConstantDefinition cDef = (ElConstantDefinition)this.elConstants.get(field);
            if (cDef == null) {
               ElConstant cAnnotation = (ElConstant)field.getAnnotation(ElConstant.class);
               if (cAnnotation != null) {
                  String cName = cAnnotation.name();
                  if (cName.isEmpty()) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_011, new Object[]{contextMsg, klass.getSimpleName(), field.getName()}));
                  }

                  if (!VALID_NAME.matcher(cName).matches()) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_013, new Object[]{contextMsg, klass.getSimpleName(), field.getName(), cName}));
                  }

                  if (!Modifier.isStatic(field.getModifiers())) {
                     errors.add(new ErrorMessage(ELDefinitionError.ELDEF_012, new Object[]{contextMsg, klass.getSimpleName(), cName}));
                  }
               }
            }
         }
      }

      return errors;
   }

   List<ElConstantDefinition> extractConstants(Set<Class> augmentedClasses, Object contextMsg) {
      List errors = this.validateConstants(augmentedClasses, contextMsg);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid EL constants definition: {}", new Object[]{errors}));
      } else {
         List<ElConstantDefinition> cDefs = new ArrayList();
         Iterator var5 = augmentedClasses.iterator();

         while(var5.hasNext()) {
            Class klass = (Class)var5.next();
            Field[] var7 = klass.getFields();
            int var8 = var7.length;

            for(int var9 = 0; var9 < var8; ++var9) {
               Field field = var7[var9];
               ElConstantDefinition cDef = (ElConstantDefinition)this.elConstants.get(field);
               if (cDef == null) {
                  ElConstant cAnnotation = (ElConstant)field.getAnnotation(ElConstant.class);
                  if (cAnnotation != null) {
                     String cName = cAnnotation.name();

                     Object value;
                     try {
                        value = field.get(null);
                     } catch (IllegalAccessException var16) {
                        throw new IllegalArgumentException(Utils.format("{}, could not retrieve constant '{}' value: {}", new Object[]{contextMsg, cName, var16.toString(), var16}));
                     }

                     cDef = new ElConstantDefinition(Integer.toString(this.indexCounter.incrementAndGet()), cName, cAnnotation.description(), field.getType().getSimpleName(), value);
                     this.elConstantsIdx.put(cDef.getIndex(), cDef);
                     this.elConstants.put(field, cDef);
                  }
               }

               if (cDef != null) {
                  cDefs.add(cDef);
               }
            }
         }

         return cDefs;
      }
   }
}
