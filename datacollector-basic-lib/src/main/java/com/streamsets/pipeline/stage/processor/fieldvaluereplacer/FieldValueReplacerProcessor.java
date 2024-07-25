package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldValueReplacerProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldValueReplacerProcessor.class);
   private final List nullReplacerConditionalConfigs;
   private final List fieldsToReplaceIfNull;
   private final OnStagePreConditionFailure onStagePreConditionFailure;
   private final List fieldsToConditionallyReplace;
   private ELEval nullConditionELEval;
   private ELVars nullConditionELVars;
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   public FieldValueReplacerProcessor(List nullReplacerConditionalConfigs, List fieldsToReplaceIfNull, List fieldsToConditionallyReplace, OnStagePreConditionFailure onStagePreConditionFailure) {
      this.nullReplacerConditionalConfigs = nullReplacerConditionalConfigs;
      this.fieldsToReplaceIfNull = fieldsToReplaceIfNull;
      this.fieldsToConditionallyReplace = fieldsToConditionallyReplace;
      this.onStagePreConditionFailure = onStagePreConditionFailure;
   }

   protected List init() {
      List configIssues = super.init();
      if (configIssues.isEmpty()) {
         this.nullConditionELEval = ((Processor.Context)this.getContext()).createELEval("condition");
         this.nullConditionELVars = ((Processor.Context)this.getContext()).createELVars();
      }

      this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("fields");
      this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
      return configIssues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set fieldPaths = record.getEscapedFieldPaths();
      Set fieldsThatDoNotExist = new HashSet();
      RecordEL.setRecordInContext(this.nullConditionELVars, record);
      Iterator var5;
      if (this.nullReplacerConditionalConfigs != null && !this.nullReplacerConditionalConfigs.isEmpty()) {
         var5 = this.getFieldsToNull(this.nullReplacerConditionalConfigs, fieldsThatDoNotExist, fieldPaths, record).iterator();

         while(var5.hasNext()) {
            String fieldToNull = (String)var5.next();
            Field field = record.get(fieldToNull);
            record.set(fieldToNull, Field.create(field.getType(), null));
         }
      }

      Iterator var10;
      String matchingField;
      Field field;
      if (this.fieldsToReplaceIfNull != null && !this.fieldsToReplaceIfNull.isEmpty()) {
         var5 = this.fieldsToReplaceIfNull.iterator();

         label143:
         while(var5.hasNext()) {
            FieldValueReplacerConfig fieldValueReplacerConfig = (FieldValueReplacerConfig)var5.next();
            Iterator var19 = fieldValueReplacerConfig.fields.iterator();

            while(true) {
               while(true) {
                  if (!var19.hasNext()) {
                     continue label143;
                  }

                  String fieldToReplace = (String)var19.next();
                  List matchingPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(fieldToReplace, this.fieldPathEval, this.fieldPathVars, record, fieldPaths);
                  if (matchingPaths.isEmpty()) {
                     fieldsThatDoNotExist.add(fieldToReplace);
                  } else {
                     var10 = matchingPaths.iterator();

                     while(var10.hasNext()) {
                        matchingField = (String)var10.next();
                        if (record.has(matchingField)) {
                           field = record.get(matchingField);
                           if (field.getValue() == null) {
                              try {
                                 record.set(matchingField, Field.create(field, this.convertToType(fieldValueReplacerConfig.newValue, field.getType(), "Replace If Null")));
                              } catch (ParseException | IllegalArgumentException var15) {
                                 throw new OnRecordErrorException(Errors.VALUE_REPLACER_00, new Object[]{fieldValueReplacerConfig.newValue, field.getType(), var15.toString(), var15});
                              }
                           }
                        } else {
                           fieldsThatDoNotExist.add(matchingField);
                        }
                     }
                  }
               }
            }
         }
      }

      if (this.fieldsToConditionallyReplace != null && !this.fieldsToConditionallyReplace.isEmpty()) {
         var5 = this.fieldsToConditionallyReplace.iterator();

         while(var5.hasNext()) {
            FieldValueConditionalReplacerConfig fieldValueConditionalReplacerConfig = (FieldValueConditionalReplacerConfig)var5.next();
            String operator = fieldValueConditionalReplacerConfig.operator;
            Iterator var21 = fieldValueConditionalReplacerConfig.fieldNames.iterator();

            label120:
            while(var21.hasNext()) {
               String fieldToReplace = (String)var21.next();
               var10 = FieldPathExpressionUtil.evaluateMatchingFieldPaths(fieldToReplace, this.fieldPathEval, this.fieldPathVars, record, fieldPaths).iterator();

               while(true) {
                  do {
                     if (!var10.hasNext()) {
                        continue label120;
                     }

                     matchingField = (String)var10.next();
                  } while(!record.has(matchingField));

                  field = record.get(matchingField);
                  Field.Type type = field.getType();
                  if (fieldValueConditionalReplacerConfig.replacementValue == null || fieldValueConditionalReplacerConfig.replacementValue.trim().equals("") || fieldValueConditionalReplacerConfig.replacementValue.isEmpty()) {
                     throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_05.getMessage(), new Object[0]));
                  }

                  try {
                     if (operator.equals(OperatorChooserValues.ALL.name())) {
                        record.set(matchingField, Field.create(field, this.convertToType(fieldValueConditionalReplacerConfig.replacementValue, type, matchingField)));
                     } else {
                        if (fieldValueConditionalReplacerConfig.comparisonValue == null || fieldValueConditionalReplacerConfig.comparisonValue.trim().equals("") || fieldValueConditionalReplacerConfig.comparisonValue.isEmpty()) {
                           throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_04.getMessage(), new Object[0]));
                        }

                        int val = this.compareIt(field, fieldValueConditionalReplacerConfig.comparisonValue, matchingField);
                        if (val == 0 && operator.equals(OperatorChooserValues.EQUALS.name())) {
                           record.set(matchingField, Field.create(field, this.convertToType(fieldValueConditionalReplacerConfig.replacementValue, type, matchingField)));
                        } else if (val < 0 && operator.equals(OperatorChooserValues.LESS_THAN.name())) {
                           record.set(matchingField, Field.create(field, this.convertToType(fieldValueConditionalReplacerConfig.replacementValue, type, matchingField)));
                        } else if (val > 0 && operator.equals(OperatorChooserValues.GREATER_THAN.name())) {
                           record.set(matchingField, Field.create(field, this.convertToType(fieldValueConditionalReplacerConfig.replacementValue, type, matchingField)));
                        }
                     }
                  } catch (Exception var16) {
                     throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_03.getMessage(), new Object[]{field.getType(), matchingField}), var16);
                  }
               }
            }
         }
      }

      if (this.onStagePreConditionFailure == OnStagePreConditionFailure.TO_ERROR && !fieldsThatDoNotExist.isEmpty()) {
         throw new OnRecordErrorException(Errors.VALUE_REPLACER_01, new Object[]{record.getHeader().getSourceId(), Joiner.on(", ").join(fieldsThatDoNotExist)});
      } else {
         batchMaker.addRecord(record);
      }
   }

   private List getFieldsToNull(List nullReplacerConditionalConfigs, Set fieldsThatDoNotExist, Set fieldPaths, Record record) throws OnRecordErrorException {
      List fieldsToNull = new ArrayList();
      Iterator var6 = nullReplacerConditionalConfigs.iterator();

      while(var6.hasNext()) {
         NullReplacerConditionalConfig nullReplacerConditionalConfig = (NullReplacerConditionalConfig)var6.next();
         List fieldNamesToNull = nullReplacerConditionalConfig.fieldsToNull;
         List fieldPathsToNull = new ArrayList();
         Iterator var10 = fieldNamesToNull.iterator();

         while(var10.hasNext()) {
            String fieldNameToNull = (String)var10.next();

            try {
               List matchingPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(fieldNameToNull, this.fieldPathEval, this.fieldPathVars, record, fieldPaths);
               if (matchingPaths.isEmpty()) {
                  fieldsThatDoNotExist.add(fieldNameToNull);
               } else {
                  Iterator var13 = matchingPaths.iterator();

                  while(var13.hasNext()) {
                     String matchingField = (String)var13.next();
                     if (record.has(matchingField)) {
                        fieldPathsToNull.add(matchingField);
                     } else {
                        fieldsThatDoNotExist.add(matchingField);
                     }
                  }
               }
            } catch (ELEvalException var16) {
               LOG.error("Error evaluating condition: " + nullReplacerConditionalConfig.condition, var16);
               throw new OnRecordErrorException(record, Errors.VALUE_REPLACER_07, new Object[]{fieldNameToNull, var16.toString(), var16});
            }
         }

         try {
            boolean evaluatedCondition = true;
            if (!StringUtils.isEmpty(nullReplacerConditionalConfig.condition)) {
               evaluatedCondition = (Boolean)this.nullConditionELEval.eval(this.nullConditionELVars, nullReplacerConditionalConfig.condition, Boolean.class);
            }

            if (evaluatedCondition) {
               fieldsToNull.addAll(fieldPathsToNull);
            }
         } catch (ELEvalException var15) {
            LOG.error("Error evaluating condition: " + nullReplacerConditionalConfig.condition, var15);
            throw new OnRecordErrorException(record, Errors.VALUE_REPLACER_06, new Object[]{nullReplacerConditionalConfig.condition, var15.toString()});
         }
      }

      return fieldsToNull;
   }

   private int compareIt(Field field, String stringValue, String matchingField) {
      try {
         switch (field.getType()) {
            case BYTE:
               if (field.getValueAsByte() == (Byte)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsByte() < (Byte)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case SHORT:
               if (field.getValueAsShort() == (Short)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsShort() < (Short)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case INTEGER:
               if (field.getValueAsInteger() == (Integer)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsInteger() < (Integer)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case LONG:
               if (field.getValueAsLong() == (Long)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsLong() < (Long)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case FLOAT:
               if (field.getValueAsFloat() == (Float)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsFloat() < (Float)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case DOUBLE:
               if (field.getValueAsDouble() == (Double)this.convertToType(stringValue, field.getType(), matchingField)) {
                  return 0;
               } else {
                  if (field.getValueAsDouble() < (Double)this.convertToType(stringValue, field.getType(), matchingField)) {
                     return -1;
                  }

                  return 1;
               }
            case STRING:
               return field.getValueAsString().compareTo(stringValue);
            default:
               throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_03.getMessage(), new Object[]{field.getType(), matchingField}));
         }
      } catch (Exception var5) {
         if (var5 instanceof IllegalArgumentException) {
            throw (IllegalArgumentException)var5;
         } else {
            throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_03.getMessage(), new Object[]{field.getType()}), var5);
         }
      }
   }

   private Object convertToType(String stringValue, Field.Type fieldType, String matchingField) throws ParseException {
      switch (fieldType) {
         case BYTE:
            return Byte.valueOf(stringValue);
         case SHORT:
            return Short.valueOf(stringValue);
         case INTEGER:
            return Integer.valueOf(stringValue);
         case LONG:
            return Long.valueOf(stringValue);
         case FLOAT:
            return Float.valueOf(stringValue);
         case DOUBLE:
            return Double.valueOf(stringValue);
         case STRING:
         case LIST_MAP:
         case LIST:
         case MAP:
         default:
            return stringValue;
         case BOOLEAN:
            return Boolean.valueOf(stringValue);
         case BYTE_ARRAY:
            return stringValue.getBytes(StandardCharsets.UTF_8);
         case CHAR:
            return stringValue.charAt(0);
         case DATE:
            DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
            return dateFormat.parse(stringValue);
         case TIME:
            DateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ENGLISH);
            return timeFormat.parse(stringValue);
         case DATETIME:
            DateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSZ", Locale.ENGLISH);
            return dateTimeFormat.parse(stringValue);
         case DECIMAL:
            return new BigDecimal(stringValue);
         case FILE_REF:
            throw new IllegalArgumentException(Utils.format(Errors.VALUE_REPLACER_03.getMessage(), new Object[]{fieldType, matchingField}));
      }
   }
}
