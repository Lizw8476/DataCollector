package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.List;
import org.apache.commons.codec.binary.Base64;

public class Base64EncodingProcessor extends Base64BaseProcessor {
   private final boolean urlSafe;

   public Base64EncodingProcessor(List fieldsToEncode, boolean urlSafe) {
      super(fieldsToEncode);
      this.urlSafe = urlSafe;
   }

   protected Field processField(Record record, byte[] fieldData) throws OnRecordErrorException {
      return Field.create(Base64.encodeBase64(fieldData, false, this.urlSafe));
   }
}
