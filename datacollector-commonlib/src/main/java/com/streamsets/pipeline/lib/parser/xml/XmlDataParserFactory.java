package com.streamsets.pipeline.lib.parser.xml;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class XmlDataParserFactory extends DataParserFactory {
   static final String KEY_PREFIX = "xml.";
   public static final String RECORD_ELEMENT_KEY = "xml.record.element";
   static final String RECORD_ELEMENT_DEFAULT = "";
   static final char BOM = '\ufeff';
   public static final String INCLUDE_FIELD_XPATH_ATTRIBUTES_KEY = "xml.include.fieldxpaths";
   public static final boolean INCLUDE_FIELD_XPATH_ATTRIBUTES_DEFAULT = false;
   public static final String RECORD_ELEMENT_XPATH_NAMESPACES_KEY = "xml.record.element.xPathNamespaces";
   static final Map RECORD_ELEMENT_XPATH_NAMESPACES_DEFAULT = new HashMap();
   public static final String USE_FIELD_ATTRIBUTES = "xml.useFieldAttributes";
   public static final boolean USE_FIELD_ATTRIBUTES_DEFAULT = false;
   public static final String PRESERVE_ROOT_ELEMENT_KEY = "xml.preserveRootElement";
   public static final boolean PRESERVE_ROOT_ELEMENT_DEFAULT = false;
   public static final Map CONFIGS;
   public static final Set MODES;

   public XmlDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return this.createParser(id, this.createReader(is), Long.parseLong(offset));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return this.createParser(id, this.createReader(reader), offset);
   }

   private DataParser createParser(String id, OverrunReader reader, long offset) throws DataParserException {
      Utils.checkState(reader.getPos() == 0L, Utils.formatL("reader must be in position '0', it is at '{}'", new Object[]{reader.getPos()}));

      try {
         if (this.getSettings().getCharset().name().equals("UTF-8")) {
            reader.mark(1);
            if ('\ufeff' != (char)reader.read()) {
               reader.reset();
            }
         }

         return new XmlCharDataParser(this.getSettings().getContext(), id, reader, offset, (String)this.getSettings().getConfig("xml.record.element"), (Boolean)this.getSettings().getConfig("xml.include.fieldxpaths"), (Map)this.getSettings().getConfig("xml.record.element.xPathNamespaces"), this.getSettings().getMaxRecordLen(), (Boolean)this.getSettings().getConfig("xml.useFieldAttributes"), (Boolean)this.getSettings().getConfig("xml.preserveRootElement"));
      } catch (IOException var6) {
         throw new DataParserException(Errors.XML_PARSER_00, new Object[]{id, offset, var6.toString(), var6});
      }
   }

   static {
      CONFIGS = ImmutableMap.of("xml.record.element", "", "xml.record.element.xPathNamespaces", RECORD_ELEMENT_XPATH_NAMESPACES_DEFAULT, "xml.include.fieldxpaths", false, "xml.useFieldAttributes", false, "xml.preserveRootElement", false);
      MODES = Collections.emptySet();
   }
}
