package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import java.util.List;
import org.apache.commons.codec.binary.Base64;

public class Base64DecodingProcessor extends Base64BaseProcessor {
   public Base64DecodingProcessor(List fieldsToDecode) {
      super(fieldsToDecode);
   }

   protected Field processField(Record record, byte[] fieldData) throws OnRecordErrorException {
      if (!Base64.isBase64(fieldData)) {
         throw new OnRecordErrorException(DataFormatErrors.DATA_FORMAT_302, new Object[]{record.toString()});
      } else {
         return Field.create(Base64.decodeBase64(fieldData));
      }
   }
}
