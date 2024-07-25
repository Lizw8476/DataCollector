package com.streamsets.pipeline.stage.processor.fieldreplacer;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import com.streamsets.pipeline.lib.util.FieldUtils;
import com.streamsets.pipeline.stage.processor.fieldreplacer.config.ReplaceRule;
import com.streamsets.pipeline.stage.processor.fieldreplacer.config.ReplacerConfigBean;
import java.util.Iterator;
import java.util.List;

public class FieldReplacerProcessor extends SingleLaneRecordProcessor {
   private final ReplacerConfigBean conf;
   private ELEval pathEval;
   private ELEval replacementEval;

   public FieldReplacerProcessor(ReplacerConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.pathEval = ((Processor.Context)this.getContext()).createELEval("fields");
      this.replacementEval = ((Processor.Context)this.getContext()).createELEval("replacement");
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      ELVars vars = ((Processor.Context)this.getContext()).createELVars();
      RecordEL.setRecordInContext(vars, record);
      Iterator var4 = this.conf.rules.iterator();

      label48:
      while(var4.hasNext()) {
         ReplaceRule rule = (ReplaceRule)var4.next();
         List fieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(rule.fields, this.pathEval, vars, record, record.getEscapedFieldPaths());
         if (fieldPaths.isEmpty() && this.conf.nonExistingFieldHandling == NonExistingFieldHandling.TO_ERROR) {
            throw new OnRecordErrorException(record, Errors.FIELD_REPLACER_00, new Object[]{rule.fields});
         }

         Iterator var7 = fieldPaths.iterator();

         while(true) {
            String path;
            do {
               if (!var7.hasNext()) {
                  continue label48;
               }

               path = (String)var7.next();
               if (!record.has(path) && this.conf.nonExistingFieldHandling == NonExistingFieldHandling.TO_ERROR) {
                  throw new OnRecordErrorException(record, Errors.FIELD_REPLACER_00, new Object[]{rule.fields});
               }
            } while(!record.has(path) && this.conf.nonExistingFieldHandling == NonExistingFieldHandling.CONTINUE);

            Field field = record.get(path);
            FieldEL.setFieldInContext(vars, path, null, field);
            if (rule.setToNull) {
               try {
                  record.set(path, Field.create(field.getType(), null));
               } catch (NullPointerException var11) {
                  record.set(path, Field.create(Type.STRING, null));
               }
            } else {
               Object result = this.replacementEval.eval(vars, rule.replacement, Object.class);
               record.set(path, Field.create(FieldUtils.getTypeFromObject(result), result));
            }
         }
      }

      batchMaker.addRecord(record);
   }
}
