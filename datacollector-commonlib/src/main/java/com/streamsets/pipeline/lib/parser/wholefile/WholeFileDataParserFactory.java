package com.streamsets.pipeline.lib.parser.wholefile;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class WholeFileDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = Collections.emptySet();

   public WholeFileDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      Utils.checkNotNull(fileRef, "fileRef");
      validateMetadata(metadata);
      return new WholeFileDataParser(this.getSettings().getContext(), id, metadata, fileRef);
   }

   private static void validateMetadata(Map metadata) throws DataParserException {
      if (!metadata.keySet().containsAll(FileRefUtil.MANDATORY_METADATA_INFO)) {
         Set missingMetadata = new HashSet(FileRefUtil.MANDATORY_METADATA_INFO);
         missingMetadata.removeAll(metadata.keySet());
         StringBuilder sb = new StringBuilder();
         boolean commaNeeded = false;

         for(Iterator var4 = missingMetadata.iterator(); var4.hasNext(); commaNeeded = true) {
            String missing = (String)var4.next();
            if (commaNeeded) {
               sb.append(", ");
            }

            sb.append(missing);
         }

         throw new DataParserException(Errors.WHOLE_FILE_PARSER_ERROR_0, new Object[]{sb.toString()});
      }
   }
}
