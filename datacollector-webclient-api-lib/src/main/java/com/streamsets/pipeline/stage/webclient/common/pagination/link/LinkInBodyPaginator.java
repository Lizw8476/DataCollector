package com.streamsets.pipeline.stage.webclient.common.pagination.link;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang.StringUtils;

public class LinkInBodyPaginator extends LinkPaginator {
   public LinkInBodyPaginator(WebClientRealm realm) {
      super(realm);
   }

   public void paginateLinkInHeaders(WebClientHeaders headers) {
   }

   public void paginateLinkInBody(Record record) {
      if (!this.evaluate(record)) {
         this.extract(record).stream().map(this::assemble).forEach(this::enqueue);
      }

   }

   public List extract(Record record) {
      List pages = new ArrayList();
      Field field = record.get(this.fieldPath);
      this.validate(record, field);
      switch (field.getType()) {
         case STRING:
            if (this.continues(field)) {
               pages.add(field.getValueAsString());
            }
            break;
         case LIST:
            Iterator var4 = field.getValueAsList().iterator();

            while(var4.hasNext()) {
               Field subfield = (Field)var4.next();
               this.validate(record, subfield);
               if (this.continues(subfield)) {
                  pages.add(subfield.getValueAsString());
               }
            }

            return pages;
         default:
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0047, new Object[]{field.getType(), this.fieldPath, record, "STRING or LIST<STRING>"});
      }

      return pages;
   }

   private void validate(Record record, Field field) throws StageException {
      if (field == null) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0045, new Object[]{this.fieldPath, record});
      } else if (!field.getType().equals(Type.STRING)) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0047, new Object[]{field.getType(), this.fieldPath, record, "STRING"});
      }
   }

   private boolean continues(Field field) {
      return field.getValue() != null && !StringUtils.isBlank(field.getValueAsString().strip());
   }

   private boolean continues(String field) {
      return !StringUtils.isBlank(field);
   }
}
