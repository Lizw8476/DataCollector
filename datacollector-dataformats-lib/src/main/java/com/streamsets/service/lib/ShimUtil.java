package com.streamsets.service.lib;

import com.streamsets.pipeline.api.service.dataformats.DataGeneratorException;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;

public class ShimUtil {
   public static DataParserException convert(com.streamsets.pipeline.lib.parser.DataParserException original) {
      return (DataParserException)(original instanceof RecoverableDataParserException ? new com.streamsets.pipeline.api.service.dataformats.RecoverableDataParserException(((RecoverableDataParserException)original).getUnparsedRecord(), original.getErrorCode(), original.getParams()) : new DataParserException(original.getErrorCode(), original.getParams()));
   }

   public static DataGeneratorException convert(com.streamsets.pipeline.lib.generator.DataGeneratorException original) {
      return new DataGeneratorException(original.getErrorCode(), original.getParams());
   }

   private ShimUtil() {
   }
}
