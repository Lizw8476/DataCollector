package com.streamsets.pipeline.lib.el;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ELUtils {
   private static final Logger LOG = LoggerFactory.getLogger(ELUtils.class);

   private ELUtils() {
   }

   public static ELVars parseConstants(Map constants, Stage.Context context, String group, String config, ErrorCode err, List issues) {
      ELVars variables = context.createELVars();
      if (constants != null) {
         Iterator var7 = constants.entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry entry = (Map.Entry)var7.next();

            try {
               variables.addVariable((String)entry.getKey(), entry.getValue());
            } catch (Exception var10) {
               issues.add(context.createConfigIssue(group, config, err, new Object[]{constants, var10.toString(), var10}));
            }
         }
      }

      return variables;
   }

   /** @deprecated */
   @Deprecated
   public static void validateExpression(ELEval elEvaluator, ELVars variables, String expression, Stage.Context context, String group, String config, ErrorCode err, Class type, List issues) {
      validateExpression(expression, context, group, config, err, issues);

      try {
         context.parseEL(expression);
      } catch (Exception var10) {
         issues.add(context.createConfigIssue(group, config, err, new Object[]{expression, var10.toString(), var10}));
      }

   }

   public static void validateExpression(String expression, Stage.Context context, String group, String config, ErrorCode err, List issues) {
      try {
         context.parseEL(expression);
      } catch (Exception var7) {
         issues.add(context.createConfigIssue(group, config, err, new Object[]{expression, var7.toString(), var7}));
      }

   }

   public static Multimap partitionBatchByExpression(ELEval elEvaluator, ELVars variables, String expression, Batch batch) throws OnRecordErrorException {
      return partitionBatchByExpression(elEvaluator, variables, expression, null, null, null, null, batch);
   }

   public static Multimap partitionBatchByExpression(ELEval elEvaluator, ELVars variables, String expression, ELEval timeDriverEvaluator, ELVars timeDriverVariables, String timeDriverExpression, Calendar calendar, Batch batch) throws OnRecordErrorException {
      Multimap partitions = ArrayListMultimap.create();
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         RecordEL.setRecordInContext(variables, record);
         if (timeDriverEvaluator != null) {
            Date recordTime = getRecordTime(timeDriverEvaluator, timeDriverVariables, timeDriverExpression, record);
            calendar.setTime(recordTime);
            TimeEL.setCalendarInContext(variables, calendar);
            TimeNowEL.setTimeNowInContext(variables, recordTime);
         }

         try {
            String partitionName = (String)elEvaluator.eval(variables, expression, String.class);
            LOG.debug("Expression '{}' is evaluated to '{}' : ", expression, partitionName);
            partitions.put(partitionName, record);
         } catch (ELEvalException var12) {
            LOG.error("Failed to evaluate expression '{}' : ", new Object[]{expression, var12.toString(), var12});
            throw new OnRecordErrorException(record, var12.getErrorCode(), var12.getParams());
         }
      }

      return partitions;
   }

   public static Date getRecordTime(ELEval elEvaluator, ELVars variables, String expression, Record record) throws OnRecordErrorException {
      try {
         TimeNowEL.setTimeNowInContext(variables, new Date());
         RecordEL.setRecordInContext(variables, record);
         return (Date)elEvaluator.eval(variables, expression, Date.class);
      } catch (ELEvalException var5) {
         LOG.error("Failed to evaluate expression '{}' : ", new Object[]{expression, var5.toString(), var5});
         throw new OnRecordErrorException(record, var5.getErrorCode(), var5.getParams());
      }
   }
}
