package com.streamsets.pipeline.stage.webclient.common.pagination.link;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.pagination.Paginator;

public abstract class LinkPaginator extends Paginator {
   protected final String fieldPath = this.getRealm().getConfiguration().response().nextPageLinkFieldPath();
   private final String stopCondition = this.getRealm().getConfiguration().response().stopCondition();
   private final ELVars stopVars = this.getRealm().getContext().createELVars();
   private final ELEval stopEval = this.getRealm().getContext().createELEval("Stop Evaluator", new Class[]{RecordEL.class, TimeEL.class, TimeNowEL.class});

   public LinkPaginator(WebClientRealm realm) {
      super(realm);
   }

   public void paginatePage(long delta) {
   }

   public void paginateOffset(long delta) {
   }

   protected String assemble(String page) {
      String assembled;
      if (page.startsWith("/")) {
         assembled = this.assembleRelative(page);
      } else {
         assembled = this.assembleAbsolute(page);
      }

      return assembled;
   }

   private String assembleRelative(String page) {
      String var10000 = this.getRealm().getConfiguration().response().nextPageLinkBase();
      return var10000 + page;
   }

   private String assembleAbsolute(String page) {
      return page;
   }

   protected synchronized boolean evaluate(Record record) {
      this.getRealm().getRecordELLock().lock();

      boolean var3;
      try {
         RecordEL.setRecordInContext(this.stopVars, record);
         boolean stop = (Boolean)this.stopEval.eval(this.stopVars, this.stopCondition, Boolean.class);
         if (stop) {
            this.stop();
         }

         var3 = stop;
      } finally {
         this.getRealm().getRecordELLock().unlock();
      }

      return var3;
   }
}
