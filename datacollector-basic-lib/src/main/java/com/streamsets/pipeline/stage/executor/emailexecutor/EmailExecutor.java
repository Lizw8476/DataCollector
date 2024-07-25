package com.streamsets.pipeline.stage.executor.emailexecutor;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmailExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(EmailExecutor.class);
   private ErrorRecordHandler errorRecordHandler;
   private List conf;
   private Set recipients = new HashSet();

   EmailExecutor(List conf) {
      this.conf = conf;
   }

   public List init() {
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      List issues = super.init();
      Iterator var2 = this.conf.iterator();

      while(var2.hasNext()) {
         EmailConfig co = (EmailConfig)var2.next();
         co.subjectELEval = ((Target.Context)this.getContext()).createELEval("subject");
         co.subjectELVars = ((Target.Context)this.getContext()).createELVars();
         ELUtils.validateExpression(co.subject, this.getContext(), Groups.EMAILS.name(), co.subject, Errors.EMAIL_01, issues);
         co.bodyELEval = ((Target.Context)this.getContext()).createELEval("body");
         co.bodyELVars = ((Target.Context)this.getContext()).createELVars();
         ELUtils.validateExpression(co.body, this.getContext(), Groups.EMAILS.name(), co.body, Errors.EMAIL_02, issues);
         co.conditionELEval = ((Target.Context)this.getContext()).createELEval("condition");
         co.conditionELVars = ((Target.Context)this.getContext()).createELVars();
         ELUtils.validateExpression(co.condition, this.getContext(), Groups.EMAILS.name(), co.condition, Errors.EMAIL_06, issues);
         co.emailELEval = new HashMap();
         co.emailELVars = new HashMap();
         Iterator var4 = co.email.iterator();

         while(var4.hasNext()) {
            String str = (String)var4.next();
            ELEval eval = ((Target.Context)this.getContext()).createELEval("email");
            ELVars vars = ((Target.Context)this.getContext()).createELVars();
            ELUtils.validateExpression(str, this.getContext(), Groups.EMAILS.name(), str, Errors.EMAIL_07, issues);
            co.emailELEval.put(str, eval);
            co.emailELVars.put(str, vars);
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator iter = batch.getRecords();

      label46:
      while(iter.hasNext()) {
         Record rec = (Record)iter.next();

         try {
            Iterator var4 = this.conf.iterator();

            while(true) {
               EmailConfig co;
               do {
                  if (!var4.hasNext()) {
                     continue label46;
                  }

                  co = (EmailConfig)var4.next();
               } while(!co.condition.isEmpty() && !(Boolean)this.processAnyEls(co.conditionELEval, co.conditionELVars, co.condition, Boolean.class, rec, Errors.EMAIL_03, "condition"));

               String subject = (String)this.processAnyEls(co.subjectELEval, co.subjectELVars, co.subject, String.class, rec, Errors.EMAIL_03, "subject");
               String body = (String)this.processAnyEls(co.bodyELEval, co.bodyELVars, co.body, String.class, rec, Errors.EMAIL_03, "body");
               this.recipients.clear();
               Iterator var8 = co.email.iterator();

               while(var8.hasNext()) {
                  String email = (String)var8.next();
                  String address = (String)this.processAnyEls((ELEval)co.emailELEval.get(email), (ELVars)co.emailELVars.get(email), email, String.class, rec, Errors.EMAIL_03, "address");
                  this.recipients.add(address);
               }

               if (!this.recipients.isEmpty()) {
                  this.getContextExtensions().notify(Lists.newArrayList(this.recipients), subject, body);
               }
            }
         } catch (OnRecordErrorException var11) {
            LOG.error(Errors.EMAIL_05.getMessage(), var11.getMessage());
            this.errorRecordHandler.onError(var11);
         }
      }

   }

   private Object processAnyEls(ELEval expressionVals, ELVars expressionVars, String text, Class returnType, Record rec, Errors err, String field) throws OnRecordErrorException {
      try {
         RecordEL.setRecordInContext(expressionVars, rec);
         return expressionVals.eval(expressionVars, text, returnType);
      } catch (ELEvalException var9) {
         LOG.error(err.getMessage(), new Object[]{text, field, var9});
         throw new OnRecordErrorException(rec, err, new Object[]{text, field, var9});
      }
   }

   @VisibleForTesting
   ContextExtensions getContextExtensions() {
      return (ContextExtensions)this.getContext();
   }
}
