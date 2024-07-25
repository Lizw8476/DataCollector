package com.streamsets.pipeline.stage.processor.mapper;

import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.InvalidFieldPathException;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.AggregationEL;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.util.FieldUtils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.expression.ELSupport;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldMapperProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldMapperProcessor.class);
   private final FieldMapperProcessorConfig fieldMapperConfig;
   private ELEval mapperExpressionEval;
   private ELEval mapperConditionalEval;
   private ELEval aggregationEval;
   private ELVars expressionVars;
   private DefaultErrorRecordHandler errorRecordHandler;

   public FieldMapperProcessor(FieldMapperProcessorConfig fieldMapperConfig) {
      this.fieldMapperConfig = fieldMapperConfig;
   }

   protected List init() {
      List issues = super.init();
      this.expressionVars = ELUtils.parseConstants(null, this.getContext(), Groups.MAPPER.name(), "constants", Errors.FIELD_MAPPER_01, issues);
      this.mapperExpressionEval = null;
      this.mapperConditionalEval = null;
      this.aggregationEval = null;
      if (this.validateEL("fieldMapperConfig.mappingExpression", this.fieldMapperConfig.mappingExpression, issues)) {
         this.mapperExpressionEval = this.createMapperExpressionEval(this.getContext());
      }

      if (this.validateEL("fieldMapperConfig.aggregationExpression", this.fieldMapperConfig.aggregationExpression, issues) && !Strings.isNullOrEmpty(this.fieldMapperConfig.aggregationExpression)) {
         this.aggregationEval = this.createAggregationEval(this.getContext());
      }

      if (this.validateEL("fieldMapperConfig.conditionalExpression", this.fieldMapperConfig.conditionalExpression, issues) && !Strings.isNullOrEmpty(this.fieldMapperConfig.conditionalExpression)) {
         this.mapperConditionalEval = this.createConditionalExpressionEval(this.getContext());
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return issues;
   }

   private boolean validateEL(String configName, String el, List issues) {
      boolean valid = true;
      if (el != null) {
         try {
            ((Processor.Context)this.getContext()).parseEL(el);
         } catch (ELEvalException var6) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MAPPER.name(), configName, Errors.INVALID_EXPRESSION_04, new Object[]{el, var6.getMessage(), var6}));
            valid = false;
         }
      }

      return valid;
   }

   private ELEval createMapperExpressionEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("mapperExpression", new Class[]{RecordEL.class, FieldEL.class, TimeNowEL.class, TimeEL.class, ELSupport.class});
   }

   private ELEval createConditionalExpressionEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("conditionalExpression", new Class[]{RecordEL.class, FieldEL.class, TimeNowEL.class, TimeEL.class, ELSupport.class});
   }

   private ELEval createAggregationEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("aggregationEval", new Class[]{RecordEL.class, AggregationEL.class, TimeNowEL.class, TimeEL.class, ELSupport.class});
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      RecordEL.setRecordInContext(this.expressionVars, record);
      TimeNowEL.setTimeNowInContext(this.expressionVars, new Date());

      try {
         switch (this.fieldMapperConfig.operateOn) {
            case FIELD_PATHS:
               this.transformFieldPaths(record);
               break;
            case FIELD_VALUES:
               this.transformFieldValues(record);
               break;
            case FIELD_NAMES:
               this.transformFieldNames(record);
               break;
            default:
               throw new IllegalStateException(String.format("Unrecognized operateOn value of %s", this.fieldMapperConfig.operateOn));
         }

         batchMaker.addRecord(record);
      } catch (StageException var4) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var4.getErrorCode(), var4.getParams()));
      }

   }

   private void transformFieldValues(Record record) throws StageException {
      record.forEachField((fv) -> {
         String fieldPath = fv.getFieldPath();
         String fieldName = fv.getFieldName();
         Field field = fv.getField();
         String parentFieldPath = fv.getParentFieldPath();
         Field parentField = fv.getParentField();
         int indexWithinParent = fv.getIndexInParent();
         if (!this.checkSkipFieldAndSetContextVar(fieldPath, fieldName, field, parentFieldPath, parentField, indexWithinParent, true)) {
            Object newValue;
            try {
               newValue = this.mapperExpressionEval.eval(this.expressionVars, this.fieldMapperConfig.mappingExpression, Object.class);
            } catch (ELEvalException var11) {
               throw new StageException(Errors.EXPRESSION_EVALUATION_FAILURE_03, new Object[]{this.fieldMapperConfig.mappingExpression, fieldPath, var11.getMessage(), var11});
            }

            Field.Type newType = FieldUtils.getTypeFromObject(newValue);
            record.set(fieldPath, Field.create(newType, newValue), this.fieldMapperConfig.createFieldPath);
         }
      });
   }

   private void transformFieldNames(Record record) throws StageException {
      Map<Map<String, Field>, Map<String, String>> parentFieldToChildRenames = new HashMap();
      record.forEachField((fv) -> {
         String fieldPath = fv.getFieldPath();
         String fieldName = fv.getFieldName();
         Field field = fv.getField();
         String parentFieldPath = fv.getParentFieldPath();
         Field parentField = fv.getParentField();
         int indexWithinParent = fv.getIndexInParent();
         if (!this.checkSkipFieldAndSetContextVar(fieldPath, fieldName, field, parentFieldPath, parentField, indexWithinParent, false)) {
            if (this.fieldMapperConfig.operateOn != OperateOn.FIELD_NAMES || fv.getParentField() != null && fv.getParentField().getType() != Type.LIST) {
               try {
                  String newName = (String)this.mapperExpressionEval.eval(this.expressionVars, this.fieldMapperConfig.mappingExpression, String.class);
                  if (!StringUtils.equals(newName, fieldName)) {
                     if (parentField == null) {
                        throw new IllegalStateException(String.format("parentField is null in FieldVisitor when processing field path %s", fieldPath));
                     }

                     Map<String, Field> parentFieldMapValue;
                     switch (parentField.getType()) {
                        case MAP:
                           parentFieldMapValue = parentField.getValueAsMap();
                           break;
                        case LIST_MAP:
                           parentFieldMapValue = parentField.getValueAsListMap();
                           break;
                        default:
                           throw new IllegalStateException(String.format("parentField is not a MAP or LIST_MAP in FieldVisitor when processing field path %s", fieldPath));
                     }

                     if (!parentFieldToChildRenames.containsKey(parentFieldMapValue)) {
                        parentFieldToChildRenames.put(parentFieldMapValue, new LinkedHashMap());
                     }

                     ((Map)parentFieldToChildRenames.get(parentFieldMapValue)).put(fieldName, newName);
                  }

               } catch (ELEvalException var11) {
                  throw new StageException(Errors.EXPRESSION_EVALUATION_FAILURE_03, new Object[]{this.fieldMapperConfig.mappingExpression, fieldPath, var11.getMessage(), var11});
               }
            }
         }
      });
      parentFieldToChildRenames.forEach((fieldMap, nameMapping) -> {
         nameMapping.forEach((oldName, newName) -> {
            Field field;
            if (this.fieldMapperConfig.maintainOriginalPaths) {
               field = (Field)fieldMap.get(oldName);
            } else {
               field = (Field)fieldMap.remove(oldName);
            }

            fieldMap.put(newName, field);
         });
      });
   }

   private void transformFieldPaths(Record record) throws StageException {
      Map newPathsToFields = new LinkedHashMap();
      LinkedList<String> pathsToDelete = new LinkedList();
      record.forEachField((fv) -> {
         String fieldPath = fv.getFieldPath();
         String fieldName = fv.getFieldName();
         Field field = fv.getField();
         String parentFieldPath = fv.getParentFieldPath();
         Field parentField = fv.getParentField();
         int indexWithinParent = fv.getIndexInParent();
         if (!this.checkSkipFieldAndSetContextVar(fieldPath, fieldName, field, parentFieldPath, parentField, indexWithinParent, true)) {
            try {
               String newPath = (String)this.mapperExpressionEval.eval(this.expressionVars, this.fieldMapperConfig.mappingExpression, String.class);
               newPathsToFields.computeIfAbsent(newPath, (k) -> {
                  return new LinkedList();
               });
               ((List)newPathsToFields.get(newPath)).add(new MappedField(fieldPath, field));
            } catch (ELEvalException var11) {
               throw new StageException(Errors.EXPRESSION_EVALUATION_FAILURE_03, new Object[]{this.fieldMapperConfig.mappingExpression, fieldPath, var11.getMessage(), var11});
            }

            if (!this.fieldMapperConfig.maintainOriginalPaths) {
               pathsToDelete.add(fieldPath);
            }

         }
      });
      Iterator var4 = newPathsToFields.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry newPathAndField = (Map.Entry)var4.next();
         String newPath = (String)newPathAndField.getKey();
         List mappedFields = (List)newPathAndField.getValue();
         Map previousPathsToFields = new LinkedHashMap();
         Iterator var9 = mappedFields.iterator();

         while(var9.hasNext()) {
            MappedField mappedField = (MappedField)var9.next();
            previousPathsToFields.put(mappedField.getPath(), mappedField.getValue());
         }

         List fields = new ArrayList(previousPathsToFields.values());
         String oldPaths = String.join(", ", previousPathsToFields.keySet());

         try {
            if (this.aggregationEval != null) {
               this.expressionVars.addVariable("fields", fields);
               AggregationEL.setPreviousPathsToFieldsInContext(this.expressionVars, previousPathsToFields);

               Object aggregationResult;
               try {
                  aggregationResult = this.aggregationEval.eval(this.expressionVars, this.fieldMapperConfig.aggregationExpression, Object.class);
               } catch (ELEvalException var14) {
                  throw new StageException(Errors.EXPRESSION_EVALUATION_FAILURE_03, new Object[]{this.fieldMapperConfig.aggregationExpression, oldPaths, var14.getMessage(), var14});
               }

               this.expressionVars.addVariable("fields", null);
               if (aggregationResult instanceof Field) {
                  record.set(newPath, (Field)aggregationResult, this.fieldMapperConfig.createFieldPath);
               } else {
                  Field.Type aggregationResultType = FieldUtils.getTypeFromObject(aggregationResult);
                  record.set(newPath, Field.create(aggregationResultType, aggregationResult), this.fieldMapperConfig.createFieldPath);
               }
            } else {
               boolean replaceValues = false;
               if (record.has(newPath)) {
                  Field existingField = record.get(newPath);
                  if (existingField.getType() == Type.LIST) {
                     List valueAsList = existingField.getValueAsList();
                     if (!this.fieldMapperConfig.appendListValues) {
                        valueAsList.clear();
                     }

                     valueAsList.addAll(fields);
                  } else if (this.fieldMapperConfig.structureChangeAllowed) {
                     replaceValues = true;
                  }
               } else if (this.fieldMapperConfig.structureChangeAllowed) {
                  replaceValues = true;
               }

               if (replaceValues) {
                  if (mappedFields.size() > 1) {
                     record.set(newPath, Field.create(new LinkedList(fields)), this.fieldMapperConfig.createFieldPath);
                  } else {
                     record.set(newPath, (Field)fields.iterator().next(), this.fieldMapperConfig.createFieldPath);
                  }
               }
            }
         } catch (RuntimeException var15) {
            Throwables.getCausalChain(var15).stream().filter((t) -> {
               return t instanceof InvalidFieldPathException;
            }).findAny().orElseThrow(() -> {
               return var15;
            });
            throw new StageException(Errors.INVALID_EVALUATED_FIELD_PATH_02, new Object[]{newPath, oldPaths, var15});
         }
      }

      pathsToDelete.descendingIterator().forEachRemaining((path) -> {
         record.delete(path);
      });
   }

   private boolean checkSkipFieldAndSetContextVar(String fieldPath, String fieldName, Field field, String parentFieldPath, Field parentField, int indexWithinParent, boolean leafNodesOnly) {
      if (leafNodesOnly && EnumSet.of(Type.MAP, Type.LIST_MAP, Type.LIST).contains(field.getType())) {
         return true;
      } else {
         FieldEL.setFieldInContext(this.expressionVars, fieldPath, fieldName, field, parentFieldPath, parentField, indexWithinParent);
         if (this.mapperConditionalEval != null) {
            try {
               boolean conditionalResult = (Boolean)this.mapperExpressionEval.eval(this.expressionVars, this.fieldMapperConfig.conditionalExpression, Boolean.class);
               if (!conditionalResult) {
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("False result of conditional expression %s against field with path %s, value %s; skipping", fieldPath, field.getValue());
                  }

                  return true;
               }
            } catch (ELEvalException var9) {
               throw new StageException(Errors.EXPRESSION_EVALUATION_FAILURE_03, new Object[]{this.fieldMapperConfig.conditionalExpression, fieldPath, var9.getMessage(), var9});
            }
         }

         return false;
      }
   }
}
