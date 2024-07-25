package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.util.FieldRegexUtil;
import com.streamsets.pipeline.lib.util.FieldUtils;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ExpressionProcessor extends SingleLaneRecordProcessor {
   private final List expressionProcessorConfigs;
   private final List headerAttributeConfigs;
   private final List fieldAttributeConfigs;
   private final Map memoizedVars = new HashMap();
   private ELEval expressionEval;
   private ELVars expressionVars;
   private ELEval headerAttributeEval;
   private ELEval fieldAttributeEval;

   public ExpressionProcessor(List expressionProcessorConfigs, List headerAttributeConfigs, List fieldAttributeConfigs) {
      this.expressionProcessorConfigs = expressionProcessorConfigs;
      this.headerAttributeConfigs = headerAttributeConfigs;
      this.fieldAttributeConfigs = fieldAttributeConfigs;
   }

   protected List init() {
      List issues = super.init();
      this.expressionVars = ELUtils.parseConstants(null, this.getContext(), Groups.EXPRESSIONS.name(), "constants", Errors.EXPR_01, issues);
      this.expressionVars.addContextVariable("memoized", this.memoizedVars);
      this.expressionEval = this.createExpressionEval(this.getContext());
      Iterator var2 = this.expressionProcessorConfigs.iterator();

      while(var2.hasNext()) {
         ExpressionProcessorConfig expressionProcessorConfig = (ExpressionProcessorConfig)var2.next();
         ELUtils.validateExpression(expressionProcessorConfig.expression, this.getContext(), Groups.EXPRESSIONS.name(), "expressionProcessorConfigs", Errors.EXPR_00, issues);
      }

      if (this.headerAttributeConfigs != null && !this.headerAttributeConfigs.isEmpty()) {
         this.headerAttributeEval = this.createHeaderAttributeEval(this.getContext());
         var2 = this.headerAttributeConfigs.iterator();

         while(var2.hasNext()) {
            HeaderAttributeConfig headerAttributeConfig = (HeaderAttributeConfig)var2.next();
            ELUtils.validateExpression(headerAttributeConfig.headerAttributeExpression, this.getContext(), Groups.EXPRESSIONS.name(), "headerAttributeConfigs", Errors.EXPR_00, issues);
         }
      }

      if (this.fieldAttributeConfigs != null && !this.fieldAttributeConfigs.isEmpty()) {
         this.fieldAttributeEval = this.createFieldAttributeEval(this.getContext());
         var2 = this.fieldAttributeConfigs.iterator();

         while(var2.hasNext()) {
            FieldAttributeConfig fieldAttributeConfig = (FieldAttributeConfig)var2.next();
            ELUtils.validateExpression(fieldAttributeConfig.fieldAttributeExpression, this.getContext(), Groups.EXPRESSIONS.name(), "fieldAttributeConfigs", Errors.EXPR_00, issues);
         }
      }

      return issues;
   }

   private ELEval createExpressionEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("expression");
   }

   private ELEval createHeaderAttributeEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("headerAttributeExpression");
   }

   private ELEval createFieldAttributeEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("fieldAttributeExpression");
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      RecordEL.setRecordInContext(this.expressionVars, record);
      TimeNowEL.setTimeNowInContext(this.expressionVars, new Date());
      Iterator var3 = this.expressionProcessorConfigs.iterator();

      while(true) {
         while(true) {
            ExpressionProcessorConfig expressionProcessorConfig;
            String fieldToSet;
            do {
               do {
                  if (!var3.hasNext()) {
                     if (this.headerAttributeConfigs != null && !this.headerAttributeConfigs.isEmpty()) {
                        var3 = this.headerAttributeConfigs.iterator();

                        while(var3.hasNext()) {
                           HeaderAttributeConfig headerAttributeConfig = (HeaderAttributeConfig)var3.next();
                           fieldToSet = headerAttributeConfig.attributeToSet;
                           if (fieldToSet != null && !fieldToSet.isEmpty()) {
                              String result;
                              try {
                                 result = (String)this.headerAttributeEval.eval(this.expressionVars, headerAttributeConfig.headerAttributeExpression, String.class);
                              } catch (ELEvalException var11) {
                                 throw new OnRecordErrorException(Errors.EXPR_03, new Object[]{headerAttributeConfig.headerAttributeExpression, record.getHeader().getSourceId(), var11.toString(), var11});
                              }

                              record.getHeader().setAttribute(fieldToSet, result);
                           }
                        }
                     }

                     if (this.fieldAttributeConfigs != null && !this.fieldAttributeConfigs.isEmpty()) {
                        var3 = this.fieldAttributeConfigs.iterator();

                        while(var3.hasNext()) {
                           FieldAttributeConfig fieldAttributeConfig = (FieldAttributeConfig)var3.next();
                           fieldToSet = fieldAttributeConfig.attributeToSet;
                           if (fieldToSet != null && !fieldToSet.isEmpty()) {
                              Field field = record.get(fieldAttributeConfig.fieldToSet);
                              if (field == null) {
                                 throw new OnRecordErrorException(Errors.EXPR_05, new Object[]{record.getHeader().getSourceId(), fieldAttributeConfig.fieldToSet, fieldAttributeConfig.attributeToSet, fieldAttributeConfig.fieldAttributeExpression});
                              }

                              String result;
                              try {
                                 result = (String)this.fieldAttributeEval.eval(this.expressionVars, fieldAttributeConfig.fieldAttributeExpression, String.class);
                              } catch (ELEvalException var10) {
                                 throw new OnRecordErrorException(Errors.EXPR_03, new Object[]{fieldAttributeConfig.fieldAttributeExpression, record.getHeader().getSourceId(), var10.toString(), var10});
                              }

                              field.setAttribute(fieldAttributeConfig.attributeToSet, result);
                           }
                        }
                     }

                     batchMaker.addRecord(record);
                     return;
                  }

                  expressionProcessorConfig = (ExpressionProcessorConfig)var3.next();
                  fieldToSet = expressionProcessorConfig.fieldToSet;
               } while(fieldToSet == null);
            } while(fieldToSet.isEmpty());

            Object result;
            try {
               result = this.expressionEval.eval(this.expressionVars, expressionProcessorConfig.expression, Object.class);
            } catch (ELEvalException var13) {
               throw new OnRecordErrorException(Errors.EXPR_03, new Object[]{expressionProcessorConfig.expression, record.getHeader().getSourceId(), var13.toString(), var13});
            }

            Field newField = null;
            if (result == null && record.has(fieldToSet)) {
               newField = Field.create(record.get(fieldToSet).getType(), null);
            } else {
               newField = Field.create(FieldUtils.getTypeFromObject(result), result);
            }

            if (FieldRegexUtil.hasWildCards(fieldToSet)) {
               Iterator var8 = FieldRegexUtil.getMatchingFieldPaths(fieldToSet, record.getEscapedFieldPaths()).iterator();

               while(var8.hasNext()) {
                  String field = (String)var8.next();
                  record.set(field, newField);
               }
            } else if (record.has(fieldToSet)) {
               record.set(fieldToSet, newField);
            } else {
               try {
                  record.set(fieldToSet, newField);
               } catch (IllegalArgumentException var12) {
                  throw new OnRecordErrorException(record, Errors.EXPR_04, new Object[]{record.getHeader().getSourceId(), expressionProcessorConfig.fieldToSet, var12.toString()});
               }

               if (!record.has(fieldToSet)) {
                  throw new OnRecordErrorException(Errors.EXPR_02, new Object[]{record.getHeader().getSourceId(), expressionProcessorConfig.fieldToSet});
               }
            }
         }
      }
   }
}
