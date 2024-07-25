package com.streamsets.pipeline.stage.webclient.common.model;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientCommonHeaderConfiguration;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpRequestMethodValues;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Iterator;
import java.util.Optional;
import java.util.TimeZone;

public class RequestSpecification {
   private final WebClientRealm realm;
   private final ELEval bodyEval;
   private final ELVars bodyVars;
   private final String bodyTemplate;
   private final HttpRequestMethodValues method;
   private final Optional contentType;

   public RequestSpecification(WebClientRealm realm) {
      this.realm = realm;
      this.method = this.getRealm().getConfiguration().request().method();
      this.bodyVars = this.buildVars();
      this.bodyEval = this.buildEval();
      this.bodyTemplate = this.getRealm().getConfiguration().request().requestBody();
      this.contentType = this.buildContentType();
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public String getMethod(Optional record) {
      return this.method.evaluateMethod(this.getRealm(), record).getLabel();
   }

   public Optional getBody(Optional record) {
      if (!this.method.hasBody()) {
         return Optional.empty();
      } else {
         Optional var2;
         try {
            this.getRealm().getRecordELLock().lock();
            if (record.isPresent()) {
               RecordEL.setRecordInContext(this.getBodyVars(), (Record)record.get());
            }

            var2 = Optional.of((String)this.getBodyEval().eval(this.getBodyVars(), this.getBodyTemplate(), String.class));
         } finally {
            this.getRealm().getRecordELLock().unlock();
         }

         return var2;
      }
   }

   public ELEval getBodyEval() {
      return this.bodyEval;
   }

   public ELVars getBodyVars() {
      return this.bodyVars;
   }

   public String getBodyTemplate() {
      return this.bodyTemplate;
   }

   public Optional getContentType() {
      return this.contentType;
   }

   private ELVars buildVars() {
      return this.getRealm().getContext().createELVars();
   }

   private ELEval buildEval() {
      ELEval eval = this.realm.getContext().createELEval("Body Evaluator", new Class[]{RecordEL.class});
      Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.getRealm().getConfiguration().request().requestTimeZone)));
      TimeEL.setCalendarInContext(this.getBodyVars(), calendar);
      return eval;
   }

   private Optional buildContentType() {
      Optional contentType = Optional.empty();
      if (this.method.hasBody()) {
         Iterator var2 = this.getRealm().getConfiguration().request().commonHeaders().iterator();

         while(var2.hasNext()) {
            WebClientCommonHeaderConfiguration header = (WebClientCommonHeaderConfiguration)var2.next();
            if (header.commonHeaderName().equals("Content-Type")) {
               contentType = Optional.of(header.commonHeaderValue());
               break;
            }
         }

         if (contentType.isEmpty()) {
            contentType = Optional.of(this.getRealm().getConfiguration().request().defaultRequestContentType());
         }
      }

      return contentType;
   }
}
